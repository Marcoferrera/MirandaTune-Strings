#include <algorithm>
#include <cmath>
#include <vector>

constexpr double kPi = 3.14159265358979323846;

static double processStringBufferImpl(const double* buffer, int length, int sampleRate,
                                      double* confidence) {
    if (confidence != nullptr) *confidence = 0.0;
    if (buffer == nullptr || length <= 0 || sampleRate <= 0) return 0.0;

    // RMS para detectar silêncio
    double sumSq = 0.0;
    for (int i = 0; i < length; i++) sumSq += buffer[i] * buffer[i];
    double rms = std::sqrt(sumSq / (double)length);
    if (rms < 0.01) return 0.0;

    // Limites dinâmicos de frequência
    const double minFreq = 27.0;
    const double maxFreq = 2400.0;
    int tauMin = (int)std::floor((double)sampleRate / maxFreq);
    int tauMax = (int)std::ceil((double)sampleRate / minFreq);
    if (tauMin < 1) tauMin = 1;
    if (tauMax >= length / 2) tauMax = length / 2 - 1;
    if (tauMax <= tauMin) return 0.0;

    // Conservar a janela de 30 Hz nos registros usuais e normalizar as
    // últimas defasagens pela quantidade de pares disponíveis no Si grave.
    const int windowSize = length - std::min(tauMax, sampleRate / 30);
    std::vector<double> diff(tauMax + 1);
    std::vector<double> cmndf(tauMax + 1, 1.0);
    double running = 0;
    int tauEstimate = -1;
    for (int tau = 1; tau <= tauMax; ++tau) {
        int pairs = std::min(windowSize, length - tau);
        double sum = 0;
        for (int j = 0; j < pairs; ++j) {
            double d = buffer[j] - buffer[j + tau];
            sum += d * d;
        }
        diff[tau] = sum / pairs;
        running += diff[tau];
        if (running > 0) cmndf[tau] = diff[tau] * tau / running;
        // O primeiro mínimo válido já tem os dois vizinhos para interpolar.
        if (tau > tauMin && cmndf[tau - 1] < .15 && cmndf[tau] >= cmndf[tau - 1]) {
            tauEstimate = tau - 1;
            break;
        }
    }
    if (tauEstimate < 0) return 0.0;

    // (d) Interpolação parabólica
    double betterTau = (double)tauEstimate;
    if (tauEstimate > 0 && tauEstimate < tauMax) {
        // Nos graves, preservar o mínimo normalizado. Nos agudos, evitar o
        // viés da normalização quando há poucas amostras por período.
        const auto& curve = tauEstimate >= 100 ? cmndf : diff;
        double x0 = curve[tauEstimate - 1];
        double x1 = curve[tauEstimate];
        double x2 = curve[tauEstimate + 1];
        double denom = 2.0 * (2.0 * x1 - x2 - x0);
        if (denom != 0.0) {
            betterTau = (double)tauEstimate + (x2 - x0) / denom;
        }
    }
    if (betterTau <= 0.0) return 0.0;

    const double frequency = (double)sampleRate / betterTau;

    // Uma mistura de duas cordas pode ser periódica no maior divisor comum
    // das notas, mesmo sem haver energia nessa fundamental. Exige suporte
    // espectral na frequência encontrada, preservando harmônicos dominantes.
    double fundamentalMagnitude = 0.0;
    double maxHarmonicMagnitude = 0.0;
    for (int harmonic = 1; harmonic <= 4; harmonic++) {
        const double hz = frequency * harmonic;
        if (hz >= sampleRate / 2.0) break;
        double real = 0.0;
        double imaginary = 0.0;
        for (int i = 0; i < length; i++) {
            const double window = 0.5 * (1.0 - std::cos(2.0 * kPi * i / (length - 1)));
            const double phase = 2.0 * kPi * hz * i / sampleRate;
            real += buffer[i] * window * std::cos(phase);
            imaginary -= buffer[i] * window * std::sin(phase);
        }
        const double magnitude = std::hypot(real, imaginary);
        if (harmonic == 1)
            fundamentalMagnitude = magnitude;
        else
            maxHarmonicMagnitude = std::max(maxHarmonicMagnitude, magnitude);
    }
    if (maxHarmonicMagnitude > 0.0 && fundamentalMagnitude < 0.15 * maxHarmonicMagnitude)
        return 0.0;

    if (confidence != nullptr) {
        *confidence = std::max(0.0, std::min(1.0, 1.0 - cmndf[tauEstimate]));
    }
    return frequency;
}

static double detect(const double* x, int n, int) {
    double confidence = 0;
    const double frequency = processStringBufferImpl(x, n, 22050, &confidence);
    return confidence >= 0.75 ? frequency : 0;
}

#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jdouble JNICALL Java_io_github_marcoferrera_strings_MainActivity_measure(
    JNIEnv* env, jclass, jshortArray data, jint type) {
    int n = env->GetArrayLength(data);
    std::vector<short> pcm(n);
    env->GetShortArrayRegion(data, 0, n, pcm.data());
    std::vector<double> x(n);
    for (int i = 0; i < n; i++) x[i] = pcm[i] / 32768.;
    return detect(x.data(), n, type);
}
#endif
