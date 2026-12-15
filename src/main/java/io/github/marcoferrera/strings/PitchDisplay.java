package io.github.marcoferrera.strings;

/** Suaviza somente o ponteiro. Uma mudança de nota exige duas leituras. */
final class PitchDisplay {
    private int current = -1, pending = -1;
    double cents;

    void clear() {
        current = pending = -1;
        cents = 0;
    }

    boolean accept(int note, double offset) {
        if (current != -1 && current != note && pending != note) {
            pending = note;
            return false;
        }
        if (note != current || Math.abs(offset - cents) > 12 || offset * cents < 0)
            cents = offset;
        else
            cents += .55 * (offset - cents);
        current = note;
        pending = -1;
        return true;
    }
}
