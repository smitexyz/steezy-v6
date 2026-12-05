package hu.steez.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Saját játékos skinjének lecserélése (csak a te kliensedben látszik): 5 beépített karakter + egyedi PNG skinek. */
public final class Skins {
    public static final String[] NAMES = {"Tung Tung Sahur", "Tralalero", "Bombardiro", "Cappuccino", "Steez", "Neon", "Ghost", "Ember", "Frost", "Toxic"};
    public static final String[] FILES = {"tungtung", "tralalero", "bombardiro", "cappuccino", "steez", "neon", "ghost", "ember", "frost", "toxic"};
    public static final String[] DESC = {
            "A wooden log with a stern face. Sahur time!",
            "The blue shark in white sneakers.",
            "Green bomber crocodile in a pilot cap.",
            "Ninja with a coffee cup for a head.",
            "The signature Steez purple-black outfit.",
            "Black hoodie with a glowing purple visor.",
            "Pale ghost with hollow eyes.",
            "Blazing red armor and flame hair.",
            "Ice-blue suit with frosty white hair.",
            "Green hazmat suit with a gas mask."
    };
    /** {fej, test, láb, kiemelés} színek az előnézeti kártyákhoz. */
    public static final int[][] PALETTE = {
            {0xFFA6703E, 0xFF8A5A2E, 0xFF78502A, 0xFFE8C07A},
            {0xFF5880AA, 0xFF5880AA, 0xFF32506F, 0xFFFFFFFF},
            {0xFF4F8F3A, 0xFF5A6B3A, 0xFF48562E, 0xFFFACC15},
            {0xFFF2F2F2, 0xFF1B1B1F, 0xFF121214, 0xFFC81E28},
            {0xFFF1C9A5, 0xFF101018, 0xFF1B1B28, 0xFFA855F7},
            {0xFFF1C9A5, 0xFF15151F, 0xFF22222F, 0xFFA855F7},
            {0xFFE8E8F0, 0xFFD0D0DC, 0xFFB0B0C0, 0xFFFFFFFF},
            {0xFFE0A070, 0xFF7A1B1B, 0xFF3A1010, 0xFFFF7A18},
            {0xFFCFE8F5, 0xFF2A6FA0, 0xFF1D4A70, 0xFF67E8F9},
            {0xFFB8D9A0, 0xFF2F6B2F, 0xFF1F3F1F, 0xFFFACC15}
    };

    /** "" = saját skin, "preset:N", "custom:fájlnév.png" */
    public static String selection = "";

    private static final Map<String, AssetInfo.TextureAssetInfo> CUSTOM = new HashMap<>();
    private static SkinTextures lastOrig, lastResult;
    private static String lastSel = "";

    private Skins() {}

    public static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("steezclient").resolve("skins"); }

    public static boolean active() { return !selection.isEmpty(); }

    public static String label() {
        if (selection.startsWith("preset:")) {
            int i = idx();
            return i >= 0 ? NAMES[i] : "?";
        }
        if (selection.startsWith("custom:")) return selection.substring(7);
        return "My own skin";
    }

    public static int idx() {
        if (!selection.startsWith("preset:")) return -1;
        try {
            int i = Integer.parseInt(selection.substring(7));
            return i >= 0 && i < NAMES.length ? i : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static void selectPreset(int i) { selection = "preset:" + i; }
    public static void selectNone() { selection = ""; }

    public static boolean selectCustom(String file) {
        if (loadCustom(file) == null) return false;
        selection = "custom:" + file;
        return true;
    }

    public static List<String> customFiles() {
        List<String> out = new ArrayList<>();
        try {
            Path d = dir();
            Files.createDirectories(d);
            try (Stream<Path> s = Files.list(d)) {
                s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                        .forEach(p -> out.add(p.getFileName().toString()));
            }
        } catch (Exception ignored) {
        }
        out.sort(String::compareToIgnoreCase);
        return out;
    }

    /** Beolvassa a 64x64-es PNG-t és dinamikus textúraként regisztrálja. A textúra útvonalát adja vissza. */
    private static AssetInfo.TextureAssetInfo loadCustom(String file) {
        AssetInfo.TextureAssetInfo cached = CUSTOM.get(file);
        if (cached != null) return cached;
        try {
            Path f = dir().resolve(file);
            NativeImage img;
            try (InputStream in = Files.newInputStream(f)) { img = NativeImage.read(in); }
            if (img.getWidth() != 64 || img.getHeight() != 64) { img.close(); return null; }
            String base = file.substring(0, file.length() - 4).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            Identifier id = Identifier.of("steezclient", "custom/" + base);
            Identifier path = Identifier.of("steezclient", "textures/custom/" + base + ".png");
            MinecraftClient.getInstance().getTextureManager().registerTexture(path, new NativeImageBackedTexture(() -> "steez_custom_" + base, img));
            AssetInfo.TextureAssetInfo info = new AssetInfo.TextureAssetInfo(id, path);
            CUSTOM.put(file, info);
            return info;
        } catch (Exception e) {
            return null;
        }
    }

    private static int lastCape = -2;

    /** A getSkin() visszatérési értékét cseréli ki a kiválasztott skinre / capere. */
    public static SkinTextures apply(SkinTextures orig) {
        int cs = Capes.style();
        if (orig == null || (selection.isEmpty() && cs < 0)) return orig;
        if (orig == lastOrig && selection.equals(lastSel) && cs == lastCape && lastResult != null) return lastResult;
        AssetInfo.TextureAssetInfo info = null;
        int i = idx();
        if (i >= 0) {
            info = new AssetInfo.TextureAssetInfo(Identifier.of("steezclient", "skins/" + FILES[i]));
        } else if (selection.startsWith("custom:")) {
            info = loadCustom(selection.substring(7));
        }
        Optional<AssetInfo.TextureAssetInfo> cape = cs >= 0 ? Optional.ofNullable(Capes.info(cs)) : Optional.empty();
        if (info == null && cape.isEmpty()) return orig;
        SkinTextures.SkinOverride ov = SkinTextures.SkinOverride.create(Optional.ofNullable(info), cape, Optional.empty(), Optional.empty());
        lastOrig = orig; lastSel = selection; lastCape = cs; lastResult = orig.withOverride(ov);
        return lastResult;
    }
}
