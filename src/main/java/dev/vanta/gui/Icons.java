package dev.vanta.gui;

import dev.vanta.module.Category;

/** Vector icons on a 12x12 grid. Each array is a polyline of x,y pairs. */
public final class Icons {
    private static final float[][][] PATHS = {
        {{2,2, 10,10}, {10,2, 2,10}, {1.5f,7.5f, 4.5f,10.5f}, {10.5f,7.5f, 7.5f,10.5f}},
        {{2,2.5f, 6,6, 2,9.5f}, {6.5f,2.5f, 10.5f,6, 6.5f,9.5f}},
        {{1,6, 3.5f,3.5f, 6,2.8f, 8.5f,3.5f, 11,6, 8.5f,8.5f, 6,9.2f, 3.5f,8.5f, 1,6}, {6,6, 6,6.1f}},
        {{6,1.5f, 8,2.5f, 8,5, 6,6, 4,5, 4,2.5f, 6,1.5f}, {2,11, 2.5f,9, 4,8, 8,8, 9.5f,9, 10,11}},
        {{6,1, 9.5f,2.5f, 11,6, 9.5f,9.5f, 6,11, 2.5f,9.5f, 1,6, 2.5f,2.5f, 6,1}, {1,6, 11,6}, {6,1, 4,4, 4,8, 6,11, 8,8, 8,4, 6,1}},
        {{3,3, 3,3.1f}, {9,3, 9,3.1f}, {3,9, 3,9.1f}, {9,9, 9,9.1f}}
    };

    public static void draw(Draw d, Category c, float x, float y, float size, int color) {
        float s = size / 12, w = c == Category.MISC ? 2.6f * s : 1.15f * s;
        for (float[] p : PATHS[c.ordinal()])
            for (int i = 0; i + 3 < p.length; i += 2)
                d.line(x + p[i] * s, y + p[i + 1] * s, x + p[i + 2] * s, y + p[i + 3] * s, w, color);
    }

    /** The Vanta mark. progress draws the two strokes in sequence. */
    public static void logo(Draw d, float x, float y, float progress) {
        float a = Math.min(1, progress * 2), b = Math.max(0, progress * 2 - 1);
        if (a > 0) d.line(x, y, x + 6 * a, y + 14 * a, 3, Theme.EMERALD);
        if (b > 0) d.line(x + 6, y + 14, x + 6 + 7 * b, y + 14 - 14 * b, 1.8f, Theme.MINT);
    }
}
