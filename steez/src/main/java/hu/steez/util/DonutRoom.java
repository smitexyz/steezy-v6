package hu.steez.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "Donut Room": licit-szoba. Beállítható tárgy, minimum licit, érték (worth), lépcső, időzítő; mutatja, ki vezet. */
public final class DonutRoom {
    public static final class Bid {
        public final String name; public final long amount; public final long time;
        Bid(String name, long amount, long time) { this.name = name; this.amount = amount; this.time = time; }
    }

    public static final String[] ITEMS = {
            "netherite_ingot", "diamond", "emerald", "gold_ingot", "elytra", "totem_of_undying", "enchanted_golden_apple", "beacon",
            "netherite_sword", "netherite_pickaxe", "diamond_sword", "trident", "mace", "end_crystal", "ender_pearl", "shulker_box",
            "nether_star", "dragon_egg", "spawner", "netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots",
            "experience_bottle", "golden_apple", "obsidian", "anvil", "enchanted_book", "name_tag", "heart_of_the_sea"
    };

    public static boolean open = false;
    public static String itemId = "netherite_ingot";
    public static long minBid = 1000, worth = 0, increment = 1000;
    public static int minutes = 0;
    public static long endAt = 0;
    public static boolean chatDetect = false;
    public static final List<Bid> BIDS = new ArrayList<>();
    public static String message = "";

    private static final Pattern CHAT = Pattern.compile("(?i)(\\w{3,16})\\D{0,40}?(?:bids?|offers?|raised to|bid of)\\D{0,15}?(\\d[\\d,]*(?:\\.\\d+)?\\s?[kmb]?)");

    private DonutRoom() {}

    // ---------------------------------------------------------------- tárgy
    public static ItemStack stack() {
        Item it = Registries.ITEM.get(Identifier.of("minecraft", itemId));
        return new ItemStack(it);
    }

    public static void cycleItem(int dir) {
        int i = 0;
        for (int k = 0; k < ITEMS.length; k++) if (ITEMS[k].equals(itemId)) i = k;
        itemId = ITEMS[Math.floorMod(i + dir, ITEMS.length)];
    }

    public static void useHeldItem(MinecraftClient mc) {
        if (mc.player == null) return;
        ItemStack st = mc.player.getMainHandStack();
        if (st.isEmpty()) { message = "Hold an item first."; return; }
        itemId = Registries.ITEM.getId(st.getItem()).getPath();
        message = "Item set to " + st.getName().getString();
    }

    // ---------------------------------------------------------------- szoba
    public static void openRoom() {
        BIDS.clear();
        open = true;
        endAt = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0;
        message = "Room opened.";
    }

    public static void closeRoom() { open = false; message = "Room closed."; }

    public static boolean ended() { return open && minutes > 0 && endAt > 0 && System.currentTimeMillis() >= endAt; }

    public static String remaining() {
        if (endAt <= 0) return "-";
        long ms = Math.max(0, endAt - System.currentTimeMillis());
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    public static long highest() {
        long h = 0;
        for (Bid b : BIDS) h = Math.max(h, b.amount);
        return h;
    }

    public static String leaderName() {
        Bid best = null;
        for (Bid b : BIDS) if (best == null || b.amount > best.amount) best = b;
        return best == null ? "" : best.name;
    }

    public static long nextMin() { return Math.max(minBid, highest() == 0 ? minBid : highest() + increment); }

    /** Licit leadása; üzenetet ad vissza. */
    public static String placeBid(String name, long amount) {
        if (!open) return message = "Open the room first.";
        if (ended()) return message = "The room has ended.";
        if (name == null || name.isBlank()) return message = "Enter a bidder name.";
        if (amount < nextMin()) return message = "Bid too low. Next minimum: " + money(nextMin());
        BIDS.add(new Bid(name.trim(), amount, System.currentTimeMillis()));
        return message = name.trim() + " leads with " + money(amount);
    }

    /** Opcionális: csevegésből licit felismerése (pl. "Steve bid 5k"). */
    public static void onChat(String text) {
        if (!open || !chatDetect || text == null) return;
        Matcher m = CHAT.matcher(text);
        if (!m.find()) return;
        long amt = parseMoney(m.group(2));
        if (amt >= nextMin() && !ended()) BIDS.add(new Bid(m.group(1), amt, System.currentTimeMillis()));
    }

    // ---------------------------------------------------------------- pénz formázás
    public static String money(long v) {
        if (v >= 1_000_000_000L) return trim(v / 1_000_000_000.0) + "b";
        if (v >= 1_000_000L) return trim(v / 1_000_000.0) + "m";
        if (v >= 1_000L) return trim(v / 1_000.0) + "k";
        return String.valueOf(v);
    }

    private static String trim(double d) {
        String s = String.format(Locale.ROOT, "%.2f", d);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    public static long parseMoney(String in) {
        if (in == null) return 0;
        String s = in.trim().toLowerCase(Locale.ROOT).replace(",", "").replace(" ", "");
        if (s.isEmpty()) return 0;
        double mult = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') mult = 1e3; else if (last == 'm') mult = 1e6; else if (last == 'b') mult = 1e9;
        if (mult != 1) s = s.substring(0, s.length() - 1);
        try { return Math.max(0, (long) (Double.parseDouble(s) * mult)); } catch (NumberFormatException e) { return 0; }
    }

    // ---------------------------------------------------------------- mentés
    public static void save(Properties p) {
        p.setProperty("donut.open", String.valueOf(open));
        p.setProperty("donut.item", itemId);
        p.setProperty("donut.min", String.valueOf(minBid));
        p.setProperty("donut.worth", String.valueOf(worth));
        p.setProperty("donut.inc", String.valueOf(increment));
        p.setProperty("donut.minutes", String.valueOf(minutes));
        p.setProperty("donut.end", String.valueOf(endAt));
        p.setProperty("donut.chat", String.valueOf(chatDetect));
        StringBuilder b = new StringBuilder();
        for (Bid bid : BIDS) b.append(bid.name.replace(";", "").replace(":", "")).append(':').append(bid.amount).append(';');
        p.setProperty("donut.bids", b.toString());
    }

    public static void load(Properties p) {
        try {
            open = Boolean.parseBoolean(p.getProperty("donut.open", "false"));
            itemId = p.getProperty("donut.item", itemId);
            minBid = Long.parseLong(p.getProperty("donut.min", "1000"));
            worth = Long.parseLong(p.getProperty("donut.worth", "0"));
            increment = Long.parseLong(p.getProperty("donut.inc", "1000"));
            minutes = Integer.parseInt(p.getProperty("donut.minutes", "0"));
            endAt = Long.parseLong(p.getProperty("donut.end", "0"));
            chatDetect = Boolean.parseBoolean(p.getProperty("donut.chat", "false"));
            BIDS.clear();
            for (String part : p.getProperty("donut.bids", "").split(";")) {
                String[] kv = part.split(":");
                if (kv.length == 2) BIDS.add(new Bid(kv[0], Long.parseLong(kv[1]), 0));
            }
        } catch (Exception ignored) {
        }
    }
}
