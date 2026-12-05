package hu.steez.module;

import hu.steez.module.Mods.Painter;
import hu.steez.util.R;
import hu.steez.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.awt.Color;

/**
 * 50+ extra vizuális modul. Mind képernyő-szintű (HUD) overlay, ezért csak a DrawContext
 * fill / fillGradient hívásokat használják – nincs bennük mixin vagy verziófüggő render API.
 */
public final class Visuals {
    /** A Custom Cape modul (a Skins/Capes osztály ezt olvassa). */
    public static SteezModule cape;

    private Visuals() {}

    // ------------------------------------------------------------------ segédek
    private static SteezModule reg(String name, String desc, Painter p, double strength) {
        Mods.Fx m = new Mods.Fx(name, desc, Category.VISUAL, false, p);
        m.num("Strength", strength, 1, 100, 1);
        ModuleManager.ALL.add(m);
        return m;
    }

    private static SteezModule regAnim(String name, String desc, Painter p, double strength, double speed) {
        SteezModule m = reg(name, desc, p, strength);
        m.num("Speed", speed, 1, 10, 1);
        return m;
    }

    private static float h(int n) {
        int x = n * 0x9E3779B1; x ^= x >>> 15; x *= 0x85EBCA6B; x ^= x >>> 13;
        return (x & 0xFFFF) / 65535f;
    }

    private static double now(SteezModule m) { return System.currentTimeMillis() / 1000.0 * (m.getNum("Speed") / 3.0); }
    private static int a(SteezModule m, double mul) { return (int) Math.max(0, Math.min(255, m.getNum("Strength") * 2.55 * mul)); }

    private static void disc(DrawContext c, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            c.fill(cx - half, cy + dy, cx + half, cy + dy + 1, col);
        }
    }

    private static void glow(DrawContext c, int cx, int cy, int r, int rgb, int alpha) {
        for (int i = 5; i >= 1; i--) disc(c, cx, cy, r * i / 3 + 2, R.alpha(rgb, alpha / (i * i + 1)));
        disc(c, cx, cy, r, R.alpha(rgb, Math.min(255, alpha * 2)));
    }

    private static void skyGrad(DrawContext c, int top, int mid, int alpha, double frac) {
        int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int y1 = (int) (sh * frac * 0.5), y2 = (int) (sh * frac);
        c.fillGradient(0, 0, w, y1, R.alpha(top, alpha), R.alpha(mid, (int) (alpha * 0.75)));
        c.fillGradient(0, y1, w, y2, R.alpha(mid, (int) (alpha * 0.75)), R.alpha(mid, 0));
    }

    private static void sky(String name, String desc, int top, int mid) {
        SteezModule m = reg(name, desc, (c, mc, s) -> skyGrad(c, top, mid, a(s, 1.0), s.getNum("Height") / 100.0), 45);
        m.num("Height", 60, 20, 100, 5);
    }

    private static void edgePulse(String name, int rgb) {
        regAnim(name, "Soft pulsing " + name.toLowerCase() + " glow around the screen edges.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double pulse = 0.55 + 0.45 * Math.sin(now(s) * 2.0);
            int al = (int) (a(s, 1.0) * pulse);
            int size = 46;
            c.fillGradient(0, 0, w, size, R.alpha(rgb, al), R.alpha(rgb, 0));
            c.fillGradient(0, sh - size, w, sh, R.alpha(rgb, 0), R.alpha(rgb, al));
            for (int i = 0; i < size; i += 2) {
                int x = (int) (al * (1.0 - i / (double) size)) / 2;
                c.fill(i, 0, i + 2, sh, R.alpha(rgb, x));
                c.fill(w - i - 2, 0, w - i, sh, R.alpha(rgb, x));
            }
        }, 45, 3);
    }

    private static void aurora(String name, int c1, int c2) {
        regAnim(name, "Slow moving aurora curtains in the upper sky.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            for (int x = 0; x < w; x += 4) {
                double wave = Math.sin(x / 70.0 + t * 0.8) * 0.5 + Math.sin(x / 31.0 - t * 1.3) * 0.3;
                int top = (int) (sh * 0.06 + wave * sh * 0.06);
                int len = (int) (sh * (0.22 + 0.10 * Math.sin(x / 55.0 + t)));
                int mix = R.mix(0xFF000000 | c1, 0xFF000000 | c2, (float) (0.5 + 0.5 * Math.sin(x / 90.0 + t * 0.5))) & 0xFFFFFF;
                c.fillGradient(x, top, x + 4, top + len, R.alpha(mix, a(s, 0.8)), R.alpha(mix, 0));
            }
        }, 55, 3);
    }

    private static void drifters(String name, String desc, int count, int rgb, boolean rising, int size, double base) {
        SteezModule m = regAnim(name, desc, (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            int n = (int) (count * Math.max(0.2, s.getNum("Strength") / 50.0));
            for (int i = 0; i < n; i++) {
                double spd = 0.04 + h(i * 7 + 3) * 0.10;
                double ph = (t * spd * base + h(i)) % 1.0;
                double sway = Math.sin(t * 0.9 + i) * 14;
                int x = (int) (h(i * 3 + 1) * w + sway);
                int y = rising ? (int) ((1.0 - ph) * sh) : (int) (ph * sh);
                int al = (int) (a(s, 1.6) * Math.sin(ph * Math.PI));
                c.fill(x, y, x + size, y + size, R.alpha(rgb, al));
            }
        }, 50, 3);
        m.num("Spread", 1, 1, 3, 1);
    }

    // ------------------------------------------------------------------ regisztráció
    public static void init() {
        // ===== Custom skyk (színátmenetes ég-overlay a képernyő tetején)
        sky("Sky: Sunset", "Orange to pink sunset sky.", 0xFF5E3B, 0xFF2D7A);
        sky("Sky: Twilight", "Deep purple twilight sky.", 0x1A0B3D, 0x7B3FE4);
        sky("Sky: Midnight", "Dark blue midnight sky.", 0x02030F, 0x0B1A4D);
        sky("Sky: Blood Moon", "Dark red sky.", 0x2A0000, 0xC81414);
        sky("Sky: Cotton Candy", "Pastel pink and blue sky.", 0xFF9BD8, 0x9BC8FF);
        sky("Sky: Toxic", "Green radioactive sky.", 0x063B12, 0x4CFF3C);
        sky("Sky: Arctic", "Icy cyan sky.", 0x0E3C5C, 0x9FF2FF);
        sky("Sky: Golden Hour", "Warm golden sky.", 0xFFB347, 0xFFE29A);
        sky("Sky: Deep Ocean", "Teal to navy sky.", 0x021B2B, 0x0E8C9C);
        sky("Sky: Cherry", "Soft sakura pink sky.", 0xFFB7D5, 0xFF6FA8);
        sky("Sky: Void", "Almost black with a violet horizon.", 0x000000, 0x4B1C8C);
        sky("Sky: Neon City", "Magenta and cyan neon sky.", 0xFF1493, 0x00E5FF);

        // ===== animált égi elemek
        regAnim("Starfield", "Twinkling stars in the sky.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            for (int i = 0; i < 110; i++) {
                int x = (int) (h(i) * w), y = (int) (h(i + 500) * sh * 0.55);
                double tw = 0.5 + 0.5 * Math.sin(t * (1 + h(i + 9) * 2) + i);
                c.fill(x, y, x + 1 + (i % 9 == 0 ? 1 : 0), y + 1 + (i % 9 == 0 ? 1 : 0), R.alpha(0xFFFFFF, (int) (a(s, 1.8) * tw)));
            }
        }, 55, 3);
        regAnim("Shooting Stars", "A shooting star crosses the sky every few seconds.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s) * 0.5;
            for (int k = 0; k < 2; k++) {
                double ph = (t + k * 0.5) % 2.0;
                if (ph > 0.6) continue;
                double f = ph / 0.6;
                int x0 = (int) (h((int) (t + k) * 5 + k) * w * 0.8), y0 = (int) (h((int) (t + k) * 11 + 4) * sh * 0.25);
                for (int i = 0; i < 18; i++) {
                    int x = x0 + (int) (f * 160) - i * 4, y = y0 + (int) (f * 70) - i * 2;
                    c.fill(x, y, x + 2, y + 1, R.alpha(0xFFFFFF, (int) (a(s, 2.2) * (1 - i / 18.0) * (1 - f))));
                }
            }
        }, 60, 4);
        aurora("Aurora Green", 0x3DFF9A, 0x2AB6FF);
        aurora("Aurora Purple", 0xB45CFF, 0xFF4FD8);
        aurora("Aurora Ice", 0x7FFFF5, 0x6C8CFF);
        regAnim("Drifting Clouds", "Soft clouds drifting across the top of the screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s) * 6;
            for (int i = 0; i < 7; i++) {
                int cw = 70 + (int) (h(i) * 90), x = (int) (((h(i + 40) * (w + cw) + t * (0.6 + h(i + 3))) % (w + cw)) - cw);
                int y = (int) (sh * 0.03 + h(i + 80) * sh * 0.2);
                int al = a(s, 0.55);
                R.round(c, x, y, cw, 12, R.alpha(0xFFFFFF, al));
                R.round(c, x + cw / 6, y - 6, cw / 2, 10, R.alpha(0xFFFFFF, al));
                R.round(c, x + cw / 3, y + 6, cw / 2, 8, R.alpha(0xF0F0FF, al / 2));
            }
        }, 45, 3);
        reg("Moon", "A glowing moon in the sky.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            glow(c, (int) (w * 0.82), (int) (sh * 0.14), 16, 0xDCE6FF, a(s, 0.7));
        }, 70);
        reg("Sun", "A glowing sun in the sky.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            glow(c, (int) (w * 0.2), (int) (sh * 0.16), 18, 0xFFC247, a(s, 0.8));
        }, 70);
        regAnim("Synthwave Sun", "A retro striped sun above the horizon.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int cx = w / 2, cy = (int) (sh * 0.22), r = 34;
            double t = now(s);
            for (int dy = -r; dy <= r; dy++) {
                if (dy > 0 && ((dy + (int) (t * 4)) % 8) > (6 - dy / 6)) continue;
                int half = (int) Math.sqrt(r * r - dy * dy);
                int col = R.mix(0xFFFF4FA8, 0xFFFFD34D, (dy + r) / (float) (2 * r));
                c.fill(cx - half, cy + dy, cx + half, cy + dy + 1, R.alpha(col & 0xFFFFFF, a(s, 1.2)));
            }
        }, 70, 3);
        regAnim("Neon Grid Floor", "A perspective neon grid along the bottom of the screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            int top = (int) (sh * 0.72);
            int col = R.alpha(R.accent(), a(s, 0.9));
            for (int i = 0; i < 9; i++) {
                double f = ((i + t) % 9) / 9.0;
                int y = top + (int) (f * f * (sh - top));
                c.fill(0, y, w, y + 1, R.alpha(R.accent(), (int) (a(s, 0.9) * f)));
            }
            for (int i = -10; i <= 10; i++) {
                int x0 = w / 2 + i * 6, x1 = w / 2 + i * w / 14;
                for (int y = top; y < sh; y += 3) {
                    double f = (y - top) / (double) (sh - top);
                    int x = (int) (x0 + (x1 - x0) * f);
                    c.fill(x, y, x + 1, y + 3, R.alpha(R.accent(), (int) (a(s, 0.8) * f)));
                }
            }
        }, 55, 3);
        regAnim("Storm Flash", "Occasional lightning flashes in the sky.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double ph = (now(s) * 0.4) % 6.0;
            if (ph > 0.35) return;
            double f = 1.0 - ph / 0.35;
            c.fillGradient(0, 0, w, (int) (sh * 0.6), R.alpha(0xCFE0FF, (int) (a(s, 1.0) * f)), R.alpha(0xCFE0FF, 0));
        }, 50, 3);
        regAnim("Galaxy Swirl", "A slowly rotating spiral of stars.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s) * 0.3;
            int cx = (int) (w * 0.5), cy = (int) (sh * 0.15);
            for (int i = 0; i < 160; i++) {
                double r = 6 + i * 0.9, ang = i * 0.28 + t;
                int x = cx + (int) (Math.cos(ang) * r * 1.8), y = cy + (int) (Math.sin(ang) * r * 0.5);
                int col = R.mix(0xFF8B5CF6, 0xFF67E8F9, i / 160f) & 0xFFFFFF;
                c.fill(x, y, x + 1, y + 1, R.alpha(col, (int) (a(s, 1.5) * (1 - i / 200.0))));
            }
        }, 55, 3);

        // ===== lebegő részecske-overlayek
        drifters("Rain", "Rain streaks falling over the screen.", 90, 0x9CC4FF, false, 1, 9);
        drifters("Snowfall", "Snowflakes drifting down.", 70, 0xFFFFFF, false, 2, 2);
        drifters("Cherry Petals", "Pink petals drifting through the air.", 45, 0xFF8FC0, false, 3, 2.5);
        drifters("Fireflies", "Slowly floating yellow-green lights.", 32, 0xD8FF5C, true, 2, 1.2);
        drifters("Embers", "Orange sparks rising up.", 50, 0xFF8A2B, true, 2, 3);
        drifters("Bubbles", "Bubbles floating up.", 28, 0xA8E6FF, true, 3, 1.5);
        drifters("Confetti", "Colorful confetti falling.", 60, 0xFFD34D, false, 2, 3);
        drifters("Dust Motes", "Tiny floating dust specks.", 45, 0xFFF2CF, true, 1, 0.8);
        drifters("Sparkles", "Bright sparkles around the screen.", 40, 0xFFFFFF, true, 2, 2);
        regAnim("Matrix Rain", "Green digital rain.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            for (int col = 0; col < w / 12; col++) {
                double head = ((t * (3 + h(col) * 5) * 6 + h(col + 200) * sh) % (sh + 120)) - 60;
                for (int k = 0; k < 9; k++) {
                    int y = (int) head - k * 10;
                    if (y < -10 || y > sh) continue;
                    String ch = String.valueOf((char) ('A' + (int) (h(col * 31 + k + (int) (t * 4)) * 26)));
                    R.text(c, ch, col * 12, y, R.alpha(k == 0 ? 0xDDFFDD : 0x22E36B, (int) (a(s, 1.6) * (1 - k / 9.0))));
                }
            }
        }, 40, 3);

        // ===== képernyő-effektek
        reg("Glass Frame", "A frosted glass border around the screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int t = 8, al = a(s, 0.5);
            c.fill(0, 0, w, t, R.alpha(0xFFFFFF, al / 2)); c.fill(0, sh - t, w, sh, R.alpha(0xFFFFFF, al / 2));
            c.fill(0, t, t, sh - t, R.alpha(0xFFFFFF, al / 2)); c.fill(w - t, t, w, sh - t, R.alpha(0xFFFFFF, al / 2));
            R.outline(c, t, t, w - 2 * t, sh - 2 * t, R.alpha(0xFFFFFF, al * 2));
            c.fillGradient(0, 0, w, t, R.alpha(0xFFFFFF, al), R.alpha(0xFFFFFF, 0));
        }, 35);
        reg("Scanlines", "Thin CRT scanlines.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            for (int y = 0; y < sh; y += 3) c.fill(0, y, w, y + 1, R.alpha(0x000000, a(s, 0.5)));
        }, 25);
        reg("Chromatic Edges", "Red and cyan color fringes on the left and right edges.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            for (int i = 0; i < 26; i += 2) {
                int al = (int) (a(s, 0.8) * (1 - i / 26.0));
                c.fill(i, 0, i + 2, sh, R.alpha(0xFF2040, al)); c.fill(w - i - 2, 0, w - i, sh, R.alpha(0x20E0FF, al));
            }
        }, 40);
        reg("Corner Glow", "Accent-colored glow in the four corners.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int[][] cs = {{0, 0}, {w, 0}, {0, sh}, {w, sh}};
            for (int[] p : cs) for (int r = 90; r > 0; r -= 10) disc(c, p[0], p[1], r, R.alpha(R.accent(), a(s, 0.22)));
        }, 40);
        edgePulse("Pulse Purple", 0xA855F7);
        edgePulse("Pulse Blue", 0x3B82F6);
        edgePulse("Pulse Pink", 0xEC4899);
        edgePulse("Pulse Green", 0x10B981);
        edgePulse("Pulse Gold", 0xF59E0B);
        regAnim("Speed Lines", "Streaks from the edges while you move fast.", (c, mc, s) -> {
            if (Stats.speed < 6) return;
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s);
            double k = Math.min(1.0, (Stats.speed - 6) / 10.0);
            for (int i = 0; i < 36; i++) {
                double ang = h(i) * Math.PI * 2;
                double len = 40 + h(i + 70) * 70 + 20 * Math.sin(t * 6 + i);
                for (int j = 0; j < len; j += 3) {
                    double d = 0.5 + (j + h(i + 9) * 200) / 700.0;
                    int x = (int) (w / 2 + Math.cos(ang) * w * d * 0.62), y = (int) (sh / 2 + Math.sin(ang) * sh * d * 0.62);
                    c.fill(x, y, x + 2, y + 1, R.alpha(0xFFFFFF, (int) (a(s, 1.0) * k * (1 - j / len))));
                }
            }
        }, 40, 3);
        reg("Motion Blur", "Smeared edge streaks that follow your camera turns and speed (screen-space approximation).", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            float yaw = mc.player.getYaw(), pitch = mc.player.getPitch();
            float dy = Math.abs(yaw - prevYaw), dp = Math.abs(pitch - prevPitch);
            prevYaw = yaw; prevPitch = pitch;
            smooth = smooth * 0.82 + Math.min(1.0, (dy + dp) / 14.0 + Stats.speed / 40.0) * 0.18;
            int al = (int) (a(s, 1.1) * smooth);
            if (al < 4) return;
            int bw = (int) (w * 0.22);
            c.fillGradient(0, 0, bw, sh, R.alpha(0xFFFFFF, al / 3), R.alpha(0xFFFFFF, 0));
            for (int i = 0; i < bw; i += 3) {
                int x = bw - i;
                c.fill(x, 0, x + 3, sh, R.alpha(0xFFFFFF, (int) (al * (1 - i / (double) bw) / 6)));
                c.fill(w - x - 3, 0, w - x, sh, R.alpha(0xFFFFFF, (int) (al * (1 - i / (double) bw) / 6)));
            }
            c.fillGradient(0, 0, w, sh / 6, R.alpha(0x000000, al / 2), R.alpha(0x000000, 0));
            c.fillGradient(0, sh - sh / 6, w, sh, R.alpha(0x000000, 0), R.alpha(0x000000, al / 2));
        }, 60);
        reg("Crosshair Ring", "A thin accent ring around the crosshair.", (c, mc, s) -> {
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            for (int d = 0; d < 360; d += 12) {
                int x = cx + (int) Math.round(Math.cos(Math.toRadians(d)) * 9), y = cy + (int) Math.round(Math.sin(Math.toRadians(d)) * 9);
                c.fill(x, y, x + 1, y + 1, R.alpha(R.accent(), a(s, 2.0)));
            }
        }, 60);
        regAnim("Crosshair Pulse", "A pulsing dot in the middle of the screen.", (c, mc, s) -> {
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            int r = 2 + (int) (3 * Math.abs(Math.sin(now(s) * 2)));
            disc(c, cx, cy, r, R.alpha(R.accent(), a(s, 1.4)));
        }, 60, 3);
        reg("Light Leak", "Warm diagonal light leaking in from the corner.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            for (int i = 0; i < 90; i++) {
                int x = (int) (w * 0.55 + i * 3), y0 = 0;
                c.fillGradient(x, y0, x + 3, sh / 2, R.alpha(0xFFA24A, (int) (a(s, 0.5) * (1 - i / 90.0))), R.alpha(0xFF4A7A, 0));
            }
        }, 40);
        regAnim("Film Grain", "Subtle animated film grain.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int fr = (int) (System.currentTimeMillis() / 90);
            for (int i = 0; i < 260; i++) {
                int x = (int) (h(i + fr * 977) * w), y = (int) (h(i * 3 + fr * 131) * sh);
                c.fill(x, y, x + 1, y + 1, R.alpha(h(i) > 0.5f ? 0xFFFFFF : 0x000000, a(s, 0.5)));
            }
        }, 30, 3);
        regAnim("Bokeh", "Soft out-of-focus light circles.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s) * 0.4;
            for (int i = 0; i < 14; i++) {
                int x = (int) (h(i) * w + Math.sin(t + i) * 12), y = (int) (sh * 0.65 + h(i + 30) * sh * 0.35);
                int col = Color.HSBtoRGB(h(i + 60), 0.5f, 1f) & 0xFFFFFF;
                disc(c, x, y, 6 + (int) (h(i + 9) * 10), R.alpha(col, a(s, 0.25)));
            }
        }, 45, 3);
        regAnim("Rainbow Border", "An animated rainbow border.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            double t = now(s) * 0.15;
            int seg = 10;
            for (int x = 0; x < w; x += seg) {
                int col = Color.HSBtoRGB((float) ((x / (double) w + t) % 1.0), 0.65f, 1f) & 0xFFFFFF;
                c.fill(x, 0, x + seg, 2, R.alpha(col, a(s, 2.0))); c.fill(x, sh - 2, x + seg, sh, R.alpha(col, a(s, 2.0)));
            }
            for (int y = 0; y < sh; y += seg) {
                int col = Color.HSBtoRGB((float) ((y / (double) sh + t) % 1.0), 0.65f, 1f) & 0xFFFFFF;
                c.fill(0, y, 2, y + seg, R.alpha(col, a(s, 2.0))); c.fill(w - 2, y, w, y + seg, R.alpha(col, a(s, 2.0)));
            }
        }, 60, 3);
        reg("Horizon Glow", "A soft accent glow along the bottom of the screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            c.fillGradient(0, sh - 70, w, sh, R.alpha(R.accent(), 0), R.alpha(R.accent(), a(s, 0.7)));
        }, 40);
        reg("Ground Fog", "Low mist at the bottom of the screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            c.fillGradient(0, sh - 110, w, sh, R.alpha(0xCFD8E8, 0), R.alpha(0xCFD8E8, a(s, 0.55)));
        }, 40);
        reg("Bloom", "A soft bright haze at the top and bottom.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            c.fillGradient(0, 0, w, sh / 4, R.alpha(0xFFFFFF, a(s, 0.5)), R.alpha(0xFFFFFF, 0));
            c.fillGradient(0, sh - sh / 5, w, sh, R.alpha(0xFFFFFF, 0), R.alpha(0xFFFFFF, a(s, 0.35)));
        }, 30);
        regAnim("Glitch Bars", "Brief horizontal glitch bars.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int fr = (int) (System.currentTimeMillis() / 140);
            if (h(fr) < 0.82f) return;
            for (int i = 0; i < 4; i++) {
                int y = (int) (h(fr * 5 + i) * sh), hh = 2 + (int) (h(fr * 9 + i) * 6), x = (int) (h(fr + i) * w * 0.4);
                c.fill(x, y, x + (int) (w * 0.4), y + hh, R.alpha(i % 2 == 0 ? 0xFF2D55 : 0x2DF0FF, a(s, 0.7)));
            }
        }, 50, 3);
        reg("Vaporwave Tint", "Pink to cyan gradient over the whole screen.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            c.fillGradient(0, 0, w, sh, R.alpha(0xFF5CC8, a(s, 0.35)), R.alpha(0x33D9FF, a(s, 0.35)));
        }, 30);
        reg("Dim Screen", "Slightly darkens the whole screen.", (c, mc, s) ->
                c.fill(0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), R.alpha(0x000000, a(s, 0.6))), 20);
        reg("Letterbox Glow", "Glowing lines at the top and bottom edges.", (c, mc, s) -> {
            int w = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            c.fillGradient(0, 0, w, 3, R.alpha(R.accent(), a(s, 1.6)), R.alpha(R.accent(), 0));
            c.fillGradient(0, sh - 3, w, sh, R.alpha(R.accent(), 0), R.alpha(R.accent(), a(s, 1.6)));
        }, 50);

        // ===== particle aura + custom cape
        ModuleManager.ALL.add(new Aura());
        cape = new Mods.Flag("Custom Cape", "Gives you a custom cape (only you see it). Pick the style in the settings.", Category.VISUAL);
        cape.num("Style", 0, 0, hu.steez.util.Capes.NAMES.length - 1, 1);
        ModuleManager.ALL.add(cape);
    }

    private static float prevYaw, prevPitch;
    private static double smooth;
}
