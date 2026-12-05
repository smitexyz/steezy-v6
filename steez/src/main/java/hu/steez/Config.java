package hu.steez;

import hu.steez.module.ModuleManager;
import hu.steez.module.Setting;
import hu.steez.util.DonutRoom;
import hu.steez.util.Skins;
import hu.steez.module.SteezModule;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static int accent = 0;

    private Config() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("steezclient.properties"); }
    private static String key(SteezModule m) { return m.name.replace(' ', '_'); }
    private static String skey(Setting s) { return s.name.replace(' ', '_'); }

    public static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("accent", String.valueOf(accent));
            p.setProperty("skin", Skins.selection);
            DonutRoom.save(p);
            for (SteezModule m : ModuleManager.ALL) {
                String k = "m." + key(m);
                p.setProperty(k + ".on", String.valueOf(m.enabled));
                p.setProperty(k + ".x", String.valueOf(m.x));
                p.setProperty(k + ".y", String.valueOf(m.y));
                for (Setting s : m.settings) {
                    p.setProperty(k + ".s." + skey(s), s.isBool ? String.valueOf(s.b) : String.valueOf(s.v));
                }
            }
            try (OutputStream o = Files.newOutputStream(file())) { p.store(o, "Steez Client"); }
        } catch (Exception ignored) {
        }
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream i = Files.newInputStream(f)) { p.load(i); }
            accent = Integer.parseInt(p.getProperty("accent", "0"));
            Skins.selection = p.getProperty("skin", "");
            DonutRoom.load(p);
            for (SteezModule m : ModuleManager.ALL) {
                String k = "m." + key(m);
                String on = p.getProperty(k + ".on");
                if (on != null) m.setEnabled(Boolean.parseBoolean(on), false);
                String x = p.getProperty(k + ".x"), y = p.getProperty(k + ".y");
                if (x != null && y != null) { m.x = Integer.parseInt(x); m.y = Integer.parseInt(y); }
                for (Setting s : m.settings) {
                    String v = p.getProperty(k + ".s." + skey(s));
                    if (v == null) continue;
                    if (s.isBool) s.b = Boolean.parseBoolean(v);
                    else s.v = Math.max(s.min, Math.min(s.max, Double.parseDouble(v)));
                }
            }
        } catch (Exception ignored) {
        }
    }
}
