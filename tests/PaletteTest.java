package app.chatgpt.flow;

class PaletteTest {
    private static double luminance(int color) {
        double[] weights = {.2126, .7152, .0722};
        double sum = 0;
        for (int channel = 0; channel < weights.length; channel++) {
            double component = ((color >>> (16 - channel * 8)) & 255) / 255.;
            sum += weights[channel] * (component <= .04045
                    ? component / 12.92 : Math.pow((component + .055) / 1.055, 2.4));
        }
        return sum;
    }

    private static int checkMesh(int base, int strength, int[] stops, int[] glows, String label) {
        int tested = 0;
        for (int stop : stops) {
            for (int mask = 0; mask < 1 << glows.length; mask++) {
                int color = stop;
                for (int i = 0; i < glows.length; i++) {
                    if ((mask & (1 << i)) != 0) {
                        color = Palette.blend(color, glows[i], (glows[i] >>> 24) / 255f);
                    }
                }
                double light = luminance(color);
                double contrast = Palette.isDark(base) ? 1.05 / (light + .05) : (light + .05) / .05;
                if (contrast < 4.5) throw new AssertionError(label + " contrast: " + contrast);
                if ((color >>> 24) != 255) throw new AssertionError(label + " background must be opaque");
                if (strength == 0 && color != base) throw new AssertionError(label + " zero strength");
                tested++;
            }
        }
        return tested;
    }

    public static void main(String[] args) {
        int tested = 0;
        int[] bases = {0xff000000, 0xff171717, 0xff212121, 0xfff9f9f9, 0xffffffff};
        for (String theme : Palette.THEME_IDS) {
            for (int base : bases) {
                for (int strength = 0; strength <= 100; strength += 5) {
                    tested += checkMesh(base, strength,
                            Palette.meshBase(base, strength, theme),
                            Palette.meshGlows(base, strength, theme),
                            "theme=" + theme);
                }
            }
        }
        // Verify Material You dynamic accents maintain >= 4.5:1 contrast even with extreme black/white/saturated inputs.
        int[][] extremeAccents = {
                {0xff000000, 0xff000000, 0xff000000},
                {0xffffffff, 0xffffffff, 0xffffffff},
                {0xffff0000, 0xff00ff00, 0xff0000ff},
                {0xffffcc00, 0xff00d4ff, 0xffff2e93}
        };
        for (int[] accents : extremeAccents) {
            for (int base : bases) {
                for (int strength : new int[]{0, 35, 70, 100}) {
                    tested += checkMesh(base, strength,
                            Palette.materialYouBase(base, strength, accents),
                            Palette.materialYouGlows(base, strength, accents),
                            "materialYou");
                }
            }
        }
        if (!Palette.THEME_AURORA.equals(Palette.normalizeTheme("unknown"))) {
            throw new AssertionError("Unknown theme must fall back to aurora");
        }
        if (!Palette.BG_MODE_FLOW.equals(Palette.normalizeBgMode("invalid"))) {
            throw new AssertionError("Unknown bgMode must fall back to flow");
        }
        for (int speed = 2; speed <= 100; speed++) {
            if (Palette.durationMs(speed) >= Palette.durationMs(speed - 1)) {
                throw new AssertionError("Increasing speed must shorten the cycle");
            }
        }
        System.out.println("PASS: " + tested + " 6-theme & Material You palette samples, text contrast and speed settings");
    }
}
