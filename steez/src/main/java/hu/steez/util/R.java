package hu.steez.util;

import hu.steez.Config;
import hu.steez.module.ModuleManager;
import hu.steez.module.SteezModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/** Rajzoló segédek + logó + HUD layout. */
public final class R {
    public static final int[] ACCENTS = {0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B, 0xFFEC4899};
    public static final int LOGO_W = LogoPx.W, LOGO_H = LogoPx.H;

    private static Text logo;
    private static int cx = 4, cy = 24, colW = 0;

    private R() {}

    public static MinecraftClient mc() { return MinecraftClient.getInstance(); }
    public static int accent() {
        if (ModuleManager.rainbow != null && ModuleManager.rainbow.enabled) {
            return 0xFF000000 | java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 6000L) / 6000f, 0.55f, 1f);
        }
        return ACCENTS[Math.floorMod(Config.accent, ACCENTS.length)];
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24);
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Lekerekített sarkú téglalap (kb. 2 px sugár). */
    public static void round(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 2, y, x + w - 2, y + h, col);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, col);
        c.fill(x, y + 2, x + w, y + h - 2, col);
    }

    public static void roundOutline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 2, y, x + w - 2, y + 1, col);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, col);
        c.fill(x, y + 2, x + 1, y + h - 2, col);
        c.fill(x + w - 1, y + 2, x + w, y + h - 2, col);
        c.fill(x + 1, y + 1, x + 2, y + 2, col);
        c.fill(x + w - 2, y + 1, x + w - 1, y + 2, col);
        c.fill(x + 1, y + h - 2, x + 2, y + h - 1, col);
        c.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, col);
    }
    public static int alpha(int rgb, int a) { return ((Math.max(0, Math.min(255, a))) << 24) | (rgb & 0xFFFFFF); }
    public static int w(String s) { return mc().textRenderer.getWidth(s); }

    public static void text(DrawContext c, String s, int x, int y, int col) {
        c.drawTextWithShadow(mc().textRenderer, s, x, y, col);
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int col) { c.fill(x, y, x + w, y + h, col); }

    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y, x + 1, y + h, col);
        c.fill(x + w - 1, y, x + w, y + h, col);
    }

    public static String fit(String s, int maxW) {
        if (w(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && w(t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }

    /** Szöveges logó (chat, tab, nametag): kép-logó vagy tartalék [SC] jelvény. */
    public static Text badgeText() {
        if (ModuleManager.logoStyle != null && ModuleManager.logoStyle.getBool("Text badge")) {
            return Text.literal("[SC]").setStyle(Style.EMPTY.withColor(accent() & 0xFFFFFF));
        }
        return logoText();
    }

    /** A Steez logó mint egyedi betűtípusú karakter (assets/steezclient/font/logo.json). */
    public static Text logoText() {
        if (logo == null) {
            logo = Text.literal("\uE000").setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("steezclient", "logo"))));
        }
        return logo;
    }

    /** Pixelekből kirajzolt logó (nem függ a betűtípustól, ezért mindig látszik). */
    public static void logo(DrawContext c, int x, int y) {
        LogoPx.draw(c, x + 1, y + 1, 0xAA000000);
        LogoPx.draw(c, x, y, 0xFFFFFFFF);
    }

    // ---- HUD layout ----
    public static void resetLayout() { cx = 4; cy = 24; colW = 0; }

    private static void place(SteezModule m, DrawContext c, int w, int h) {
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        if (m.x < 0 || m.y < 0) {
            if (cy + h > sh - 24) { cx += colW + 6; cy = 24; colW = 0; }
            m.x = cx; m.y = cy; cy += h + 4; colW = Math.max(colW, w);
        }
        if (m.x > sw - w) m.x = Math.max(0, sw - w);
        if (m.y > sh - h) m.y = Math.max(0, sh - h);
    }

    /** Doboz háttér + elhelyezés; a modul w/h értékét is beállítja. */
    public static void box(SteezModule m, DrawContext c, int w, int h) {
        place(m, c, w, h);
        m.w = w; m.h = h;
        if (hudBg()) {
            int a = (int) (2.55 * (ModuleManager.hudStyle == null ? 60 : ModuleManager.hudStyle.getNum("Opacity")));
            round(c, m.x, m.y, w, h, alpha(0x101018, a));
            if (ModuleManager.hudStyle == null || ModuleManager.hudStyle.getBool("Glass")) glass(c, m.x, m.y, w, h);
            if (ModuleManager.hudStyle == null || ModuleManager.hudStyle.getBool("Accent Bar")) c.fill(m.x + 1, m.y + 2, m.x + 3, m.y + h - 2, accent());
        }
    }

    /** Üveges hatás: felső fény, átlós tükröződés-csíkok és halvány keret. */
    public static void glass(DrawContext c, int x, int y, int w, int h) {
        c.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, alpha(0xFFFFFF, 34), alpha(0xFFFFFF, 6));
        c.fillGradient(x + 1, y + h / 2, x + w - 1, y + h - 1, alpha(0xFFFFFF, 0), alpha(accent(), 22));
        for (int i = 0; i < 3; i++) {
            int sx = x + w / 3 + i * 7;
            for (int k = 0; k < h - 2; k += 2) {
                int px = sx - k / 3;
                if (px > x + 2 && px + 3 < x + w - 2) c.fill(px, y + 1 + k, px + (i == 1 ? 1 : 3), y + 3 + k, alpha(0xFFFFFF, i == 1 ? 18 : 9));
            }
        }
        c.fill(x + 3, y, x + w - 3, y + 1, alpha(0xFFFFFF, 110));
        roundOutline(c, x, y, w, h, alpha(0xFFFFFF, 46));
    }

    public static boolean hudBg() { return ModuleManager.hudStyle == null || ModuleManager.hudStyle.enabled; }

    /** Szöveges panel ("Label: érték" sorok). */
    public static void panel(SteezModule m, DrawContext c, List<String> lines) {
        int lh = 11, w = 0;
        for (String l : lines) w = Math.max(w, w(l));
        w += 12;
        int h = lines.size() * lh + 3;
        box(m, c, w, h);
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            int ty = m.y + 3 + i * lh, tx = m.x + 6;
            int k = l.indexOf(": ");
            if (k > 0) {
                String label = l.substring(0, k + 2);
                text(c, label, tx, ty, 0xFFB4B4C8);
                text(c, l.substring(k + 2), tx + w(label), ty, 0xFFFFFFFF);
            } else {
                text(c, l, tx, ty, 0xFFFFFFFF);
            }
        }
    }
}
