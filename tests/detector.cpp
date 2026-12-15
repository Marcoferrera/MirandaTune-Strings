#include <iostream>
#include <random>

#include "../src/main/cpp/engine.cpp"
int main() {
    const int n = 2304;
    double x[n] = {};
    if (detect(x, n, 0) != 0) return 1;
    std::mt19937 gen(42);
    std::normal_distribution<double> noise(0, 0.02);
    for (auto& v : x) v = noise(gen);
    if (detect(x, n, 0) != 0) return 2;
    std::pair<double, int> samples[] = {{30.87, 0}, {41.2, 0},   {82.41, 0},  {110, 0}, {146.83, 0},
                                        {196, 0},   {246.94, 0}, {329.63, 0}, {440, 0}};
    for (auto [f, t] : samples) {
        for (int i = 0; i < n; i++)
            x[i] = 0.55 * sin(2 * kPi * f * i / 22050) * exp(-0.6 * i / n) + noise(gen) * .05;
        double y = detect(x, n, t);
        std::cout << f << " -> " << y << std::endl;
        if (!(y > 0) || fabs(1200 * log2(y / f)) > 5) return 3;
    }
    double worst = 0;
    int tested = 0;
    for (int a4 : {415, 440, 466}) {
        for (int midi = 23; midi <= 96; ++midi) {
            double f = a4 * std::pow(2., (midi - 69) / 12.);
            for (int i = 0; i < n; i++) {
                double phase = 2 * kPi * f * i / 22050;
                x[i] = (.48 * sin(phase) + .07 * sin(2 * phase)) * exp(-.35 * i / n);
            }
            double error = std::abs(1200 * log2(detect(x, n, 0) / f));
            if (!(error <= 2)) {
                std::cerr << "FAIL " << f << " Hz: " << error << " cents" << std::endl;
                return 4;
            }
            worst = std::max(worst, error);
            tested++;
        }
    }
    std::cout << tested << " pitches, max cents " << worst << std::endl;
}
