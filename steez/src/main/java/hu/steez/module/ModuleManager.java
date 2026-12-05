package hu.steez.module;

import hu.steez.module.Mods.*;
import hu.steez.util.R;
import hu.steez.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class ModuleManager {
    public static final List<SteezModule> ALL = new ArrayList<>();
    public static SteezModule hudStyle, tabLogo, nametagLogo, zoom, rainbow, myTag, skinChanger, logoStyle,
            chatLogo, chatTime, mentionHl, mentionNotify;

    private static final String[] FACE = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
    private static final String[] AXIS = {"+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z"};

    private ModuleManager() {}

    private static <T extends SteezModule> T add(T m) { ALL.add(m); return m; }

    private static TextModule txtC(Category cat, String name, String desc, TextModule.Fn fn) { return add(new TextModule(name, desc, cat, fn)); }
    private static TextModule txt(String name, String desc, TextModule.Fn fn) { return txtC(Category.HUD, name, desc, fn); }
    private static TextModule stat(String name, String desc, TextModule.Fn fn) { return txtC(Category.STATS, name, desc, fn); }

    private static Fx fx(String name, String desc, Category cat, boolean drag, Painter p) { return add(new Fx(name, desc, cat, drag, p)); }

    static int count(MinecraftClient mc, Item item) {
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) n += s.getCount();
        }
        return n;
    }

    private static int dirIndex(float yaw) {
        double y = ((yaw % 360) + 360) % 360;
        return (int) Math.floor((y + 22.5) / 45.0) % 8;
    }

    private static String two(long v) { return v < 10 ? "0" + v : String.valueOf(v); }

    // ---- festő segédek
    private static void edges(DrawContext c, int sw, int sh, int size, int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        c.fillGradient(0, 0, sw, size, R.alpha(rgb, a), R.alpha(rgb, 0));
        c.fillGradient(0, sh - size, sw, sh, R.alpha(rgb, 0), R.alpha(rgb, a));
        for (int i = 0; i < size; i += 2) {
            int al = (int) (a * (1.0 - i / (double) size));
            c.fill(i, 0, i + 2, sh, R.alpha(rgb, al / 2));
            c.fill(sw - i - 2, 0, sw - i, sh, R.alpha(rgb, al / 2));
        }
    }

    private static void tint(String name, String desc, int rgb, int def) {
        SteezModule m = fx(name, desc, Category.VISUAL, false, (c, mc, self) ->
                c.fill(0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), R.alpha(rgb, (int) (self.getNum("Strength") * 2.55))));
        m.num("Strength", def, 3, 40, 1);
    }

    private static void bar(String name, String desc, Function<MinecraftClient, Double> frac, int color, Function<MinecraftClient, String> label) {
        SteezModule m = fx(name, desc, Category.VISUAL, true, (c, mc, self) -> {
            int w = (int) self.getNum("Width"), h = 12;
            R.box(self, c, w, h + 4);
            double f = Math.max(0, Math.min(1, frac.apply(mc)));
            R.round(c, self.x + 4, self.y + 2, w - 8, h, 0xFF1B1B26);
            if (f > 0) R.round(c, self.x + 4, self.y + 2, Math.max(3, (int) ((w - 8) * f)), h, color);
            String t = label.apply(mc);
            R.text(c, t, self.x + (w - R.w(t)) / 2, self.y + 4, 0xFFFFFFFF);
        });
        m.num("Width", 100, 60, 200, 10);
    }


    public static void init() {
        Visuals.init();
        // ======================================================= VISUAL: hátterek / overlayek (először, hogy a HUD fölöttük legyen)
        SteezModule vig = fx("Vignette", "Dark soft edges around the screen.", Category.VISUAL, false, (c, mc, self) ->
                edges(c, c.getScaledWindowWidth(), c.getScaledWindowHeight(), 60, 0x000000, (int) (self.getNum("Strength") * 2.55)));
        vig.num("Strength", 45, 10, 100, 5);
        SteezModule bars = fx("Cinematic Bars", "Black bars at the top and bottom of the screen.", Category.VISUAL, false, (c, mc, self) -> {
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int bh = (int) (sh * self.getNum("Size") / 100.0);
            c.fill(0, 0, sw, bh, 0xFF000000);
            c.fill(0, sh - bh, sw, sh, 0xFF000000);
        });
        bars.num("Size", 10, 4, 20, 1);
        fx("Screen Border", "A pulsing accent colored border around the screen.", Category.VISUAL, false, (c, mc, self) -> {
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            int a = 90 + (int) (70 * Math.abs(Math.sin(System.currentTimeMillis() / 700.0)));
            int col = R.alpha(R.accent(), a), t = 2;
            c.fill(0, 0, sw, t, col); c.fill(0, sh - t, sw, sh, col); c.fill(0, 0, t, sh, col); c.fill(sw - t, 0, sw, sh, col);
        });
        fx("Damage Flash", "Red flash on the screen edges when you take damage.", Category.VISUAL, false, (c, mc, self) -> {
            if (mc.player.hurtTime <= 0) return;
            edges(c, c.getScaledWindowWidth(), c.getScaledWindowHeight(), 50, 0xFF0000, mc.player.hurtTime * 18);
        });
        SteezModule lhv = fx("Low Health Vignette", "Pulsing red edges when your health is low.", Category.VISUAL, false, (c, mc, self) -> {
            if (mc.player.getHealth() > self.getNum("Hearts") * 2) return;
            int a = 70 + (int) (90 * Math.abs(Math.sin(System.currentTimeMillis() / 350.0)));
            edges(c, c.getScaledWindowWidth(), c.getScaledWindowHeight(), 70, 0xFF0000, a);
        });
        lhv.num("Hearts", 4, 1, 9, 1);
        fx("Hit Marker", "A small X around the crosshair when you hit something.", Category.VISUAL, false, (c, mc, self) -> {
            long age = System.currentTimeMillis() - Stats.lastHit;
            if (age > 220) return;
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            int a = (int) (255 * (1 - age / 220.0));
            int col = R.alpha(0xFFFFFF, a);
            for (int i = 4; i <= 8; i++) {
                c.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, col); c.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, col);
                c.fill(cx + i, cy - i - 1, cx + i + 1, cy - i, col); c.fill(cx - i - 1, cy - i - 1, cx - i, cy - i, col);
            }
        });
        fx("Center Dot", "A small accent colored dot in the middle of the screen.", Category.VISUAL, false, (c, mc, self) -> {
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            c.fill(cx - 1, cy - 1, cx + 2, cy + 2, R.alpha(R.accent(), 0xDD));
        });
        tint("Warm Filter", "A warm orange tint over the screen.", 0xFF9A3C, 10);
        tint("Cool Filter", "A cool blue tint over the screen.", 0x4C8DFF, 10);
        tint("Sepia Filter", "A vintage brown tint over the screen.", 0x8B5A2B, 14);
        tint("Night Filter", "A dark blue night tint over the screen.", 0x0A1030, 18);
        tint("Sunset Filter", "A pink-orange sunset tint over the screen.", 0xFF6B4A, 9);
        tint("Mint Filter", "A fresh green tint over the screen.", 0x3DDC97, 8);
        tint("Rose Filter", "A soft pink tint over the screen.", 0xFF6FA8, 8);
        tint("Ocean Filter", "A deep teal tint over the screen.", 0x0E7C86, 12);
        SteezModule rtint = fx("Rainbow Tint", "A slowly shifting rainbow tint over the screen.", Category.VISUAL, false, (c, mc, self) -> {
            int rgb = java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 9000L) / 9000f, 0.7f, 1f) & 0xFFFFFF;
            c.fill(0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), R.alpha(rgb, (int) (self.getNum("Strength") * 2.55)));
        });
        rtint.num("Strength", 8, 3, 30, 1);
        fx("Logo Corner", "The Steez logo in the bottom right corner of the screen.", Category.VISUAL, false, (c, mc, self) ->
                R.logo(c, c.getScaledWindowWidth() - R.LOGO_W - 8, c.getScaledWindowHeight() - R.LOGO_H - 8));

        // ---- statusz-sávok és kijelzők (húzhatók)
        bar("Health Bar", "A health bar you can move anywhere.", mc -> mc.player.getHealth() / (double) Math.max(1f, mc.player.getMaxHealth()), 0xFFEF4444,
                mc -> String.format(Locale.ROOT, "%.0f / %.0f", mc.player.getHealth(), mc.player.getMaxHealth()));
        bar("Hunger Bar", "A hunger bar you can move anywhere.", mc -> mc.player.getHungerManager().getFoodLevel() / 20.0, 0xFFF59E0B,
                mc -> "Food " + mc.player.getHungerManager().getFoodLevel());
        bar("XP Bar", "Experience progress to the next level.", mc -> (double) mc.player.experienceProgress, 0xFF84CC16, mc -> "Level " + mc.player.experienceLevel);
        bar("Air Bar", "Remaining air under water.", mc -> mc.player.getAir() / (double) Math.max(1, mc.player.getMaxAir()), 0xFF38BDF8,
                mc -> "Air " + (mc.player.getAir() * 100 / Math.max(1, mc.player.getMaxAir())) + "%");
        bar("FPS Bar", "FPS as a colored bar.", mc -> mc.getCurrentFps() / 240.0, 0xFF22C55E, mc -> mc.getCurrentFps() + " FPS");
        bar("Speedometer", "Speed as a bar (up to 20 blocks/s).", mc -> Stats.speed / 20.0, R.ACCENTS[0], mc -> String.format(Locale.ROOT, "%.1f b/s", Stats.speed));
        fx("Ping Bars", "Signal-strength style ping indicator.", Category.VISUAL, true, (c, mc, self) -> {
            int p = Stats.ping(mc);
            int lvl = p < 0 ? 0 : p < 60 ? 4 : p < 120 ? 3 : p < 200 ? 2 : 1;
            R.box(self, c, 44, 16);
            for (int i = 0; i < 4; i++) {
                int bh = 3 + i * 3;
                c.fill(self.x + 6 + i * 4, self.y + 14 - bh, self.x + 9 + i * 4, self.y + 14, i < lvl ? (lvl >= 3 ? 0xFF22C55E : lvl == 2 ? 0xFFFACC15 : 0xFFEF4444) : 0xFF2B2B3A);
            }
            R.text(c, p < 0 ? "-" : String.valueOf(p), self.x + 26, self.y + 4, 0xFFFFFFFF);
        });
        fx("Info Bar", "A slim bar along the top of the screen with FPS, ping and position.", Category.VISUAL, false, (c, mc, self) -> {
            int sw = c.getScaledWindowWidth();
            int p = Stats.ping(mc);
            String t = mc.getCurrentFps() + " FPS   |   " + (p < 0 ? "-" : p + " ms") + "   |   " + (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();
            c.fill(0, 0, sw, 13, 0xAA0C0C14);
            c.fill(0, 13, sw, 14, R.alpha(R.accent(), 0xBB));
            R.text(c, t, (sw - R.w(t)) / 2, 3, 0xFFFFFFFF);
        });

        // ======================================================= VISUAL: Steez
        add(new Watermark()).on();
        add(new ModuleList());
        myTag = add(new MyNametag()).on();
        skinChanger = add(new Flag("Skin Changer", "Use one of the Steez characters or your own PNG skin (only you see it). Pick it in the Characters tab.", Category.VISUAL)).on();
        rainbow = add(new Flag("Rainbow Accent", "Animated rainbow accent color everywhere.", Category.VISUAL));
        hudStyle = add(new Flag("HUD Style", "Dark panel background behind HUD elements.", Category.VISUAL));
        hudStyle.num("Opacity", 60, 10, 100, 5);
        hudStyle.bool("Accent Bar", true);
        hudStyle.bool("Glass", true);
        hudStyle.on();
        logoStyle = add(new Flag("Logo Style", "Turn on 'Text badge' to show [SC] instead of the image logo in names and chat.", Category.VISUAL));
        logoStyle.bool("Text badge", false);
        logoStyle.on();
        tabLogo = add(new Flag("Tab Logo", "Shows the Steez logo next to Steez users in the tab list.", Category.VISUAL)).on();
        nametagLogo = add(new Flag("Nametag Logo", "Shows the Steez logo next to Steez users' nametags.", Category.VISUAL)).on();
        add(new SpotifyLyrics());

        // ======================================================= HUD
        txt("FPS", "Current frames per second.", (mc, s) -> "FPS: " + mc.getCurrentFps()).on();
        txt("FPS Stats", "Min / avg / max FPS of the last 10 seconds.", (mc, s) -> "FPS: " + Stats.fpsMin() + " / " + Stats.fpsAvg() + " / " + Stats.fpsMax());
        txt("Ping", "Your latency to the server.", (mc, s) -> {
            int p = Stats.ping(mc);
            return "Ping: " + (p < 0 ? "-" : p + " ms");
        }).on();
        TextModule coords = txt("Coordinates", "Your XYZ position.", (mc, s) -> {
            int d = (int) s.getNum("Decimals");
            String f = "%." + d + "f";
            return "XYZ: " + String.format(Locale.ROOT, f + " / " + f + " / " + f, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        });
        coords.num("Decimals", 1, 0, 3, 1);
        coords.on();
        txt("Nether Coords", "XZ converted to the Nether (x / 8).", (mc, s) ->
                "Nether: " + (int) Math.floor(mc.player.getX() / 8) + " / " + (int) Math.floor(mc.player.getZ() / 8));
        txt("Chunk Position", "Chunk coordinates and position inside the chunk.", (mc, s) -> {
            int bx = (int) Math.floor(mc.player.getX()), bz = (int) Math.floor(mc.player.getZ());
            return "Chunk: " + (bx >> 4) + ", " + (bz >> 4) + " (" + (bx & 15) + ", " + (bz & 15) + ")";
        });
        txt("Direction", "Facing direction and axis.", (mc, s) -> {
            int i = dirIndex(mc.player.getYaw());
            return "Facing: " + FACE[i] + " (" + AXIS[i] + ")";
        });
        txt("Rotation", "Yaw and pitch.", (mc, s) -> {
            float yaw = ((mc.player.getYaw() % 360) + 540) % 360 - 180;
            return "Yaw/Pitch: " + String.format(Locale.ROOT, "%.1f / %.1f", yaw, mc.player.getPitch());
        });
        txt("Dimension", "The dimension you are in.", (mc, s) -> "Dimension: " + mc.world.getRegistryKey().getValue().getPath());
        txt("FOV", "Your field of view.", (mc, s) -> "FOV: " + mc.options.getFov().getValue());
        txt("Memory", "Java memory usage.", (mc, s) -> {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
            return "Memory: " + used + " / " + max + " MB";
        });
        txt("Server IP", "Address of the server you are on.", (mc, s) -> {
            ServerInfo i = mc.getCurrentServerEntry();
            return "Server: " + (i == null ? "Singleplayer" : i.address);
        });
        txt("Player Count", "Players currently in the tab list.", (mc, s) -> {
            ClientPlayNetworkHandler h = mc.getNetworkHandler();
            return "Players: " + (h == null ? 0 : h.getPlayerList().size());
        });
        txt("Move State", "Walking / sprinting / sneaking.", (mc, s) -> {
            String st = mc.player.isSneaking() ? "Sneaking" : mc.player.isSprinting() ? "Sprinting" : Stats.speed > 0.5 ? "Walking" : "Standing";
            return "State: " + st;
        });
        txt("Health", "Your health.", (mc, s) -> "Health: " + String.format(Locale.ROOT, "%.1f / %.0f", mc.player.getHealth(), mc.player.getMaxHealth()));
        txt("Hunger", "Your food level.", (mc, s) -> "Hunger: " + mc.player.getHungerManager().getFoodLevel() + " / 20");
        txt("Saturation", "Hunger saturation.", (mc, s) -> "Saturation: " + String.format(Locale.ROOT, "%.1f", mc.player.getHungerManager().getSaturationLevel()));
        txt("Air", "Remaining air while underwater.", (mc, s) -> "Air: " + (mc.player.getAir() * 100 / Math.max(1, mc.player.getMaxAir())) + "%");
        TextModule clock = txt("Clock", "Real-world time.", (mc, s) -> {
            String p = (s.getBool("24 Hour") ? "HH:mm" : "hh:mm") + (s.getBool("Seconds") ? ":ss" : "") + (s.getBool("24 Hour") ? "" : " a");
            return "Time: " + LocalTime.now().format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH));
        });
        clock.bool("24 Hour", true);
        clock.bool("Seconds", false);
        txt("Date", "Today's date.", (mc, s) -> "Date: " + LocalDate.now());
        txt("Session Timer", "How long you have been playing.", (mc, s) -> {
            long sec = (System.currentTimeMillis() - Stats.sessionStart) / 1000;
            return "Session: " + two(sec / 3600) + ":" + two(sec / 60 % 60) + ":" + two(sec % 60);
        });
        add(new ListModule("Potion Effects", "Active status effects with remaining time.", Category.HUD, (mc, s) -> {
            List<String> out = new ArrayList<>();
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String n = e.getEffectType().value().getName().getString();
                int sec = e.getDuration() / 20;
                String t = e.getDuration() < 0 || e.getDuration() > 99999 ? "inf" : (sec / 60) + ":" + two(sec % 60);
                out.add(n + " " + (e.getAmplifier() + 1) + ": " + t);
            }
            return out;
        }));
        add(new Keystrokes());
        add(new Graph("FPS Graph", "Live FPS history graph.", "FPS", () -> Stats.fpsHist));
        add(new Graph("Ping Graph", "Live ping history graph.", "Ping", () -> Stats.pingHist));
        add(new Compass());
        add(new SpotifyHud());
        add(new DonutHud()).on();

        // ======================================================= STATS
        stat("Speed", "Horizontal speed in blocks per second.", (mc, s) -> "Speed: " + String.format(Locale.ROOT, "%.2f b/s", Stats.speed));
        stat("Vertical Speed", "Vertical speed in blocks per second.", (mc, s) -> "V-Speed: " + String.format(Locale.ROOT, "%.2f b/s", Stats.vspeed));
        stat("Distance", "Distance travelled this session.", (mc, s) -> "Distance: " + String.format(Locale.ROOT, "%.0f blocks", Stats.distance));
        stat("CPS", "Clicks per second (left | right).", (mc, s) -> "CPS: " + Stats.cpsL() + " | " + Stats.cpsR()).on();
        stat("Combo Counter", "Consecutive hits without being hit.", (mc, s) -> "Combo: " + Stats.combo);
        stat("Top Speed", "Highest speed reached this session.", (mc, s) -> "Top speed: " + String.format(Locale.ROOT, "%.1f b/s", Stats.topSpeed));
        stat("Jumps", "How many times you jumped.", (mc, s) -> "Jumps: " + Stats.jumps);
        stat("Deaths", "How many times you died.", (mc, s) -> "Deaths: " + Stats.deaths);
        stat("Damage Taken", "Total damage taken.", (mc, s) -> "Damage taken: " + String.format(Locale.ROOT, "%.0f", Stats.damageTaken));
        stat("Hits Taken", "How many times you got hit.", (mc, s) -> "Hits taken: " + Stats.hitsTaken);
        stat("Hits Dealt", "How many times you attacked.", (mc, s) -> "Hits dealt: " + Stats.hitsDealt);
        stat("Longest Combo", "Your best combo this session.", (mc, s) -> "Best combo: " + Stats.maxCombo);
        stat("Time Alive", "Time since your last respawn.", (mc, s) -> {
            long sec = (System.currentTimeMillis() - Stats.aliveStart) / 1000;
            return "Alive: " + two(sec / 3600) + ":" + two(sec / 60 % 60) + ":" + two(sec % 60);
        });

        // ======================================================= UTILITY
        add(new AutoSprint());
        zoom = add(new Zoom());
        add(new AutoRespawn());
        add(new Waypoint());
        txtC(Category.UTILITY, "Death Coords", "Remembers where you died and how far away it is.", (mc, s) -> {
            if (!Stats.hasDeath) return "Death: none yet";
            double dx = Stats.deathX - mc.player.getX(), dz = Stats.deathZ - mc.player.getZ();
            return "Death: " + (int) Stats.deathX + " " + (int) Stats.deathY + " " + (int) Stats.deathZ + "  (" + (int) Math.sqrt(dx * dx + dz * dz) + "m)";
        });

        // ======================================================= CHAT
        chatLogo = add(new Flag("Chat Logo", "Shows the Steez logo next to Steez users' names in chat (including your own messages).", Category.CHAT)).on();
        chatTime = add(new Flag("Chat Timestamps", "Adds the time in front of every chat message.", Category.CHAT));
        chatTime.bool("24 Hour", true);
        chatTime.bool("Seconds", false);
        mentionHl = add(new Flag("Mention Highlight", "Highlights your name in gold when someone mentions you.", Category.CHAT)).on();
        mentionNotify = add(new Flag("Mention Notify", "Shows a pop-up when someone mentions your name in chat.", Category.CHAT));

        // ======================================================= mindig legfelül
        add(new Notifications()).on();
    }

    private static void setNum(String module, String name, double def, double min, double max, double step) {
        for (SteezModule m : ALL) if (m.name.equals(module)) { m.num(name, def, min, max, step); return; }
    }

    public static void tick(MinecraftClient mc) {
        for (SteezModule m : ALL) if (m.enabled) m.onTick(mc);
    }

    public static int enabledCount(Category c) {
        int n = 0;
        for (SteezModule m : ALL) if (m.cat == c && m.enabled) n++;
        return n;
    }

    public static List<SteezModule> of(Category c) {
        List<SteezModule> l = new ArrayList<>();
        for (SteezModule m : ALL) if (m.cat == c) l.add(m);
        return l;
    }
}
