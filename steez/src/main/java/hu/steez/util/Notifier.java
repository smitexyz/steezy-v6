package hu.steez.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public final class Notifier {
    private static final class Note {
        final String text; final boolean on; final long t; final boolean toggle;
        Note(String text, boolean on, long t, boolean toggle) { this.text = text; this.on = on; this.t = t; this.toggle = toggle; }
    }

    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2400;

    private Notifier() {}

    public static void push(String module, boolean on) {
        NOTES.add(new Note(module, on, System.currentTimeMillis(), true));
        while (NOTES.size() > 5) NOTES.remove(0);
    }

    /** Szabad szöveges értesítés (pl. említés a chatben). */
    public static void pushText(String text, boolean good) {
        NOTES.add(new Note(text, good, System.currentTimeMillis(), false));
        while (NOTES.size() > 5) NOTES.remove(0);
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.t > LIFE);
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int y = sh - 44;
        for (int i = NOTES.size() - 1; i >= 0; i--) {
            Note n = NOTES.get(i);
            long age = now - n.t;
            String label = n.toggle ? n.text + "  " + (n.on ? "ON" : "OFF") : n.text;
            int w = R.w(label) + 18, h = 16;
            int slide = age < 220 ? (int) ((220 - age) * (w + 8) / 220) : 0;
            int fade = age > LIFE - 400 ? (int) ((LIFE - age) * 255 / 400) : 255;
            fade = Math.max(8, Math.min(255, fade));
            int x = sw - w - 8 + slide;
            c.fill(x, y, x + w, y + h, R.alpha(0xFF101018, Math.min(fade, 215)));
            c.fill(x, y, x + 2, y + h, R.alpha(n.on ? 0xFF22C55E : 0xFFEF4444, fade));
            R.text(c, label, x + 8, y + 4, R.alpha(0xFFFFFFFF, Math.max(fade, 40)));
            y -= h + 4;
        }
    }
}
