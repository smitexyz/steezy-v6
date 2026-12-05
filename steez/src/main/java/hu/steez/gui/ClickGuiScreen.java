package hu.steez.gui;

import hu.steez.Config;
import hu.steez.module.Category;
import hu.steez.module.ModuleManager;
import hu.steez.module.Setting;
import hu.steez.module.SteezModule;
import hu.steez.util.DonutRoom;
import hu.steez.util.R;
import hu.steez.util.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Steez Hub - teljesen új típusú felület: lebegő felső sáv keresővel, chip-es kategóriák, csempe-rács,
 * alul kihúzható beállítás-panel, és egy "Characters" lobby 3D előnézettel.
 * A bemenetet (kattintás, jobb klikk, gépelés, görgetés) GLFW-ből pollozzuk a render-ben.
 */
public class ClickGuiScreen extends Screen {
    private static final int TILE_W = 118, TILE_H = 46, TGAP = 8;
    private static final int[] CAT_COLORS = {0xFF8B5CF6, 0xFFF59E0B, 0xFF06B6D4, 0xFF10B981, 0xFF3B82F6, 0xFFEC4899};

    private final long openAt = System.currentTimeMillis();
    private int chip = 0;                      // 0 = All, 1..n = kategóriák, n+1 = Characters, n+2 = Editor
    private SteezModule sel;
    private double scroll = 0;
    private String query = "";
    private boolean editor = false;
    private boolean first = true, prevDown, prevRight, prevRs;
    private final boolean[] keyPrev = new boolean[350];
    private long bsHeld = 0;
    private Setting slider;
    private SteezModule drag;
    private int dox, doy;
    private List<String> customFiles = Skins.customFiles();
    private String status = "";
    private int charContentH = 0, donutContentH = 0;
    private int focus = -1;                          // Donut Room mező fókusz: 0 min, 1 worth, 2 inc, 3 név, 4 összeg
    private final String[] buf = {"", "", "", "", ""};
    private boolean donutView = false, bufInit = false;
    private static final int[] TIMER_OPTS = {0, 1, 2, 5, 10, 15, 30, 60};

    public ClickGuiScreen() {
        super(Text.literal("Steez Hub"));
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void toggleSwitch(DrawContext c, int x, int y, float anim) {
        R.round(c, x, y, 24, 12, R.mix(0xFF2B2B3A, R.accent(), anim));
        R.round(c, x + 2 + (int) (12 * anim), y + 2, 8, 8, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ gépelés (keresőmező / Donut Room mezők)
    private void typed(char ch) {
        if (donutView) {
            if (focus < 0) return;
            boolean numeric = focus != 3;
            if (numeric) { if ("0123456789.kmb".indexOf(ch) < 0) return; }
            else { if (ch == '-') ch = '_'; if (!(Character.isLetterOrDigit(ch) || ch == '_')) return; }
            if (buf[focus].length() < (numeric ? 12 : 16)) buf[focus] += ch;
        } else if (query.length() < 28) {
            query += ch; scroll = 0;
        }
    }

    private void backspace() {
        if (donutView) {
            if (focus >= 0 && !buf[focus].isEmpty()) buf[focus] = buf[focus].substring(0, buf[focus].length() - 1);
        } else if (!query.isEmpty()) {
            query = query.substring(0, query.length() - 1); scroll = 0;
        }
    }

    private void edge(long h, int key, char ch) {
        boolean now = GLFW.glfwGetKey(h, key) == GLFW.GLFW_PRESS;
        if (now && !keyPrev[key]) typed(ch);
        keyPrev[key] = now;
    }

    private void commitField() {
        if (focus < 0 || focus > 2) { focus = -1; return; }
        long v = DonutRoom.parseMoney(buf[focus]);
        if (v > 0) {
            if (focus == 0) DonutRoom.minBid = v;
            else if (focus == 1) DonutRoom.worth = v;
            else DonutRoom.increment = v;
        }
        syncBuffers();
        Config.save();
        focus = -1;
    }

    private void syncBuffers() {
        buf[0] = DonutRoom.money(DonutRoom.minBid);
        buf[1] = DonutRoom.worth > 0 ? DonutRoom.money(DonutRoom.worth) : "";
        buf[2] = DonutRoom.money(DonutRoom.increment);
    }

    private void pollTyping(long h, boolean init) {
        if (init) {
            for (int k = 32; k < 350; k++) keyPrev[k] = GLFW.glfwGetKey(h, k) == GLFW.GLFW_PRESS;
            return;
        }
        for (int k = 65; k <= 90; k++) edge(h, k, (char) ('a' + (k - 65)));
        for (int k = 48; k <= 57; k++) edge(h, k, (char) ('0' + (k - 48)));
        edge(h, 32, ' ');
        edge(h, 45, '-');
        edge(h, 46, '.');
        boolean enter = GLFW.glfwGetKey(h, 257) == GLFW.GLFW_PRESS;
        if (enter && !keyPrev[257] && donutView) commitField();
        keyPrev[257] = enter;
        boolean bs = GLFW.glfwGetKey(h, 259) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (bs && !keyPrev[259]) { backspace(); bsHeld = now + 380; }
        else if (bs && now > bsHeld) { backspace(); bsHeld = now + 40; }
        keyPrev[259] = bs;
    }

    private List<SteezModule> visible() {
        Category[] cats = Category.values();
        List<SteezModule> out = new ArrayList<>();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (SteezModule m : ModuleManager.ALL) {
            if (!q.isEmpty()) {
                if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
            } else if (chip == 0 || (chip - 1 < cats.length && m.cat == cats[chip - 1])) {
                out.add(m);
            }
        }
        return out;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        long hnd = mc.getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(hnd, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(hnd, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean rs = GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (first) { prevDown = down; prevRight = right; prevRs = rs; pollTyping(hnd, true); first = false; }
        boolean click = down && !prevDown, release = !down && prevDown, rclick = right && !prevRight;
        if (rs && !prevRs) { Config.save(); mc.setScreen(null); return; }
        prevDown = down; prevRight = right; prevRs = rs;
        if (!editor) pollTyping(hnd, false);

        if (GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS) scroll -= 5;
        if (GLFW.glfwGetKey(hnd, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS) scroll += 5;

        if (editor) { renderEditor(c, mx, my, sw, sh, down, click, release); return; }

        float t = Math.min(1f, (System.currentTimeMillis() - openAt) / 280f);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        int slide = (int) ((1f - ease) * 18);
        int acc = R.accent();

        // ---- háttér: sötét fátyol + színes ragyogás felül/alul
        c.fill(0, 0, sw, sh, R.alpha(0x05050A, (int) (0xB8 * ease)));
        c.fillGradient(0, 0, sw, sh / 3, R.alpha(acc, (int) (0x38 * ease)), 0x00000000);
        c.fillGradient(0, sh * 2 / 3, sw, sh, 0x00000000, R.alpha(acc, (int) (0x22 * ease)));

        int TW = Math.min(660, sw - 20), TX = (sw - TW) / 2;
        int top = 10 - 18 + (int) (18 * ease) + slide - slide; // finom becsúszás felülről
        top = 10 - (int) ((1f - ease) * 14);

        // ---- felső sáv
        R.round(c, TX, top, TW, 30, R.alpha(0x14141F, 0xEE));
        R.roundOutline(c, TX, top, TW, 30, R.alpha(acc, 0x66));
        R.logo(c, TX + 10, top + 9);
        R.text(c, "STEEZ", TX + 10 + R.LOGO_W + 5, top + 11, acc);
        R.text(c, "HUB", TX + 10 + R.LOGO_W + 5 + R.w("STEEZ "), top + 11, 0xFFFFFFFF);

        String pname = mc.player == null ? "" : mc.player.getName().getString();
        int pw = mc.player == null ? 0 : R.LOGO_W + 6 + R.w(pname) + 14;
        int sx0 = TX + 10 + R.LOGO_W + 5 + R.w("STEEZ HUB") + 14;
        int sx1 = TX + TW - pw - 14;
        int sbw = Math.max(60, sx1 - sx0);
        R.round(c, sx0, top + 6, sbw, 18, 0xFF0B0B12);
        boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        if (query.isEmpty()) R.text(c, R.fit("Type to search " + ModuleManager.ALL.size() + " modules...", sbw - 14), sx0 + 8, top + 11, 0xFF5E5E75);
        else R.text(c, R.fit(query, sbw - 20) + (caret ? "_" : ""), sx0 + 8, top + 11, 0xFFFFFFFF);
        if (mc.player != null) {
            int px = TX + TW - pw - 6;
            R.round(c, px, top + 5, pw, 20, R.alpha(acc, 0x30));
            R.logo(c, px + 6, top + 8);
            R.text(c, pname, px + 6 + R.LOGO_W + 4, top + 11, 0xFFFFFFFF);
        }

        // ---- chipek
        Category[] cats = Category.values();
        int chipCount = cats.length + 4;
        String[] labels = new String[chipCount];
        labels[0] = "All";
        for (int i = 0; i < cats.length; i++) labels[i + 1] = cats[i].label;
        labels[cats.length + 1] = "Characters";
        labels[cats.length + 2] = "Donut Room";
        labels[cats.length + 3] = "HUD Editor";
        int pad = 10, total = 0;
        for (String l : labels) total += R.w(l) + pad * 2 + 6;
        if (total > TW) { pad = 6; }
        int cx = TX, cy = top + 38;
        for (int i = 0; i < chipCount; i++) {
            int w = R.w(labels[i]) + pad * 2;
            boolean act = i == chip && query.isEmpty();
            boolean hov = in(mx, my, cx, cy, w, 20);
            int col = (i >= 1 && i <= cats.length) ? CAT_COLORS[(i - 1) % CAT_COLORS.length] : acc;
            R.round(c, cx, cy, w, 20, act ? R.alpha(col, 0x55) : (hov ? 0xFF1F1F2E : R.alpha(0x14141F, 0xDD)));
            if (act) R.roundOutline(c, cx, cy, w, 20, col);
            R.text(c, labels[i], cx + pad, cy + 6, act ? 0xFFFFFFFF : 0xFFA0A0B8);
            if (click && hov) {
                if (i == cats.length + 3) { editor = true; return; }
                if (focus >= 0) commitField();
                chip = i; scroll = 0; query = ""; sel = null; status = ""; focus = -1;
                if (i == cats.length + 1) customFiles = Skins.customFiles();
                if (i == cats.length + 2) { syncBuffers(); bufInit = true; }
            }
            cx += w + 6;
        }

        int contentTop = cy + 30;
        int barY = sh - 28;
        boolean charsView = chip == cats.length + 1 && query.isEmpty();
        donutView = chip == cats.length + 2 && query.isEmpty();
        if (donutView && !bufInit) { syncBuffers(); bufInit = true; }
        int sheetH = (sel != null && !charsView && !donutView) ? 72 : 0;
        int contentBottom = barY - 8 - (sheetH > 0 ? sheetH + 8 : 0);
        int gh = contentBottom - contentTop;

        String hint = "Click a tile to toggle  -  right-click for settings  -  type to search  -  Right Shift closes";
        if (donutView) hint = "Click a field, type a value (10k, 2.5m, 1b) and press Enter";

        if (charsView) {
            renderCharacters(c, mc, mx, my, TX, contentTop, TW, Math.max(80, contentBottom - contentTop), click);
        } else if (donutView) {
            renderDonut(c, mc, mx, my, TX, contentTop, TW, Math.max(80, contentBottom - contentTop), click);
        } else {
            List<SteezModule> mods = visible();
            int cols = Math.max(1, (TW + TGAP) / (TILE_W + TGAP));
            int tw = (TW - (cols - 1) * TGAP) / cols;
            int rows = (mods.size() + cols - 1) / cols;
            int contentH = rows * (TILE_H + TGAP);
            double maxScroll = Math.max(0, contentH - gh);
            scroll = Math.max(0, Math.min(maxScroll, scroll));

            c.enableScissor(TX - 4, contentTop, TX + TW + 4, contentTop + gh);
            for (int i = 0; i < mods.size(); i++) {
                SteezModule m = mods.get(i);
                int col = i % cols, row = i / cols;
                int x = TX + col * (tw + TGAP);
                int y = contentTop + row * (TILE_H + TGAP) - (int) scroll;
                m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.3f;
                if (y + TILE_H < contentTop || y > contentTop + gh) continue;
                boolean vis = my >= contentTop && my < contentTop + gh;
                boolean hov = vis && in(mx, my, x, y, tw, TILE_H);
                int catCol = CAT_COLORS[m.cat.ordinal() % CAT_COLORS.length];
                R.round(c, x, hov ? y - 1 : y, tw, TILE_H, hov ? 0xFF222234 : R.alpha(0x14141F, 0xEE));
                if (m.anim > 0.02f) R.round(c, x, hov ? y - 1 : y, tw, TILE_H, R.alpha(acc, (int) (0x2A * m.anim)));
                if (m == sel) R.roundOutline(c, x, y, tw, TILE_H, acc);
                R.round(c, x + 8, y + 9, 6, 6, catCol);
                R.text(c, R.fit(m.name, tw - 46), x + 19, y + 7, m.enabled ? 0xFFFFFFFF : 0xFFB4B4C8);
                String st = m.enabled ? "ON" : "OFF";
                R.text(c, st, x + 8, y + 25, m.enabled ? acc : 0xFF5E5E75);
                // beállítás gomb (három pont)
                boolean gearHov = vis && in(mx, my, x + tw - 20, y + 3, 17, 14);
                for (int d = 0; d < 3; d++) R.rect(c, x + tw - 17 + d * 4, y + 9, 2, 2, gearHov ? 0xFFFFFFFF : 0xFF7C7C94);
                // alsó állapotcsík
                R.round(c, x + 8, y + TILE_H - 8, tw - 16, 3, 0xFF2B2B3A);
                R.round(c, x + 8, y + TILE_H - 8, Math.max(3, (int) ((tw - 16) * m.anim)), 3, acc);
                if (hov) hint = m.name + ": " + m.desc;
                if (vis && hov) {
                    if (click) {
                        if (gearHov) sel = m;
                        else { m.toggle(); Config.save(); }
                    } else if (rclick) {
                        sel = m;
                    }
                }
            }
            c.disableScissor();
            if (mods.isEmpty()) R.text(c, "No module found.", TX + 8, contentTop + 6, 0xFF7C7C94);
            if (maxScroll > 0) {
                int bh = Math.max(16, (int) (gh * (gh / (double) contentH)));
                int by = contentTop + (int) ((gh - bh) * (scroll / maxScroll));
                R.round(c, TX + TW + 2, by, 3, bh, R.alpha(acc, 0xAA));
            }

            if (sheetH > 0) renderSheet(c, mx, my, TX, contentBottom + 8, TW, sheetH, click, down);
        }
        if (release) { if (slider != null) Config.save(); slider = null; }

        // ---- alsó sáv
        R.round(c, TX, barY, TW, 18, R.alpha(0x14141F, 0xEE));
        R.text(c, R.fit(hint, TW - 190), TX + 8, barY + 5, 0xFF8A8AA0);
        int enabled = 0;
        for (SteezModule m : ModuleManager.ALL) if (m.enabled) enabled++;
        String cnt = enabled + "/" + ModuleManager.ALL.size();
        int dx = TX + TW - 8 - R.w(cnt) - 8 - R.ACCENTS.length * 13;
        for (int i = 0; i < R.ACCENTS.length; i++) {
            int bx = dx + i * 13, by = barY + 4;
            R.round(c, bx, by, 9, 9, R.ACCENTS[i]);
            if (i == Math.floorMod(Config.accent, R.ACCENTS.length)) R.roundOutline(c, bx - 2, by - 2, 13, 13, 0xFFFFFFFF);
            if (click && in(mx, my, bx, by, 9, 9)) { Config.accent = i; Config.save(); }
        }
        R.text(c, cnt, TX + TW - 8 - R.w(cnt), barY + 5, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ alsó beállítás-panel
    private void renderSheet(DrawContext c, int mx, int my, int x, int y, int w, int h, boolean click, boolean down) {
        int acc = R.accent();
        R.round(c, x, y, w, h, R.alpha(0x10101A, 0xF4));
        R.roundOutline(c, x, y, w, h, R.alpha(acc, 0x99));
        R.text(c, R.fit(sel.name, 170), x + 12, y + 9, acc);
        R.text(c, R.fit(sel.desc, 176), x + 12, y + 22, 0xFF8A8AA0);
        R.text(c, "Enabled", x + 12, y + 46, 0xFFE0E0F0);
        toggleSwitch(c, x + 12 + R.w("Enabled") + 8, y + 44, sel.anim);
        if (click && in(mx, my, x + 8, y + 40, 110, 22)) { sel.toggle(); Config.save(); }
        if (sel.draggable) R.text(c, "Move it in the HUD Editor", x + 12, y + h - 12, 0xFF5E5E75);
        // bezáró X
        boolean xh = in(mx, my, x + w - 20, y + 4, 16, 14);
        R.text(c, "x", x + w - 15, y + 7, xh ? 0xFFFFFFFF : 0xFF7C7C94);
        if (click && xh) { sel = null; return; }

        int n = Math.max(1, sel.settings.size());
        int bx0 = x + 200, avail = w - 200 - 24;
        int bw = Math.min(170, avail / n);
        if (sel.settings.isEmpty()) R.text(c, "No extra settings.", bx0, y + 30, 0xFF5E5E75);
        int bx = bx0;
        for (Setting s : sel.settings) {
            if (s.isBool) {
                R.text(c, R.fit(s.name, bw - 12), bx, y + 16, 0xFFE0E0F0);
                toggleSwitch(c, bx, y + 34, s.b ? 1f : 0f);
                if (click && in(mx, my, bx - 2, y + 12, bw - 8, 36)) { s.b = !s.b; Config.save(); }
            } else {
                R.text(c, R.fit(s.name, bw - 50), bx, y + 16, 0xFFE0E0F0);
                String val = s.display();
                int tw = bw - 16;
                R.text(c, val, bx + tw - R.w(val), y + 16, acc);
                int sy = y + 38;
                R.round(c, bx, sy, tw, 5, 0xFF2B2B3A);
                int fw = Math.max(4, (int) (tw * s.fraction()));
                R.round(c, bx, sy, fw, 5, acc);
                R.round(c, Math.min(bx + tw - 6, bx + fw - 3), sy - 2, 6, 9, 0xFFFFFFFF);
                if (click && in(mx, my, bx - 3, sy - 7, tw + 6, 18)) slider = s;
                if (down && slider == s) s.setFromFraction((mx - bx) / (double) tw);
            }
            bx += bw;
        }
    }

    // ------------------------------------------------------------------ Characters lobby
    private void cycle(int dir) {
        int n = Skins.NAMES.length;
        int cur = Skins.idx();
        int next = cur < 0 ? (dir > 0 ? 0 : n - 1) : Math.floorMod(cur + dir, n);
        Skins.selectPreset(next);
        if (ModuleManager.skinChanger != null && !ModuleManager.skinChanger.enabled) ModuleManager.skinChanger.setEnabled(true, false);
        Config.save();
    }

    private void renderCharacters(DrawContext c, MinecraftClient mc, int mx, int my, int gx, int gy, int gw, int gh, boolean click) {
        int acc = R.accent();
        int pw = Math.min(210, gw / 2 - 6);

        // --- 3D előnézet kártya
        R.round(c, gx, gy, pw, gh, R.alpha(0x10101A, 0xF0));
        R.roundOutline(c, gx, gy, pw, gh, R.alpha(acc, 0x88));
        c.fillGradient(gx + 3, gy + gh / 2, gx + pw - 3, gy + gh - 3, 0x00000000, R.alpha(acc, 0x2A));
        if (mc.player != null) {
            int size = Math.max(24, (int) ((gh - 76) * 0.42));
            InventoryScreen.drawEntity(c, gx + 8, gy + 8, gx + pw - 8, gy + gh - 64, size, 0.0625F, (float) mx, (float) my, mc.player);
        }
        int idx = Skins.idx();
        String nm = Skins.label();
        R.text(c, R.fit(nm, pw - 16), gx + (pw - Math.min(R.w(nm), pw - 16)) / 2, gy + gh - 56, 0xFFFFFFFF);
        String ds = idx >= 0 ? Skins.DESC[idx] : (Skins.active() ? "Your custom skin." : "Your own Minecraft skin.");
        R.text(c, R.fit(ds, pw - 14), gx + (pw - Math.min(R.w(ds), pw - 14)) / 2, gy + gh - 44, 0xFF8A8AA0);
        // nyilak
        boolean lh = in(mx, my, gx + 10, gy + gh - 28, 40, 18), rh = in(mx, my, gx + pw - 50, gy + gh - 28, 40, 18);
        R.round(c, gx + 10, gy + gh - 28, 40, 18, lh ? R.alpha(acc, 0x66) : R.alpha(acc, 0x30));
        R.round(c, gx + pw - 50, gy + gh - 28, 40, 18, rh ? R.alpha(acc, 0x66) : R.alpha(acc, 0x30));
        R.text(c, "<", gx + 10 + 17, gy + gh - 22, 0xFFFFFFFF);
        R.text(c, ">", gx + pw - 50 + 17, gy + gh - 22, 0xFFFFFFFF);
        boolean on = ModuleManager.skinChanger != null && ModuleManager.skinChanger.enabled;
        String sc = on ? "Skin Changer ON" : "Skin Changer OFF";
        boolean sh = in(mx, my, gx + 56, gy + gh - 28, pw - 112, 18);
        R.round(c, gx + 56, gy + gh - 28, pw - 112, 18, sh ? 0xFF222234 : 0xFF181826);
        R.text(c, R.fit(sc, pw - 118), gx + 56 + (pw - 112 - Math.min(R.w(sc), pw - 118)) / 2, gy + gh - 22, on ? 0xFF22C55E : 0xFFEF4444);
        if (click) {
            if (lh) cycle(-1);
            else if (rh) cycle(1);
            else if (sh && ModuleManager.skinChanger != null) { ModuleManager.skinChanger.toggle(); Config.save(); }
        }

        // --- jobb oldal: karakterkártyák + egyedi skinek
        int rx = gx + pw + 12, rw = gw - pw - 12;
        double maxScroll = Math.max(0, charContentH - gh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        int y = gy - (int) scroll;
        boolean vis = my >= gy && my < gy + gh;

        c.enableScissor(rx - 2, gy, rx + rw + 4, gy + gh);
        R.text(c, "CHARACTERS", rx, y, 0xFF7C7C94);
        y += 14;
        int cardW = 100, cardH = 100;
        int cols = Math.max(1, (rw + TGAP) / (cardW + TGAP));
        int cw2 = (rw - (cols - 1) * TGAP) / cols;
        for (int i = 0; i < Skins.NAMES.length; i++) {
            int cx = rx + (i % cols) * (cw2 + TGAP);
            int cy = y + (i / cols) * (cardH + TGAP);
            boolean hov = vis && in(mx, my, cx, cy, cw2, cardH);
            boolean active = idx == i;
            int[] pal = Skins.PALETTE[i];
            R.round(c, cx, hov ? cy - 1 : cy, cw2, cardH, hov ? 0xFF222234 : R.alpha(0x14141F, 0xEE));
            c.fillGradient(cx + 2, cy + 2, cx + cw2 - 2, cy + 40, R.alpha(pal[3], 0x44), 0x00000000);
            int fx = cx + cw2 / 2, fy = cy + 10;
            R.rect(c, fx - 8, fy, 16, 16, pal[0]);
            R.rect(c, fx - 8, fy, 16, 5, pal[3]);
            R.rect(c, fx - 5, fy + 8, 3, 3, 0xFF111118);
            R.rect(c, fx + 2, fy + 8, 3, 3, 0xFF111118);
            R.rect(c, fx - 10, fy + 17, 20, 20, pal[1]);
            R.rect(c, fx - 15, fy + 17, 5, 18, pal[1]);
            R.rect(c, fx + 10, fy + 17, 5, 18, pal[1]);
            R.rect(c, fx - 15, fy + 32, 5, 4, pal[3]);
            R.rect(c, fx + 10, fy + 32, 5, 4, pal[3]);
            R.rect(c, fx - 10, fy + 37, 9, 16, pal[2]);
            R.rect(c, fx + 1, fy + 37, 9, 16, pal[2]);
            String nm2 = R.fit(Skins.NAMES[i], cw2 - 8);
            R.text(c, nm2, cx + (cw2 - R.w(nm2)) / 2, cy + cardH - 16, 0xFFFFFFFF);
            if (active) {
                R.roundOutline(c, cx, cy, cw2, cardH, acc);
                R.text(c, "ACTIVE", cx + cw2 - R.w("ACTIVE") - 5, cy + 6, acc);
            }
            if (click && hov) {
                Skins.selectPreset(i);
                if (ModuleManager.skinChanger != null && !ModuleManager.skinChanger.enabled) ModuleManager.skinChanger.setEnabled(true, false);
                Config.save();
            }
        }
        y += ((Skins.NAMES.length + cols - 1) / cols) * (cardH + TGAP) + 2;

        boolean none = !Skins.active();
        boolean nh = vis && in(mx, my, rx, y, rw, 20);
        R.round(c, rx, y, rw, 20, none ? R.alpha(acc, 0x40) : (nh ? 0xFF222234 : R.alpha(0x14141F, 0xEE)));
        if (none) R.roundOutline(c, rx, y, rw, 20, acc);
        R.text(c, "Use my own Minecraft skin" + (none ? "  (active)" : ""), rx + 8, y + 6, 0xFFFFFFFF);
        if (click && nh) { Skins.selectNone(); Config.save(); }
        y += 30;

        R.text(c, "CUSTOM SKINS", rx, y, 0xFF7C7C94);
        boolean rh2 = vis && in(mx, my, rx + rw - 52, y - 4, 52, 14);
        R.round(c, rx + rw - 52, y - 4, 52, 14, rh2 ? R.alpha(acc, 0x66) : R.alpha(acc, 0x30));
        R.text(c, "Reload", rx + rw - 52 + (52 - R.w("Reload")) / 2, y - 1, 0xFFFFFFFF);
        if (click && rh2) { customFiles = Skins.customFiles(); status = customFiles.size() + " skin(s) found"; }
        y += 16;
        if (customFiles.isEmpty()) {
            R.text(c, "Drop 64x64 PNG skins into:", rx, y, 0xFF9A9AB0); y += 11;
            R.text(c, R.fit(".minecraft/config/steezclient/skins", rw), rx, y, acc); y += 11;
            R.text(c, "then press Reload.", rx, y, 0xFF9A9AB0); y += 14;
        } else {
            for (String f : customFiles) {
                boolean act = Skins.selection.equals("custom:" + f);
                boolean fh = vis && in(mx, my, rx, y, rw, 18);
                R.round(c, rx, y, rw, 18, act ? R.alpha(acc, 0x40) : (fh ? 0xFF222234 : R.alpha(0x14141F, 0xEE)));
                if (act) R.roundOutline(c, rx, y, rw, 18, acc);
                R.text(c, R.fit(f, rw - 16), rx + 8, y + 5, 0xFFFFFFFF);
                if (click && fh) {
                    if (Skins.selectCustom(f)) {
                        status = "Loaded " + f;
                        if (ModuleManager.skinChanger != null && !ModuleManager.skinChanger.enabled) ModuleManager.skinChanger.setEnabled(true, false);
                        Config.save();
                    } else status = "Could not load: needs a 64x64 PNG";
                }
                y += 21;
            }
        }
        if (!status.isEmpty()) { R.text(c, R.fit(status, rw), rx, y, 0xFFFACC15); y += 12; }
        R.text(c, "Skins are client-side: only you see them.", rx, y + 2, 0xFF5E5E75);
        y += 18;
        c.disableScissor();
        charContentH = (int) (y - (gy - (int) scroll));
    }

    // ------------------------------------------------------------------ Donut Room
    private void field(DrawContext c, int x, int y, int w, int idx, String label, int mx, int my, boolean click, boolean vis) {
        int acc = R.accent();
        R.text(c, label, x, y + 5, 0xFFB4B4C8);
        int fx = x + 76, fw = w - 76;
        boolean hov = vis && in(mx, my, fx, y, fw, 17);
        boolean act = focus == idx;
        R.round(c, fx, y, fw, 17, act ? 0xFF0B0B12 : (hov ? 0xFF222234 : 0xFF181826));
        if (act) R.roundOutline(c, fx, y, fw, 17, acc);
        String txt = buf[idx];
        boolean caret = act && (System.currentTimeMillis() / 500) % 2 == 0;
        if (txt.isEmpty() && !act) R.text(c, idx == 1 ? "optional" : "-", fx + 6, y + 5, 0xFF5E5E75);
        else R.text(c, R.fit(txt, fw - 14) + (caret ? "_" : ""), fx + 6, y + 5, 0xFFFFFFFF);
        if (click && hov) { if (focus >= 0 && focus != idx) commitField(); focus = idx; }
    }

    private boolean button(DrawContext c, int x, int y, int w, int h, String label, int mx, int my, boolean click, boolean vis, int color) {
        boolean hov = vis && in(mx, my, x, y, w, h);
        R.round(c, x, y, w, h, hov ? R.alpha(color, 0x88) : R.alpha(color, 0x44));
        R.roundOutline(c, x, y, w, h, R.alpha(color, 0xAA));
        R.text(c, R.fit(label, w - 8), x + (w - Math.min(R.w(label), w - 8)) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        return click && hov;
    }

    private void renderDonut(DrawContext c, MinecraftClient mc, int mx, int my, int gx, int gy, int gw, int gh, boolean click) {
        int acc = R.accent();
        double maxScroll = Math.max(0, donutContentH - gh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        boolean vis = my >= gy && my < gy + gh;
        int lw = Math.min(250, gw / 2 - 6);
        int rx = gx + lw + 12, rw = gw - lw - 12;
        int top = gy - (int) scroll;

        c.enableScissor(gx - 2, gy, gx + gw + 4, gy + gh);

        // ---------------- bal: szoba beállítások
        int y = top;
        R.round(c, gx, y, lw, 214, R.alpha(0x10101A, 0xF0));
        R.roundOutline(c, gx, y, lw, 214, R.alpha(acc, 0x88));
        // fánk-ikon
        int dxc = gx + 18, dyc = y + 18;
        for (int yy = -8; yy <= 8; yy++) for (int xx = -8; xx <= 8; xx++) {
            int d2 = xx * xx + yy * yy;
            if (d2 <= 64 && d2 >= 10) c.fill(dxc + xx, dyc + yy, dxc + xx + 1, dyc + yy + 1, d2 > 40 ? 0xFFD9A066 : 0xFFEC4899);
        }
        R.text(c, "DONUT ROOM", gx + 34, y + 8, 0xFFFFFFFF);
        String st = DonutRoom.open ? (DonutRoom.ended() ? "ENDED" : "OPEN") : "CLOSED";
        R.text(c, st, gx + lw - 10 - R.w(st), y + 8, DonutRoom.open ? (DonutRoom.ended() ? 0xFFFACC15 : 0xFF22C55E) : 0xFFEF4444);
        y += 30;

        // tárgy
        c.drawItem(DonutRoom.stack(), gx + 10, y);
        R.text(c, R.fit(DonutRoom.stack().getName().getString(), lw - 130), gx + 32, y + 4, acc);
        if (button(c, gx + lw - 96, y, 22, 17, "<", mx, my, click, vis, acc)) { DonutRoom.cycleItem(-1); Config.save(); }
        if (button(c, gx + lw - 72, y, 22, 17, ">", mx, my, click, vis, acc)) { DonutRoom.cycleItem(1); Config.save(); }
        if (button(c, gx + lw - 46, y, 38, 17, "Held", mx, my, click, vis, 0xFF3B82F6)) { DonutRoom.useHeldItem(mc); Config.save(); }
        y += 26;

        field(c, gx + 10, y, lw - 20, 0, "Min bid", mx, my, click, vis); y += 23;
        field(c, gx + 10, y, lw - 20, 1, "Worth", mx, my, click, vis); y += 23;
        field(c, gx + 10, y, lw - 20, 2, "Increment", mx, my, click, vis); y += 23;

        // időzítő
        int ti = 0;
        for (int k = 0; k < TIMER_OPTS.length; k++) if (TIMER_OPTS[k] == DonutRoom.minutes) ti = k;
        R.text(c, "Timer", gx + 10, y + 5, 0xFFB4B4C8);
        if (button(c, gx + 86, y, lw - 96, 17, DonutRoom.minutes == 0 ? "No timer" : DonutRoom.minutes + " min", mx, my, click, vis, acc)) {
            DonutRoom.minutes = TIMER_OPTS[(ti + 1) % TIMER_OPTS.length];
            Config.save();
        }
        y += 25;

        if (button(c, gx + 10, y, (lw - 28) / 2, 20, DonutRoom.open ? "New room" : "Open room", mx, my, click, vis, 0xFF22C55E)) {
            if (focus >= 0) commitField();
            DonutRoom.openRoom(); Config.save();
        }
        if (button(c, gx + 18 + (lw - 28) / 2, y, (lw - 28) / 2, 20, "Close room", mx, my, click, vis, 0xFFEF4444)) {
            DonutRoom.closeRoom(); Config.save();
        }
        y += 28;
        if (button(c, gx + 10, y, lw - 20, 18, "Auto-detect bids from chat: " + (DonutRoom.chatDetect ? "ON" : "OFF"), mx, my, click, vis, 0xFF8B5CF6)) {
            DonutRoom.chatDetect = !DonutRoom.chatDetect; Config.save();
        }
        int leftEnd = y + 30 - top;

        // ---------------- jobb: licitek
        int ry = top;
        R.round(c, rx, ry, rw, 214, R.alpha(0x10101A, 0xF0));
        R.roundOutline(c, rx, ry, rw, 214, R.alpha(acc, 0x88));
        ry += 10;
        c.drawItem(DonutRoom.stack(), rx + 10, ry);
        String leader = DonutRoom.leaderName();
        long hi = DonutRoom.highest();
        R.text(c, DonutRoom.ended() ? "WINNER" : "LEADING", rx + 34, ry, DonutRoom.ended() ? 0xFFFACC15 : 0xFF22C55E);
        R.text(c, R.fit(leader.isEmpty() ? "no bids yet" : leader + "  -  " + DonutRoom.money(hi), rw - 120), rx + 34, ry + 10, 0xFFFFFFFF);
        if (DonutRoom.minutes > 0 && DonutRoom.open) {
            String tm = DonutRoom.ended() ? "00:00" : DonutRoom.remaining();
            R.text(c, tm, rx + rw - 10 - R.w(tm), ry + 4, 0xFFFACC15);
        }
        ry += 26;
        // worth mérő
        if (DonutRoom.worth > 0) {
            int bw = rw - 20;
            double ratio = Math.min(1.5, hi / (double) DonutRoom.worth);
            R.round(c, rx + 10, ry, bw, 6, 0xFF2B2B3A);
            int fillW = Math.max(3, (int) (bw * Math.min(1.0, ratio)));
            R.round(c, rx + 10, ry, fillW, 6, ratio > 1.0 ? 0xFFEF4444 : (ratio > 0.8 ? 0xFFFACC15 : 0xFF22C55E));
            R.text(c, "Bid is " + (int) (ratio * 100) + "% of worth (" + DonutRoom.money(DonutRoom.worth) + ")", rx + 10, ry + 10, 0xFF8A8AA0);
            ry += 24;
        } else {
            R.text(c, "Set a worth to see how the bid compares.", rx + 10, ry, 0xFF5E5E75);
            ry += 16;
        }
        R.text(c, "Next minimum: " + DonutRoom.money(DonutRoom.nextMin()), rx + 10, ry, 0xFFB4B4C8);
        ry += 16;

        // licit leadása
        field(c, rx + 10, ry, rw - 20, 3, "Bidder", mx, my, click, vis); ry += 23;
        field(c, rx + 10, ry, rw - 20, 4, "Amount", mx, my, click, vis); ry += 23;
        int bwid = (rw - 28) / 2;
        if (button(c, rx + 10, ry, bwid, 20, "Place bid", mx, my, click, vis, 0xFF22C55E)) {
            if (focus >= 0) commitField();
            String msg = DonutRoom.placeBid(buf[3], DonutRoom.parseMoney(buf[4]));
            if (msg.contains("leads")) { buf[4] = ""; Config.save(); }
        }
        if (button(c, rx + 18 + bwid, ry, bwid, 20, "Next min", mx, my, click, vis, acc)) buf[4] = String.valueOf(DonutRoom.nextMin());
        ry += 26;
        if (!DonutRoom.message.isEmpty()) R.text(c, R.fit(DonutRoom.message, rw - 20), rx + 10, ry, 0xFFFACC15);
        ry += 14;

        // licit-előzmények (legutóbbiak legfelül)
        R.text(c, "BID HISTORY", rx + 10, ry, 0xFF7C7C94);
        ry += 12;
        int shown = 0;
        for (int i = DonutRoom.BIDS.size() - 1; i >= 0 && shown < 12; i--, shown++) {
            DonutRoom.Bid b = DonutRoom.BIDS.get(i);
            boolean top1 = b.amount == hi;
            R.round(c, rx + 10, ry, rw - 20, 14, top1 ? R.alpha(0x22C55E, 0x30) : 0xFF14141F);
            R.text(c, R.fit(b.name, rw - 100), rx + 16, ry + 3, 0xFFFFFFFF);
            String am = DonutRoom.money(b.amount);
            R.text(c, am, rx + rw - 16 - R.w(am), ry + 3, top1 ? 0xFF22C55E : 0xFFB4B4C8);
            ry += 16;
        }
        if (DonutRoom.BIDS.isEmpty()) { R.text(c, "No bids yet.", rx + 10, ry, 0xFF5E5E75); ry += 14; }
        int rightEnd = ry + 10 - top;

        c.disableScissor();
        donutContentH = Math.max(214, Math.max(leftEnd, rightEnd)) + 8;
    }

    // ------------------------------------------------------------------ HUD Editor
    private void renderEditor(DrawContext c, int mx, int my, int sw, int sh, boolean down, boolean click, boolean release) {
        int acc = R.accent();
        c.fill(0, 0, sw, sh, 0x66000000);
        String title = "HUD EDITOR - drag the elements";
        R.text(c, title, (sw - R.w(title)) / 2, 8, 0xFFFFFFFF);

        int bw = 70, bh = 16, by = 22;
        int dx = sw / 2 - bw - 4, rx = sw / 2 + 4;
        boolean dh = in(mx, my, dx, by, bw, bh), rh = in(mx, my, rx, by, bw, bh);
        R.round(c, dx, by, bw, bh, dh ? R.alpha(acc, 0xAA) : R.alpha(acc, 0x66));
        R.text(c, "Done", dx + (bw - R.w("Done")) / 2, by + 4, 0xFFFFFFFF);
        R.round(c, rx, by, bw, bh, rh ? 0xAA444455 : 0x66444455);
        R.text(c, "Reset", rx + (bw - R.w("Reset")) / 2, by + 4, 0xFFFFFFFF);
        if (click && dh) { editor = false; Config.save(); return; }
        if (click && rh) {
            for (SteezModule m : ModuleManager.ALL) if (m.draggable) { m.x = -1; m.y = -1; }
            R.resetLayout();
        }

        if (click && drag == null && !dh && !rh) {
            for (int i = ModuleManager.ALL.size() - 1; i >= 0; i--) {
                SteezModule m = ModuleManager.ALL.get(i);
                if (m.enabled && m.draggable && m.w > 0 && in(mx, my, m.x, m.y, m.w, m.h)) {
                    drag = m; dox = mx - m.x; doy = my - m.y;
                    break;
                }
            }
        }
        if (drag != null) {
            if (down) {
                drag.x = Math.max(0, Math.min(sw - drag.w, mx - dox));
                drag.y = Math.max(0, Math.min(sh - drag.h, my - doy));
            }
            if (release || !down) { drag = null; Config.save(); }
        }
        for (SteezModule m : ModuleManager.ALL) {
            if (!m.enabled || !m.draggable || m.w <= 0) continue;
            boolean hot = m == drag || in(mx, my, m.x, m.y, m.w, m.h);
            R.roundOutline(c, m.x - 2, m.y - 2, m.w + 4, m.h + 4, hot ? 0xFFFFFFFF : R.alpha(acc, 0xCC));
        }
    }

    /** Görgetés: ha a verzió ezt a szignatúrát hívja, működik; a fel/le nyilak mindig görgetnek. */
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= verticalAmount * 28;
        return true;
    }
}
