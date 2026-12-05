package hu.steez.util;

import hu.steez.module.ModuleManager;
import hu.steez.module.Visuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/** Egyedi capek: a textúrát futásidőben generálja (nincs szükség PNG fájlokra). */
public final class Capes {
    public static final String[] NAMES = {"Steez Purple", "Sunset", "Ocean", "Toxic", "Sakura", "Rainbow", "Void Stars", "Gold", "Ice", "Crimson"};
    private static final int[][] GRAD = {
            {0xFF7C3AED, 0xFF111827}, {0xFFFF7A18, 0xFFEC4899}, {0xFF06B6D4, 0xFF1D4ED8}, {0xFF84CC16, 0xFF14532D},
            {0xFFFBCFE8, 0xFFEC4899}, {0, 0}, {0xFF050510, 0xFF2E1065}, {0xFFFDE68A, 0xFFB45309}, {0xFFE0F2FE, 0xFF38BDF8}, {0xFFEF4444, 0xFF450A0A}};
    private static final AssetInfo.TextureAssetInfo[] CACHE = new AssetInfo.TextureAssetInfo[NAMES.length];

    private Capes() {}

    /** -1, ha a cape ki van kapcsolva. */
    public static int style() {
        if (Visuals.cape == null || !Visuals.cape.enabled) return -1;
        return Math.max(0, Math.min(NAMES.length - 1, (int) Visuals.cape.getNum("Style")));
    }

    public static AssetInfo.TextureAssetInfo info(int i) {
        if (i < 0 || i >= NAMES.length) return null;
        if (CACHE[i] != null) return CACHE[i];
        try {
            NativeImage img = new NativeImage(64, 32, false);
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 64; x++) {
                    int col;
                    if (i == 5) {
                        col = java.awt.Color.HSBtoRGB((x + y) / 48f, 0.65f, 1f) | 0xFF000000;
                    } else {
                        col = R.mix(GRAD[i][0], GRAD[i][1], y / 31f);
                        if (i == 6 && ((x * 7 + y * 13) % 29 == 0)) col = 0xFFFFFFFF;
                        if (x % 11 == 0 || y == 0) col = R.mix(col, 0xFFFFFFFF, 0.12f);
                    }
                    img.setColorArgb(x, y, col | 0xFF000000);
                }
            }
            String base = "cape_" + i;
            Identifier id = Identifier.of("steezclient", "capes/" + base);
            Identifier path = Identifier.of("steezclient", "textures/capes/" + base + ".png");
            MinecraftClient.getInstance().getTextureManager().registerTexture(path, new NativeImageBackedTexture(() -> "steez_" + base, img));
            CACHE[i] = new AssetInfo.TextureAssetInfo(id, path);
            return CACHE[i];
        } catch (Throwable t) {
            return null;
        }
    }
}
