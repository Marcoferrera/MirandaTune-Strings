package io.github.marcoferrera.strings;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    static {
        System.loadLibrary("tuner");
    }
    static native double measure(short[] data, int type);
    static final int BG = 0xff0b1016, WHITE = 0xfff1f6fa, GRAY = 0xffa0adbe, BLUE = 0xff80cbff,
                     GREEN = 0xff50f2b5, RED = 0xffff656b, CARD = 0xff161f29, RATE = 22050;
    static final String[] NOTES = "C C♯ D D♯ E F F♯ G G♯ A A♯ B".split(" ");
    static String note(int m) {
        return NOTES[Math.floorMod(m, 12)] + (Math.floorDiv(m, 12) - 1);
    }
    double a4 = 440;
    double hz(int m) {
        return a4 * Math.pow(2, (m - 69) / 12.);
    }
    double midi(double f) {
        return 69 + 12 * Math.log(f / a4) / Math.log(2);
    }
    String fmt(double f) {
        return String.format(new Locale("pt", "BR"), "%.1f Hz", f);
    }
    SharedPreferences prefs;
    Panel view;
    int color = GRAY;
    String state = "";
    double frequency;
    volatile int generation, part;
    boolean active, playing;
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final Runnable expire = () -> reset();
    final PitchDisplay pointer = new PitchDisplay();
    void reset() {
        pointer.clear();
        view.removeCallbacks(expire);
        color = GRAY;
        frequency = 0;
        state = idle();
        view.invalidate();
    }
    void changed() {
        reset();
        start();
    }
    void info() {
        new AlertDialog.Builder(this)
            .setTitle("MirandaTune Strings · 1.1.0")
            .setMessage("Afinador offline de código aberto.\n\nO microfone é usado apenas para "
                        + "medir o som em memória. Nenhum áudio é salvo ou enviado. As "
                        + "preferências ficam no aparelho.\n\n"
                + help() + "\n\n© 2026 Marcos Aurelio Ferreira Miranda · MIT")
            .setPositiveButton("Fechar", null)
            .show();
    }
    void choose(
        String heading, String[] options, int selected, java.util.function.IntConsumer action) {
        new AlertDialog.Builder(this)
            .setTitle(heading)
            .setSingleChoiceItems(options, selected,
                (dialog, i) -> {
                    dialog.dismiss();
                    action.accept(i);
                })
            .setNegativeButton("Voltar", null)
            .show();
    }
    void menu(String title, String[] options, java.util.function.IntConsumer fn) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options, (dialog, i) -> fn.accept(i))
            .setNegativeButton("Voltar", null)
            .show();
    }
    void number(
        String title, int low, int high, int current, java.util.function.IntConsumer action) {
        NumberPicker p = new NumberPicker(this);
        p.setMinValue(low);
        p.setMaxValue(high);
        p.setValue(current);
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(p)
            .setPositiveButton("Aplicar",
                (dialog, i) -> {
                    p.clearFocus();
                    action.accept(p.getValue());
                    changed();
                })
            .setNegativeButton("Cancelar", null)
            .show();
    }
    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("local", MODE_PRIVATE);
        view = new Panel(this);
        load();
        setContentView(view);
        reset();
        if (!allowed())
            requestPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, 7);
    }
    boolean allowed() {
        return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED;
    }
    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] result) {
        super.onRequestPermissionsResult(code, perms, result);
        start();
    }
    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        start();
    }
    @Override
    protected void onPause() {
        active = false;
        generation++;
        playing = false;
        reset();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
    void start() {
        if (!active || playing)
            return;
        int token = ++generation;
        reset();
        if (!allowed()) {
            state = "Toque para permitir o microfone";
            view.invalidate();
            return;
        }
        worker.execute(() -> capture(token));
    }
    @android.annotation.SuppressLint("MissingPermission")
    void capture(int token) {
        if (token != generation)
            return;
        AudioRecord mic = null;
        try {
            int channel = AudioFormat.CHANNEL_IN_MONO, encoding = AudioFormat.ENCODING_PCM_16BIT;
            int bytes = Math.max(16384, AudioRecord.getMinBufferSize(RATE, channel, encoding) * 2);
            mic = new AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, channel, encoding, bytes);
            mic.startRecording();
            if (mic.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
                throw new IllegalStateException();
            short[] data = new short[WINDOW];
            int filled = 0;
            while (generation == token) {
                int count = mic.read(data, filled, Math.min(512, WINDOW - filled));
                if (count <= 0)
                    throw new IllegalStateException();
                filled += count;
                if (filled < WINDOW)
                    continue;
                double f = measure(data, part);
                if (f > 0 && Double.isFinite(f))
                    runOnUiThread(() -> {
                        if (token == generation) {
                            if (!update(f))
                                return;
                            frequency = f;
                            view.invalidate();
                            view.removeCallbacks(expire);
                            view.postDelayed(expire, HOLD);
                        }
                    });
                // Em silêncio, dispensar o trabalho de janelas sobrepostas.
                int step = f > 0 ? HOP : WINDOW / 2;
                System.arraycopy(data, step, data, 0, WINDOW - step);
                filled -= step;
            }
        } catch (RuntimeException e) {
            runOnUiThread(() -> {
                if (token == generation) {
                    reset();
                    state = "Falha no microfone · toque para repetir";
                }
            });
        } finally {
            if (mic != null)
                mic.release();
        }
    }
    void play(double f) {
        if (playing)
            return;
        playing = true;
        int token = ++generation;
        reset();
        state = "Tocando referência…";
        worker.execute(() -> {
            AudioTrack tr = null;
            try {
                short[] samples = new short[RATE];
                for (int i = 0; i < RATE; i++) {
                    double phase = 2 * Math.PI * f * i / RATE;
                    samples[i] = (short) ((Math.sin(phase) + .26 * Math.sin(2 * phase)) * 11000
                        * Math.min(1, i / 180.) * Math.exp(-4. * i / RATE));
                }
                tr = new AudioTrack.Builder()
                         .setAudioFormat(new AudioFormat.Builder()
                                 .setSampleRate(RATE)
                                 .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                 .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                 .build())
                         .setBufferSizeInBytes(2 * RATE)
                         .setTransferMode(AudioTrack.MODE_STATIC)
                         .build();
                tr.write(samples, 0, RATE);
                tr.play();
                for (int i = 0; i < 24 && token == generation; i++) SystemClock.sleep(50);
            } catch (RuntimeException ex) {
                runOnUiThread(
                    () -> Toast.makeText(this, "Áudio indisponível", Toast.LENGTH_SHORT).show());
            } finally {
                if (tr != null)
                    tr.release();
                runOnUiThread(() -> {
                    if (token == generation) {
                        playing = false;
                        start();
                    }
                });
            }
        });
    }
    class Panel extends View {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float x0, y0, w, h, scale;
        Panel(Context c) {
            super(c);
            setBackgroundColor(BG);
            setOnApplyWindowInsetsListener((v, i) -> {
                setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                return i;
            });
        }
        void text(Canvas c, String s, float x, float y, float size, int col, float max) {
            paint.setColor(col);
            paint.setTypeface(size >= 16 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setTextSize(size * scale);
            paint.setTextAlign(Paint.Align.CENTER);
            if (paint.measureText(s) > max * w)
                paint.setTextSize(size * scale * max * w / paint.measureText(s));
            c.drawText(s, x * w, y * h - (paint.ascent() + paint.descent()) / 2, paint);
        }
        void box(Canvas c, float x, float y, float width, float height, float r, int col) {
            paint.setColor(col);
            c.drawRoundRect((x - width / 2) * w, (y - height / 2) * h, (x + width / 2) * w,
                (y + height / 2) * h, r * scale, r * scale, paint);
        }
        @Override
        protected void onDraw(Canvas c) {
            w = getWidth() - getPaddingLeft() - getPaddingRight();
            h = getHeight() - getPaddingTop() - getPaddingBottom();
            if (w <= 0 || h <= 0)
                return;
            scale = Math.min(w / 360, h / 600);
            c.translate(getPaddingLeft(), getPaddingTop());
            text(c, "Sobre", .10f, .043f, 14, BLUE, .16f);
            text(c, "MirandaTune Strings", .5f, .043f, 17, WHITE, .60f);
            drawPanel(this, c);
        }
        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = (e.getX() - getPaddingLeft()) / w, y = (e.getY() - getPaddingTop()) / h;
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                x0 = x;
                y0 = y;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                performClick();
                if (y < .095 && x < .22)
                    info();
                else if (!allowed())
                    requestPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, 7);
                else if (state.startsWith("Falha"))
                    start();
                else if (!playing)
                    tap(x, y, x - x0);
            }
            return true;
        }
    }
    static final int WINDOW = 2304, HOP = 640, HOLD = 950;
    final String[] presets = {"Violão · Padrão", "Guitarra · Padrão", "Guitarra · Drop D",
        "Guitarra · Open G", "Baixo · 4 cordas", "Baixo · 5 cordas", "Baixo · 6 cordas",
        "Cromático", "Personalizada"};
    final int[][] strings = {{40, 45, 50, 55, 59, 64}, {40, 45, 50, 55, 59, 64},
        {38, 45, 50, 55, 59, 64}, {38, 43, 50, 55, 59, 62}, {28, 33, 38, 43}, {23, 28, 33, 38, 43},
        {23, 28, 33, 38, 43, 48}, {}, {40, 45, 50, 55, 59, 64}};
    int preset, capo, manual = -1, target;
    double cents;
    void load() {
        preset = prefs.getInt("preset", 0);
        capo = prefs.getInt("capo", 0);
        a4 = prefs.getInt("a4", 440);
        strings[8] = new int[prefs.getInt("count", 6)];
        for (int i = 0; i < strings[8].length; i++)
            strings[8][i] = prefs.getInt("pitch" + i, strings[0][i]);
    }
    String idle() {
        return "Aguardando som…";
    }
    String help() {
        return "Toque uma corda por vez. Toque no seletor para mudar o instrumento ou fixar uma "
               + "corda. Toque na nota para ouvir a referência. Verde indica até 5 cents de "
               + "desvio.";
    }
    boolean update(double f) {
        int target;
        double heard = midi(f);
        target = (int) Math.round(heard);
        int[] a = strings[preset];
        if (manual >= 0)
            target = a[manual] + capo;
        else if (a.length > 0) {
            target = a[0] + capo;
            for (int m : a)
                if (Math.abs(heard - m - capo) < Math.abs(heard - target))
                    target = m + capo;
        }
        double raw = 100 * (heard - target);
        if (!pointer.accept(target, raw)) {
            state = "Confirmando nota…";
            color = GRAY;
            view.invalidate();
            return false;
        }
        this.target = target;
        cents = pointer.cents;
        boolean ok = Math.abs(raw) <= 5;
        color = ok ? GREEN : RED;
        state = ok ? "AFINADO" : "DESAFINADO";
        return true;
    }
    void drawPanel(Panel v, Canvas c) {
        for (int i = 0; i < 2; i++) {
            v.box(c, .91f, .036f + i * .014f, .055f, .003f, 1, BLUE);
            v.box(c, .90f + i * .02f, .036f + i * .014f, .015f, .01f, 4, BLUE);
        }
        v.box(c, .5f, .257f, .9f, .082f, 13, CARD);
        v.text(c,
            presets[preset] + (manual < 0 ? "" : " · " + note(strings[preset][manual] + capo)),
            .46f, .257f, 16, WHITE, .76f);
        v.text(c, "⌄", .89f, .253f, 18, BLUE, .08f);
        v.text(c, frequency > 0 ? note(target) : "––", .5f, .505f, 108, color, .84f);
        v.box(c, .5f, .67f, .88f, .003f, 2, 0xff394752);
        for (int i = -10; i <= 10; i++)
            v.box(c, .5f + i * .044f, .67f, .004f, i == 0 ? .06f : .024f, 1, GRAY);
        if (frequency > 0)
            v.box(c, .5f + .44f * (float) Math.max(-1, Math.min(1, cents / 50)), .67f, .022f, .08f,
                5, color);
        v.text(c, "Grave", .113f, .736f, 14, GRAY, .2f);
        v.text(c, "Agudo", .881f, .736f, 14, GRAY, .2f);
        v.text(c, state, .5f, .807f, 21, color, .9f);
    }
    void tap(float x, float y, float dx) {
        if (y < .10 && x > .75)
            settings();
        else if (y > .19 && y < .33)
            menu("Afinação",
                new String[] {
                    "Instrumento e afinação", "Corda automática ou manual", "Editar personalizada"},
                i -> {
                    if (i == 0)
                        choose("Instrumento", presets, preset, this::apply);
                    else if (i == 1)
                        selectString(false);
                    else
                        custom();
                });
        else if (y > .37 && y < .63)
            selectString(true);
    }
    void apply(int i) {
        preset = i;
        manual = -1;
        prefs.edit().putInt("preset", i).apply();
        changed();
    }
    void selectString(boolean audio) {
        int[] a = strings[preset];
        if (a.length == 0) {
            if (audio)
                pickNote(frequency > 0 ? target : 69, m -> play(hz(m)));
            else
                Toast
                    .makeText(
                        this, "O modo cromático identifica qualquer nota.", Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        int offset = audio ? 0 : 1;
        String[] rows = new String[a.length + offset];
        if (!audio)
            rows[0] = "Automática";
        for (int j = 0; j < a.length; j++)
            rows[j + offset] =
                (a.length - j) + "ª · " + note(a[j] + capo) + " · " + fmt(hz(a[j] + capo));
        choose(audio ? "Ouvir referência" : "Corda", rows, audio ? manual : manual + 1, i -> {
            if (audio)
                play(hz(a[i] + capo));
            else {
                manual = i - 1;
                changed();
            }
        });
    }
    void pickNote(int m, java.util.function.IntConsumer fn) {
        String[] rows = new String[62];
        for (int j = 0; j < rows.length; j++) rows[j] = note(23 + j) + " · " + fmt(hz(23 + j));
        choose("Nota", rows, m - 23, i -> fn.accept(i + 23));
    }
    void custom() {
        String[] rows = new String[strings[8].length + 2];
        rows[0] = "Quantidade de cordas";
        rows[rows.length - 1] = "Usar esta afinação";
        for (int i = 0; i < strings[8].length; i++)
            rows[i + 1] = (strings[8].length - i) + "ª · " + note(strings[8][i]);
        menu("Personalizada", rows, i -> {
            if (i == 0)
                choose("Cordas", new String[] {"4", "5", "6"}, strings[8].length - 4, j -> {
                    manual = -1;
                    strings[8] = strings[4 + j].clone();
                    SharedPreferences.Editor ed = prefs.edit().putInt("count", j + 4);
                    for (int k = 0; k < j + 4; k++) ed.putInt("pitch" + k, strings[8][k]);
                    ed.apply();
                    custom();
                });
            else if (i == rows.length - 1)
                apply(8);
            else
                pickNote(strings[8][i - 1], m -> {
                    strings[8][i - 1] = m;
                    prefs.edit().putInt("pitch" + (i - 1), m).apply();
                    custom();
                });
        });
    }
    void settings() {
        menu("Configurações",
            new String[] {
                "Referência A4 · " + (int) a4 + " Hz", "Capotraste · " + capo, "Ouvir referência"},
            i -> {
                if (i == 0)
                    number("A4 em Hz", 415, 466, (int) a4, n -> {
                        a4 = n;
                        prefs.edit().putInt("a4", n).apply();
                    });
                else if (i == 1)
                    number("Casa do capotraste", 0, 12, capo, n -> {
                        capo = n;
                        prefs.edit().putInt("capo", n).apply();
                    });
                else
                    selectString(true);
            });
    }
}
