package hu.steez.util;

import net.minecraft.client.gui.DrawContext;

/** A Steez logó pixelekből kirajzolva (betűtípus nélkül, ezért mindig látszik). */
public final class LogoPx {
    public static final int W = 24, H = 12;
    /** x, y, szélesség hármasok (futások). */
    private static final int[] RUNS = {6,0,5,18,0,5,4,1,8,16,1,8,3,2,3,9,2,3,14,2,4,21,2,3,3,3,2,14,3,2,22,3,2,3,4,3,13,4,3,3,5,6,12,5,3,5,6,5,12,6,2,7,7,3,12,7,2,1,8,1,7,8,3,11,8,3,19,8,2,0,9,2,7,9,2,11,9,4,18,9,3,0,10,9,12,10,8,1,11,6,13,11,5};

    private LogoPx() {}

    public static void draw(DrawContext c, int x, int y, int color) {
        for (int i = 0; i < RUNS.length; i += 3) {
            c.fill(x + RUNS[i], y + RUNS[i + 1], x + RUNS[i] + RUNS[i + 2], y + RUNS[i + 1] + 1, color);
        }
    }
}
