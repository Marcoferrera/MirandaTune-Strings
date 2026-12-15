package io.github.marcoferrera.strings;

public class PitchDisplayTest {
    public static void main(String[] args) {
        PitchDisplay p = new PitchDisplay();
        if (!p.accept(23, 0) || p.accept(35, 0) || !p.accept(23, 6))
            throw new AssertionError();
        if (!(p.cents > 0 && p.cents < 6))
            throw new AssertionError();
        if (p.accept(28, 30) || !p.accept(28, 29) || p.cents != 29)
            throw new AssertionError();
        p.clear();
        if (!p.accept(40, -2) || p.cents != -2)
            throw new AssertionError();
        System.out.println("PitchDisplay OK");
    }
}
