package hu.steez.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Szinkronizált dalszövegek az ingyenes LRCLIB szolgáltatásból (https://lrclib.net), kulcs nélkül. */
public final class Lyrics {
    public static final class Line {
        public final long ms; public final String text;
        Line(long ms, String text) { this.ms = ms; this.text = text; }
    }

    public static volatile List<Line> lines = Collections.emptyList();
    public static volatile String status = "";
    private static volatile String current = "";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?]");

    private Lyrics() {}

    public static void load(String artist, String title) {
        String key = artist + "|" + title;
        current = key;
        lines = Collections.emptyList();
        status = "Loading lyrics...";
        Thread t = new Thread(() -> {
            try {
                String lrc = get(artist, title);
                if (lrc == null) lrc = search(artist, title);
                if (!key.equals(current)) return; // közben számot váltottunk
                if (lrc == null || lrc.isBlank()) { status = "No synced lyrics found"; return; }
                List<Line> parsed = parse(lrc);
                lines = parsed;
                status = parsed.isEmpty() ? "No synced lyrics found" : "";
            } catch (Exception e) {
                if (key.equals(current)) status = "Lyrics unavailable";
            }
        }, "steez-lyrics");
        t.setDaemon(true);
        t.start();
    }

    private static String clean(String s) {
        return s.replaceAll("(?i)\\s*[-\u2013]\\s*(remaster|live|mono|stereo|single|radio|version|edit|bonus|deluxe).*$", "")
                .replaceAll("\\s*[(\\[].*?[)\\]]", "").trim();
    }

    private static String q(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static String body(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("User-Agent", "SteezClient/0.5 (Minecraft mod)").GET().build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        return res.statusCode() == 200 ? res.body() : null;
    }

    private static String synced(JsonObject o) {
        if (o == null || !o.has("syncedLyrics")) return null;
        JsonElement e = o.get("syncedLyrics");
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    private static String get(String artist, String title) throws Exception {
        String b = body("https://lrclib.net/api/get?artist_name=" + q(clean(artist)) + "&track_name=" + q(clean(title)));
        if (b == null) return null;
        JsonElement e = JsonParser.parseString(b);
        return e.isJsonObject() ? synced(e.getAsJsonObject()) : null;
    }

    private static String search(String artist, String title) throws Exception {
        String b = body("https://lrclib.net/api/search?q=" + q((clean(artist) + " " + clean(title)).trim()));
        if (b == null) return null;
        JsonElement e = JsonParser.parseString(b);
        if (!e.isJsonArray()) return null;
        JsonArray arr = e.getAsJsonArray();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            String s = synced(el.getAsJsonObject());
            if (s != null && !s.isBlank()) return s;
        }
        return null;
    }

    static List<Line> parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\\R")) {
            Matcher m = TS.matcher(raw);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long min = Long.parseLong(m.group(1)), sec = Long.parseLong(m.group(2));
                String frac = m.group(3);
                long ms = 0;
                if (frac != null) {
                    ms = Long.parseLong(frac);
                    ms = frac.length() == 1 ? ms * 100 : frac.length() == 2 ? ms * 10 : ms;
                }
                times.add(min * 60000 + sec * 1000 + ms);
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = raw.substring(end).trim();
            for (long t : times) out.add(new Line(t, text));
        }
        out.sort((a, b) -> Long.compare(a.ms, b.ms));
        return out;
    }

    /** Az adott időponthoz tartozó sor indexe (-1, ha még az első sor előtt vagyunk). */
    public static int indexAt(long ms) {
        List<Line> l = lines;
        int lo = 0, hi = l.size() - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (l.get(mid).ms <= ms) { ans = mid; lo = mid + 1; } else hi = mid - 1;
        }
        return ans;
    }
}
