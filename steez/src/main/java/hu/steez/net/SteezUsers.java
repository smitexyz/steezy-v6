package hu.steez.net;

import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Steez-felhasználók felismerése SZERVER NÉLKÜL: a repo gyökerében lévő users.txt fájlt
 * olvassa (raw.githubusercontent.com). Soronként egy Minecraft-név. Te magad mindig Steez-felhasználó vagy.
 */
public final class SteezUsers {
    public static final String LIST_URL = "https://raw.githubusercontent.com/smitexyz/steezy/main/users.txt";

    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();
    private static volatile long lastFetch = 0;
    private static volatile boolean loading = false;

    private SteezUsers() {}

    public static void tick(MinecraftClient mc) {
        if (mc.player != null) NAMES.add(mc.player.getName().getString().toLowerCase(Locale.ROOT));
        long now = System.currentTimeMillis();
        if (!loading && now - lastFetch > 600_000L) fetch();
    }

    private static void fetch() {
        loading = true;
        lastFetch = System.currentTimeMillis();
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(LIST_URL)).timeout(Duration.ofSeconds(8)).GET().build();
            HttpClient.newHttpClient().sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
                try {
                    if (err == null && res != null && res.statusCode() == 200) {
                        for (String line : res.body().split("\\R")) {
                            String t = line.trim();
                            if (t.isEmpty() || t.startsWith("#")) continue;
                            NAMES.add(t.toLowerCase(Locale.ROOT));
                        }
                    }
                } finally {
                    loading = false;
                }
            });
        } catch (Exception e) {
            loading = false;
        }
    }

    public static boolean isSteezName(String name) {
        return name != null && NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    /** Szövegből (pl. tab-lista név csapat-előtaggal) kikeresi a játékosnevet tokenenként. */
    public static boolean containsSteezName(String text) {
        if (text == null) return false;
        for (String tok : text.split("[^A-Za-z0-9_]+")) {
            if (tok.length() >= 3 && NAMES.contains(tok.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }
}
