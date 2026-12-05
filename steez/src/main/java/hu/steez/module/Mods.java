package hu.steez.module;

import hu.steez.util.Input;
import hu.steez.util.Notifier;
import hu.steez.util.DonutRoom;
import hu.steez.util.Lyrics;
import hu.steez.util.Spotify;
import hu.steez.util.R;
import hu.steez.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Egyedi kinézetű / viselkedésű modulok. */
public final class Mods {
    private Mods() {}

    // ---------------------------------------------------------------- Flag (csak kapcsoló)
    public static final class Flag extends SteezModule {
        public Flag(String name, String desc, Category cat) { super(name, desc, cat); }
    }

    // ---------------------------------------------------------------- Watermark
    public static final class Watermark extends SteezModule {
        public Watermark() {
            super("Watermark", "Steez logo, name and FPS in the corner.", Category.VISUAL);
            draggable = true; x = 4; y = 4;
            bool("Show FPS", true);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            String tail = getBool("Show FPS") ? "  |  " + mc.getCurrentFps() + " FPS" : "";
            String title = "STEEZ";
            String sub = " CLIENT";
            int w = 8 + R.LOGO_W + 4 + R.w(title) + R.w(sub) + R.w(tail) + 8;
            R.box(this, c, w, 16);
            R.logo(c, x + 6, y + 2);
            int tx = x + 6 + R.LOGO_W + 4;
            R.text(c, title, tx, y + 4, R.accent());
            R.text(c, sub, tx + R.w(title), y + 4, 0xFFFFFFFF);
            if (!tail.isEmpty()) R.text(c, tail, tx + R.w(title) + R.w(sub), y + 4, 0xFFB4B4C8);
        }
    }

    // ---------------------------------------------------------------- Module list
    public static final class ModuleList extends SteezModule {
        public ModuleList() {
            super("Module List", "List of enabled modules on the right.", Category.VISUAL);
            bool("Include HUD modules", false);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            List<SteezModule> on = new ArrayList<>();
            boolean hud = getBool("Include HUD modules");
            for (SteezModule m : ModuleManager.ALL) {
                if (!m.enabled || m == this) continue;
                if (!hud && m.draggable) continue;
                on.add(m);
            }
            on.sort((a, b) -> R.w(b.name) - R.w(a.name));
            int sw = c.getScaledWindowWidth();
            int y = 3;
            for (SteezModule m : on) {
                int w = R.w(m.name) + 10;
                c.fill(sw - w - 2, y, sw - 2, y + 11, 0x99101018);
                c.fill(sw - 2, y, sw, y + 11, R.accent());
                R.text(c, m.name, sw - w + 3, y + 2, 0xFFFFFFFF);
                y += 11;
            }
        }
    }

    // ---------------------------------------------------------------- Notifications
    public static final class Notifications extends SteezModule {
        public Notifications() { super("Notifications", "Pop-up when a module is toggled.", Category.VISUAL); }
        @Override public void render(DrawContext c, MinecraftClient mc) { Notifier.render(c, mc); }
    }

    // ---------------------------------------------------------------- Armor status
    public static final class Armor extends SteezModule {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        public Armor() {
            super("Armor Status", "Armor icons with durability in percent.", Category.HUD);
            draggable = true;
            bool("Show percent", true);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            R.box(this, c, getBool("Show percent") ? 52 : 24, 4 * 18 + 2);
            for (int i = 0; i < 4; i++) {
                ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
                int ry = y + 1 + i * 18;
                if (st.isEmpty()) continue;
                c.drawItem(st, x + 4, ry);
                if (getBool("Show percent") && st.isDamageable()) {
                    int pct = pct(st);
                    int col = pct > 50 ? 0xFF55FF55 : pct > 25 ? 0xFFFFFF55 : 0xFFFF5555;
                    R.text(c, pct + "%", x + 24, ry + 4, col);
                }
            }
        }

        public static int pct(ItemStack st) {
            int max = st.getMaxDamage();
            return max <= 0 ? 100 : Math.max(0, Math.round(100f * (max - st.getDamage()) / max));
        }

        public static int totalPct(MinecraftClient mc) {
            int cur = 0, max = 0;
            for (EquipmentSlot s : SLOTS) {
                ItemStack st = mc.player.getEquippedStack(s);
                if (st.isEmpty() || !st.isDamageable()) continue;
                max += st.getMaxDamage();
                cur += st.getMaxDamage() - st.getDamage();
            }
            return max == 0 ? 100 : Math.round(100f * cur / max);
        }
    }

    // ---------------------------------------------------------------- Keystrokes
    public static final class Keystrokes extends SteezModule {
        public Keystrokes() {
            super("Keystrokes", "WASD, space and mouse buttons with CPS.", Category.HUD);
            draggable = true;
        }

        private void key(DrawContext c, int kx, int ky, int kw, int kh, String label, boolean down) {
            c.fill(kx, ky, kx + kw, ky + kh, down ? R.alpha(R.accent(), 0xDD) : 0x99101018);
            R.outline(c, kx, ky, kw, kh, down ? 0xFFFFFFFF : 0x55FFFFFF);
            R.text(c, label, kx + (kw - R.w(label)) / 2, ky + (kh - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            R.box(this, c, 62, 72);
            // a háttérdoboz nélkül is szép: a sima doboz csak halvány alap
            var o = mc.options;
            key(c, x + 22, y + 2, 18, 18, "W", o.forwardKey.isPressed());
            key(c, x + 2, y + 22, 18, 18, "A", o.leftKey.isPressed());
            key(c, x + 22, y + 22, 18, 18, "S", o.backKey.isPressed());
            key(c, x + 42, y + 22, 18, 18, "D", o.rightKey.isPressed());
            key(c, x + 2, y + 42, 28, 16, "L " + Stats.cpsL(), Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_LEFT));
            key(c, x + 32, y + 42, 28, 16, "R " + Stats.cpsR(), Input.mouse(mc, GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            key(c, x + 2, y + 60, 58, 10, "---", o.jumpKey.isPressed());
        }
    }

    // ---------------------------------------------------------------- Graph
    public static final class Graph extends SteezModule {
        private final Supplier<int[]> data;
        private final String unit;

        public Graph(String name, String desc, String unit, Supplier<int[]> data) {
            super(name, desc, Category.HUD);
            this.data = data; this.unit = unit;
            draggable = true;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            int[] d = data.get();
            R.box(this, c, 128, 42);
            int max = 1;
            for (int v : d) max = Math.max(max, v);
            int last = d[d.length - 1];
            R.text(c, unit + ": " + last, x + 5, y + 3, 0xFFFFFFFF);
            R.text(c, "max " + max, x + 128 - 6 - R.w("max " + max), y + 3, 0xFFB4B4C8);
            int baseY = y + 40, maxH = 24;
            for (int i = 0; i < d.length; i++) {
                int bh = Math.max(1, d[i] * maxH / max);
                c.fill(x + 4 + i * 2, baseY - bh, x + 6 + i * 2, baseY, R.alpha(R.accent(), 0xCC));
            }
        }
    }

    // ---------------------------------------------------------------- Compass
    public static final class Compass extends SteezModule {
        private static final String[] DIRS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

        public Compass() {
            super("Compass", "Compass bar based on your view direction.", Category.HUD);
            draggable = true; x = -1;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            int w = 180;
            if (x < 0) { x = Math.max(0, c.getScaledWindowWidth() / 2 - w / 2); y = 4; }
            R.box(this, c, w, 16);
            float yaw = mc.player.getYaw();
            int cxm = x + w / 2;
            for (int i = 0; i < 8; i++) {
                double diff = ((i * 45.0 - yaw) % 360 + 540) % 360 - 180;
                if (Math.abs(diff) > 85) continue;
                int px = cxm + (int) (diff * (w / 2.0) / 90.0);
                String d = DIRS[i];
                boolean cardinal = d.length() == 1;
                R.text(c, d, px - R.w(d) / 2, y + 4, cardinal ? 0xFFFFFFFF : 0xFFB4B4C8);
            }
            c.fill(cxm, y, cxm + 1, y + 3, R.accent());
            c.fill(cxm, y + 13, cxm + 1, y + 16, R.accent());
        }
    }

    // ---------------------------------------------------------------- Figyelmeztetések
    public static final class Warn extends SteezModule {
        public interface Pred { boolean test(MinecraftClient mc, SteezModule self); }
        private final Pred pred;
        private final String msg;
        private final int row;

        public Warn(String name, String desc, String msg, int row, Pred pred) {
            super(name, desc, Category.UTILITY);
            this.pred = pred; this.msg = msg; this.row = row;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!pred.test(mc, this)) return;
            int a = 130 + (int) (125 * Math.abs(Math.sin(System.currentTimeMillis() / 260.0)));
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            String t = "! " + msg + " !";
            R.text(c, t, (sw - R.w(t)) / 2, sh / 2 + 26 + row * 12, R.alpha(0xFF5555, a));
        }
    }

    // ---------------------------------------------------------------- Toggle sprint
    public static final class AutoSprint extends SteezModule {
        public AutoSprint() { super("Toggle Sprint", "Sprints automatically while moving forward.", Category.UTILITY); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.currentScreen != null) return;
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && mc.player.getHungerManager().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    }

    // ---------------------------------------------------------------- Zoom
    public static final class Zoom extends SteezModule {
        private boolean zooming;
        private int orig = 70;

        public Zoom() {
            super("Zoom", "Hold C to zoom in.", Category.UTILITY);
            num("Zoom FOV", 30, 30, 60, 5);
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null) return;
            boolean want = mc.currentScreen == null && Input.key(mc, GLFW.GLFW_KEY_C);
            if (want) {
                if (!zooming) { orig = mc.options.getFov().getValue(); zooming = true; }
                mc.options.getFov().setValue((int) getNum("Zoom FOV"));
            } else if (zooming) {
                restore();
            }
        }

        @Override public void onDisable() { restore(); }

        public void restore() {
            if (!zooming) return;
            zooming = false;
            try { R.mc().options.getFov().setValue(orig); } catch (Exception ignored) {}
        }
    }

    // ---------------------------------------------------------------- Spotify HUD
    public static final class SpotifyHud extends SteezModule {
        public SpotifyHud() {
            super("Spotify", "Shows the song playing in the Spotify desktop app.", Category.HUD);
            draggable = true;
            num("Width", 170, 120, 260, 10);
            bool("Equalizer", true);
            bool("Hide when closed", false);
            bool("Lyrics", true);
        }

        @Override public void onEnable() { Spotify.acquire(); }
        @Override public void onDisable() { Spotify.release(); }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!Spotify.available && getBool("Hide when closed")) return;
            int w = (int) getNum("Width"), h = 36;
            boolean lyr = getBool("Lyrics") && Spotify.available && !Lyrics.lines.isEmpty();
            if (lyr) h += 24;
            R.box(this, c, w, h);
            int green = 0xFF1DB954;
            R.text(c, "SPOTIFY", x + 8, y + 4, green);
            if (getBool("Equalizer") && Spotify.playing) {
                long t = System.currentTimeMillis();
                for (int i = 0; i < 4; i++) {
                    int bh = 3 + (int) (7 * Math.abs(Math.sin(t / 180.0 + i * 1.3)));
                    c.fill(x + w - 8 - (4 - i) * 4, y + 13 - bh, x + w - 6 - (4 - i) * 4, y + 13, green);
                }
            }
            if (!Spotify.available) {
                R.text(c, "Spotify is not running", x + 8, y + 18, 0xFF8A8AA0);
                return;
            }
            String t1 = Spotify.title.isEmpty() ? "Nothing playing" : Spotify.title;
            String t2 = Spotify.playing ? Spotify.artist : "Paused";
            int inner = w - 16;
            marquee(c, t1, x + 8, y + 15, inner, 0xFFFFFFFF);
            R.text(c, R.fit(t2, inner), x + 8, y + 25, 0xFF9A9AB0);
            if (lyr) {
                List<Lyrics.Line> ls = Lyrics.lines;
                int ix = Lyrics.indexAt(Spotify.positionMs());
                c.fill(x + 8, y + 36, x + w - 8, y + 37, R.alpha(0xFFFFFF, 40));
                if (ix >= 0 && ix < ls.size()) R.text(c, R.fit(ls.get(ix).text, inner), x + 8, y + 40, green);
                if (ix + 1 < ls.size()) R.text(c, R.fit(ls.get(ix + 1).text, inner), x + 8, y + 51, 0xFFFFFFFF);
            }
        }

        private void marquee(DrawContext c, String s, int tx, int ty, int maxW, int col) {
            int tw = R.w(s);
            if (tw <= maxW) { R.text(c, s, tx, ty, col); return; }
            int span = tw + 24;
            int off = (int) ((System.currentTimeMillis() / 35) % span);
            c.enableScissor(tx, ty - 1, tx + maxW, ty + 10);
            R.text(c, s, tx - off, ty, col);
            R.text(c, s, tx - off + span, ty, col);
            c.disableScissor();
        }
    }

    // ---------------------------------------------------------------- Saját nametag
    public static final class MyNametag extends SteezModule {
        public MyNametag() {
            super("My Nametag", "Your own nametag with the Steez logo: floating over your head in 3rd person + a HUD card.", Category.VISUAL);
            draggable = true;
            bool("HUD card", true);
            bool("Floating label (3rd person)", true);
            num("Label height", 0.8, 0.4, 1.4, 0.1);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (getBool("Floating label (3rd person)")) floating(c, mc);
            if (!getBool("HUD card")) return;
            String name = mc.player.getName().getString();
            int w = 12 + R.LOGO_W + 6 + Math.max(R.w(name), R.w("STEEZ CLIENT")) + 10;
            if (x < 0) { x = Math.max(0, c.getScaledWindowWidth() / 2 - w / 2); y = 24; }
            R.box(this, c, w, 24);
            R.logo(c, x + 8, y + 6);
            R.text(c, name, x + 8 + R.LOGO_W + 6, y + 3, 0xFFFFFFFF);
            R.text(c, "STEEZ CLIENT", x + 8 + R.LOGO_W + 6, y + 13, R.accent());
        }

        /** A kamera harmadik személyű nézetben mindig a játékos szemére néz, ezért a fej fölötti pont a képernyő közepe fölött van. */
        private void floating(DrawContext c, MinecraftClient mc) {
            var persp = mc.options.getPerspective();
            if (persp.isFirstPerson()) return;
            double pitch = Math.toRadians(mc.player.getPitch());
            double cp = persp.isFrontView() ? -pitch : pitch;
            double up = getNum("Label height");
            double yc = up * Math.cos(cp);
            double zc = 4.0 - up * Math.sin(cp);
            if (zc < 0.5) return;
            double fov = Math.toRadians(Math.max(30, mc.options.getFov().getValue()));
            double ndc = (yc / zc) / Math.tan(fov / 2.0);
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int sy = (int) (sh / 2.0 * (1.0 - ndc));
            String name = mc.player.getName().getString();
            int w = R.LOGO_W + 6 + R.w(name) + 14, h = 18;
            int lx = sw / 2 - w / 2, ly = sy - h - 4;
            R.round(c, lx, ly, w, h, 0xCC0C0C14);
            R.roundOutline(c, lx, ly, w, h, R.alpha(R.accent(), 0xBB));
            R.logo(c, lx + 6, ly + 3);
            R.text(c, name, lx + 6 + R.LOGO_W + 4, ly + 5, 0xFFFFFFFF);
            c.fill(sw / 2 - 1, ly + h, sw / 2 + 1, ly + h + 3, R.alpha(R.accent(), 0xCC));
        }
    }

    // ---------------------------------------------------------------- Auto respawn
    public static final class AutoRespawn extends SteezModule {
        public AutoRespawn() { super("Auto Respawn", "Respawns you automatically after you die.", Category.UTILITY); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player != null && mc.player.isDead()) mc.player.requestRespawn();
        }
    }

    // ---------------------------------------------------------------- Sky lyrics
    public static final class SpotifyLyrics extends SteezModule {
        private int lastIdx = -2;
        private long changedAt = 0;
        private String prevText = "";
        private boolean prevBracket, prevBracket2;

        public SpotifyLyrics() {
            super("Sky Lyrics", "Synced Spotify lyrics floating up into the sky at the top of your screen.", Category.VISUAL);
            num("Mode", 0, 0, 1, 1); // 0 = folyamatos ív-szalag, 1 = klasszikus felfelé lebegő sorok
            num("Arc", 26, 0, 80, 2);
            num("Wave", 2, 0, 8, 1);
            num("Sky height", 26, 6, 140, 2);
            num("Lines ahead", 1, 0, 2, 1);
            num("Offset (s)", 0, -6, 6, 0.5);
            bool("Show status", true);
        }

        @Override public void onEnable() { Spotify.acquire(); }
        @Override public void onDisable() { Spotify.release(); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.currentScreen != null) return;
            // [ és ] gombokkal finomhangolható a szinkron (fél másodpercenként)
            boolean b1 = hu.steez.util.Input.key(mc, 91), b2 = hu.steez.util.Input.key(mc, 93);
            Setting off = null;
            for (Setting st : settings) if (st.name.equals("Offset (s)")) off = st;
            if (off != null) {
                if (b1 && !prevBracket) off.v = Math.max(off.min, off.v - 0.5);
                if (b2 && !prevBracket2) off.v = Math.min(off.max, off.v + 0.5);
            }
            prevBracket = b1; prevBracket2 = b2;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!Spotify.available) return;
            int sw = c.getScaledWindowWidth();
            int baseY = (int) getNum("Sky height");
            long pos = Spotify.positionMs() + (long) (getNum("Offset (s)") * 1000);
            List<Lyrics.Line> lines = Lyrics.lines;
            if (lines.isEmpty()) {
                if (getBool("Show status") && !Lyrics.status.isEmpty()) {
                    String t = "~ " + Lyrics.status + " ~";
                    R.text(c, t, (sw - R.w(t)) / 2, baseY, R.alpha(0xFFFFFF, 0x99));
                }
                return;
            }
            int idx = Lyrics.indexAt(pos);
            if ((int) getNum("Mode") == 0) { ribbon(c, lines, idx, pos, sw, baseY); return; }
            long now = System.currentTimeMillis();
            if (idx != lastIdx) {
                prevText = lastIdx >= 0 && lastIdx < lines.size() ? lines.get(lastIdx).text : "";
                lastIdx = idx;
                changedAt = now;
            }
            float t = Math.min(1f, (now - changedAt) / 650f);
            float ease = 1f - (1f - t) * (1f - t);
            int acc = R.accent();

            // előző sor: felfelé lebeg és elhalványul ("az égbe megy")
            if (!prevText.isEmpty() && t < 1f) {
                int a = (int) (200 * (1f - ease));
                if (a > 8) R.text(c, prevText, (sw - R.w(prevText)) / 2, baseY - (int) (ease * 26), R.alpha(0xFFFFFF, a));
            }
            // aktuális sor: alulról emelkedik be
            String cur = idx >= 0 && idx < lines.size() ? lines.get(idx).text : "";
            if (!cur.isEmpty()) {
                int a = (int) (80 + 175 * ease);
                int y = baseY + (int) ((1f - ease) * 12);
                int x = (sw - R.w(cur)) / 2;
                R.text(c, cur, x - 1, y, R.alpha(acc, a / 3));
                R.text(c, cur, x + 1, y, R.alpha(acc, a / 3));
                R.text(c, cur, x, y, R.alpha(0xFFFFFF, a));
            }
            // következő sor(ok): halványan alul
            int ahead = (int) getNum("Lines ahead");
            for (int k = 1; k <= ahead; k++) {
                int i2 = idx + k;
                if (i2 < 0 || i2 >= lines.size()) break;
                String nx = lines.get(i2).text;
                if (nx.isEmpty()) continue;
                R.text(c, nx, (sw - R.w(nx)) / 2, baseY + 13 * k + 4, R.alpha(0xFFFFFF, k == 1 ? 0x77 : 0x44));
            }
        }

        /** Az egész dalszöveg egyetlen, folyamatosan csúszó szalag az ég íve mentén: a fókusz sorról sorra simán halad. */
        private void ribbon(DrawContext c, List<Lyrics.Line> lines, int idx, long pos, int sw, int baseY) {
            if (idx < 0) idx = 0;
            int lo = Math.max(0, idx - 2), hi = Math.min(lines.size() - 1, idx + 4), gap = 40;
            int n = hi - lo + 1;
            int[] start = new int[n], wid = new int[n];
            int cum = 0;
            for (int i = 0; i < n; i++) {
                String tx = lines.get(lo + i).text;
                wid[i] = R.w(tx); start[i] = cum; cum += wid[i] + gap;
            }
            int ci = idx - lo;
            double cur = start[ci] + wid[ci] / 2.0;
            double nxt = ci + 1 < n ? start[ci + 1] + wid[ci + 1] / 2.0 : cur;
            long t0 = lines.get(idx).ms;
            long t1 = idx + 1 < lines.size() ? lines.get(idx + 1).ms : t0 + 4000;
            double prog = Math.max(0, Math.min(1, (pos - t0) / (double) Math.max(1, t1 - t0)));
            double ease = prog * prog * (3 - 2 * prog);
            double focus = cur + (nxt - cur) * ease;
            double arc = getNum("Arc"), wave = getNum("Wave");
            long ms = System.currentTimeMillis();
            int acc = R.accent();
            for (int i = 0; i < n; i++) {
                String tx = lines.get(lo + i).text;
                boolean isCur = (lo + i) == idx;
                int px = 0;
                for (int k = 0; k < tx.length(); k++) {
                    String ch = String.valueOf(tx.charAt(k));
                    int cw = R.w(ch);
                    double sx = sw / 2.0 + (start[i] + px - focus);
                    px += cw;
                    if (sx < -12 || sx > sw + 12 || ch.isBlank()) continue;
                    double nd = (sx - sw / 2.0) / (sw / 2.0);
                    double fade = Math.max(0, 1 - Math.pow(Math.abs(nd), 1.6));
                    int y = (int) (baseY + nd * nd * arc + Math.sin(ms / 420.0 + k * 0.5 + i) * wave);
                    int al = (int) (255 * fade * (isCur ? 1.0 : 0.55));
                    if (al < 6) continue;
                    if (isCur) R.text(c, ch, (int) sx, y - 1, R.alpha(acc, al / 3));
                    R.text(c, ch, (int) sx, y, R.alpha(0xFFFFFF, al));
                }
            }
        }
    }

    // ---------------------------------------------------------------- (Sky Lyrics szalag)
    // ---------------------------------------------------------------- Donut Room HUD
    public static final class DonutHud extends SteezModule {
        public DonutHud() {
            super("Donut Room", "Bid room: item, leader, bid progress vs worth, timer bar and bid history. Item position: 0 left, 1 right, 2 top.", Category.HUD);
            draggable = true;
            bool("Show timer", true);
            bool("Show history", true);
            num("Item position", 0, 0, 2, 1);
            num("History rows", 4, 1, 8, 1);
            num("Width", 190, 150, 300, 10);
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            if (!DonutRoom.open) return;
            ItemStack st = DonutRoom.stack();
            String leader = DonutRoom.leaderName();
            long top = DonutRoom.highest();
            boolean ended = DonutRoom.ended();
            int pos = (int) getNum("Item position"), w = (int) getNum("Width");
            int slot = 28, pad = 6;
            int rows = getBool("Show history") ? Math.min((int) getNum("History rows"), DonutRoom.BIDS.size()) : 0;
            boolean timer = getBool("Show timer") && DonutRoom.minutes > 0;
            int textH = 11 * 3 + 12 + (timer ? 12 : 0);
            int head = pos == 2 ? slot + 4 : 0;
            int h = pad * 2 + head + (pos == 2 ? textH : Math.max(slot, textH)) + (rows > 0 ? 6 + rows * 10 : 0);
            R.box(this, c, w, h);
            int ix, iy = y + pad;
            int tx = x + pad + 2, tw = w - pad * 2 - 4;
            if (pos == 0) { ix = x + pad; tx = ix + slot + 6; tw = w - pad * 2 - slot - 6; }
            else if (pos == 1) { ix = x + w - pad - slot; tw = w - pad * 2 - slot - 6; }
            else { ix = x + (w - slot) / 2; }
            // item foglalat
            R.round(c, ix, iy, slot, slot, 0xAA05050C);
            R.roundOutline(c, ix, iy, slot, slot, R.alpha(R.accent(), 0xCC));
            c.fillGradient(ix + 1, iy + 1, ix + slot - 1, iy + slot / 2, R.alpha(0xFFFFFF, 40), R.alpha(0xFFFFFF, 0));
            c.drawItem(st, ix + (slot - 16) / 2, iy + (slot - 16) / 2);
            int ty = pos == 2 ? iy + slot + 4 : iy;
            R.text(c, R.fit(st.getName().getString(), tw), tx, ty, R.accent()); ty += 11;
            String l2 = ended ? "WINNER: " + (leader.isEmpty() ? "-" : leader) : "Leader: " + (leader.isEmpty() ? "no bids" : leader);
            R.text(c, R.fit(l2, tw), tx, ty, ended ? 0xFF22C55E : (leader.isEmpty() ? 0xFFB4B4C8 : 0xFFFFD34D)); ty += 11;
            R.text(c, R.fit("Bid: " + (top <= 0 ? "-" : DonutRoom.money(top)) + "  Min: " + DonutRoom.money(DonutRoom.nextMin()), tw), tx, ty, 0xFFFFFFFF); ty += 12;
            if (DonutRoom.worth > 0) {
                double f = top <= 0 ? 0 : Math.min(1.0, top / (double) DonutRoom.worth);
                int col = f < 0.6 ? 0xFFEF4444 : f < 1.0 ? 0xFFFACC15 : 0xFF22C55E;
                R.round(c, tx, ty - 1, tw, 7, 0xFF16161F);
                if (f > 0) R.round(c, tx, ty - 1, Math.max(3, (int) (tw * f)), 7, col);
                String pct = top <= 0 ? "0%" : (100 * top / DonutRoom.worth) + "%";
                R.text(c, pct, tx + tw - R.w(pct) - 2, ty - 2, 0xFFFFFFFF);
            }
            ty += 11;
            if (timer) {
                double left = Math.max(0, DonutRoom.endAt - System.currentTimeMillis()) / (DonutRoom.minutes * 60000.0);
                R.round(c, tx, ty - 1, tw, 5, 0xFF16161F);
                if (left > 0) R.round(c, tx, ty - 1, Math.max(3, (int) (tw * Math.min(1, left))), 5, 0xFF38BDF8);
                R.text(c, DonutRoom.remaining(), tx + tw - R.w(DonutRoom.remaining()), ty - 1 + 6, 0xFFB4B4C8);
            }
            if (rows > 0) {
                int hy = y + h - pad - rows * 10;
                c.fill(x + pad, hy - 4, x + w - pad, hy - 3, R.alpha(0xFFFFFF, 40));
                int size = DonutRoom.BIDS.size();
                for (int i = 0; i < rows; i++) {
                    DonutRoom.Bid b = DonutRoom.BIDS.get(size - 1 - i);
                    String l = b.name + "  " + DonutRoom.money(b.amount);
                    R.text(c, R.fit(l, w - pad * 2), x + pad + 2, hy + i * 10, i == 0 ? 0xFFFFFFFF : 0xFF9A9AB0);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Általános festő-modul (overlay / sáv / jelzés)
    public interface Painter { void paint(DrawContext c, MinecraftClient mc, SteezModule self); }

    public static final class Fx extends SteezModule {
        private final Painter painter;
        public Fx(String name, String desc, Category cat, boolean draggable, Painter painter) {
            super(name, desc, cat);
            this.draggable = draggable;
            this.painter = painter;
        }
        @Override public void render(DrawContext c, MinecraftClient mc) { painter.paint(c, mc, this); }
    }

    // ---------------------------------------------------------------- Waypoint (B = lerak, N = töröl)
    public static final class Waypoint extends SteezModule {
        private boolean has, pb, pn;
        private double wx, wz;

        public Waypoint() {
            super("Waypoint", "Press B to set a waypoint, N to clear it. Shows distance and direction.", Category.UTILITY);
            draggable = true;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.currentScreen != null) return;
            boolean b = Input.key(mc, 66), n = Input.key(mc, 78);
            if (b && !pb) { wx = mc.player.getX(); wz = mc.player.getZ(); has = true; Notifier.pushText("Waypoint set", true); }
            if (n && !pn) { has = false; Notifier.pushText("Waypoint cleared", false); }
            pb = b; pn = n;
        }

        @Override
        public void render(DrawContext c, MinecraftClient mc) {
            String t;
            if (!has) t = "Waypoint: press B to set";
            else {
                double dx = wx - mc.player.getX(), dz = wz - mc.player.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                double target = Math.toDegrees(Math.atan2(-dx, dz));
                double rel = ((target - mc.player.getYaw()) % 360 + 540) % 360 - 180;
                String[] arrows = {"^", "^>", ">", "v>", "v", "<v", "<", "<^"};
                int idx = (int) Math.floor(((rel + 360 + 22.5) % 360) / 45.0) % 8;
                t = "Waypoint: " + (int) dist + " blocks  " + arrows[idx];
            }
            R.panel(this, c, List.of(t));
        }
    }

    // ---------------------------------------------------------------- Értesítők
    public static final class ComboAlert extends SteezModule {
        private int last = 0;
        public ComboAlert() {
            super("Combo Alert", "Pop-up when you reach a combo milestone.", Category.UTILITY);
            num("Every", 5, 3, 20, 1);
        }
        @Override
        public void onTick(MinecraftClient mc) {
            int step = (int) getNum("Every");
            if (Stats.combo < last) last = 0;
            if (Stats.combo >= last + step) { last = Stats.combo - (Stats.combo % step); Notifier.pushText("Combo x" + Stats.combo + "!", true); }
        }
    }

    public static final class ArmorBreakNotify extends SteezModule {
        private long cooldown = 0;
        public ArmorBreakNotify() {
            super("Armor Break Notify", "Pop-up when a piece of armor is about to break.", Category.UTILITY);
            num("Percent", 10, 5, 30, 5);
        }
        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || System.currentTimeMillis() < cooldown) return;
            for (EquipmentSlot sl : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack st = mc.player.getEquippedStack(sl);
                if (!st.isEmpty() && st.isDamageable() && Armor.pct(st) < getNum("Percent")) {
                    Notifier.pushText(st.getName().getString() + " is breaking!", false);
                    cooldown = System.currentTimeMillis() + 30_000;
                    return;
                }
            }
        }
    }
}
