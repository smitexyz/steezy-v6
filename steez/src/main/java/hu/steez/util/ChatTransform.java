package hu.steez.util;

import hu.steez.module.ModuleManager;
import hu.steez.module.SteezModule;
import hu.steez.net.SteezUsers;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chat: Steez-logó a név mellett, időbélyeg, említés kiemelése / értesítés. */
public final class ChatTransform {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private ChatTransform() {}

    private static boolean on(SteezModule m) { return m != null && m.enabled; }

    public static Text apply(Text msg) {
        if (msg == null) return null;
        boolean logo = true /* a logó mindig látszik a chaten is */, ts = on(ModuleManager.chatTime);
        boolean hl = on(ModuleManager.mentionHl), notify = on(ModuleManager.mentionNotify);
        if (!logo && !ts && !hl && !notify) return msg;
        String full = msg.getString();
        if (full.isEmpty() || full.indexOf('\uE000') >= 0 || full.contains("[SC]")) return msg;
        MinecraftClient mc = MinecraftClient.getInstance();
        String me = mc.player == null ? "" : mc.player.getName().getString();

        // 1) hol szúrjuk be a logót: az első ismert Steez-név a sor elején (feladó)
        int logoPos = -1;
        if (logo) {
            Matcher m = TOKEN.matcher(full.length() > 60 ? full.substring(0, 60) : full);
            while (m.find()) {
                if (SteezUsers.isSteezName(m.group()) || m.group().equals(me)) { logoPos = m.start(); break; }
            }
        }

        // 2) említések (a feladó neve nem számít)
        boolean[] ment = new boolean[full.length()];
        boolean mentioned = false;
        if (!me.isEmpty() && (hl || notify)) {
            String lower = full.toLowerCase(Locale.ROOT), lme = me.toLowerCase(Locale.ROOT);
            int from = 0, first = lower.indexOf(lme);
            if (first >= 0 && first < 24) from = first + lme.length();
            int i;
            while ((i = lower.indexOf(lme, from)) >= 0) {
                for (int k = i; k < i + lme.length() && k < ment.length; k++) ment[k] = true;
                mentioned = true;
                from = i + lme.length();
            }
        }
        if (logoPos < 0 && !mentioned && !ts) return msg;
        if (mentioned && notify) Notifier.pushText("You were mentioned in chat", true);
        if (logoPos < 0 && !ts && !(mentioned && hl)) return msg;

        MutableText out = Text.empty();
        if (ts) {
            String t = LocalTime.now().format(DateTimeFormatter.ofPattern(
                    (ModuleManager.chatTime.getBool("24 Hour") ? "HH:mm" : "hh:mm") + (ModuleManager.chatTime.getBool("Seconds") ? ":ss" : ""), Locale.ENGLISH));
            out.append(Text.literal("[" + t + "] ").setStyle(Style.EMPTY.withColor(0x8A8AA0)));
        }
        final int lp = logoPos;
        final boolean doHl = hl;
        final int[] off = {0};
        msg.visit((style, str) -> {
            StringBuilder run = new StringBuilder();
            boolean runMention = false;
            for (int i = 0; i < str.length(); i++) {
                int gi = off[0] + i;
                if (gi == lp) {
                    flush(out, run, style, runMention && doHl);
                    out.append(R.badgeText());
                    out.append(Text.literal(" "));
                }
                boolean mm = gi < ment.length && ment[gi];
                if (mm != runMention) { flush(out, run, style, runMention && doHl); runMention = mm; }
                run.append(str.charAt(i));
            }
            flush(out, run, style, runMention && doHl);
            off[0] += str.length();
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    private static void flush(MutableText out, StringBuilder run, Style style, boolean mention) {
        if (run.length() == 0) return;
        Style st = mention ? style.withColor(0xFFD700) : style;
        out.append(Text.literal(run.toString()).setStyle(st));
        run.setLength(0);
    }
}
