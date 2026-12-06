package com.norynex.invisreveal.fix;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sichere Gegner-Erkennung für RTP-Invsee.
 * Ein Name zählt nur, wenn der Spieler wirklich online ist (Tab-Liste).
 */
public final class RtpLogic {
    private static final Pattern TOKEN = Pattern.compile("\\.?[A-Za-z0-9_]{2,16}");
    private static final long SAME_OPPONENT_MS = 30_000;
    private static final long PENDING_MS = 6_000;

    private static String lastName;
    private static long lastAt;

    private static List<String> pending = List.of();
    private static long pendingAt;

    private RtpLogic() {}

    /** Ist die Zeile eine echte „Gegner gefunden“-Meldung vom Server? */
    public static boolean isFoundLine(String msg) {
        if (msg == null) return false;
        String s = msg.trim();
        if (s.startsWith("NRXN") || s.startsWith("[NRXN") || s.startsWith("[SBC")) return false; // eigene Ausgaben
        String low = s.toLowerCase(Locale.ROOT);
        return low.contains("gegner") && low.contains("gefunden")
            && !low.contains("nicht gefunden") && !low.contains("kein gegner");
    }

    /** Mögliche Namen: erst die Wörter nach „gefunden“, dann der Rest der Zeile. */
    public static List<String> candidates(String msg) {
        List<String> out = new ArrayList<>();
        String low = msg.toLowerCase(Locale.ROOT);
        int i = low.indexOf("gefunden");
        String after = i >= 0 ? msg.substring(i + "gefunden".length()) : msg;
        String before = i >= 0 ? msg.substring(0, i) : "";
        for (String part : new String[]{after, before}) {
            Matcher m = TOKEN.matcher(part);
            while (m.find()) {
                String t = m.group();
                if (!out.contains(t)) out.add(t);
            }
        }
        return out;
    }

    /**
     * Liefert den echten Namen (wie in der Tab-Liste) oder null.
     * @param online Funktion: Name -> echter Name, oder null wenn nicht online
     */
    public static String resolve(String msg, String ownName, Function<String, String> online, long now) {
        if (!isFoundLine(msg)) return null;
        List<String> cand = candidates(msg);
        String hit = firstOnline(cand, ownName, online);
        if (hit == null) {
            // Gegner evtl. noch nicht auf diesem Server: ein paar Sekunden weiter prüfen
            pending = cand;
            pendingAt = now;
            return null;
        }
        return accept(hit, now);
    }

    /** Für den Tick: prüft, ob ein gemerkter Gegner inzwischen online ist. */
    public static String pollPending(String ownName, Function<String, String> online, long now) {
        if (pending.isEmpty()) return null;
        if (now - pendingAt > PENDING_MS) { pending = List.of(); return null; }
        String hit = firstOnline(pending, ownName, online);
        if (hit == null) return null;
        pending = List.of();
        return accept(hit, now);
    }

    private static String firstOnline(Collection<String> cand, String ownName, Function<String, String> online) {
        for (String c : cand) {
            if (ownName != null && c.equalsIgnoreCase(ownName)) continue;
            String real = online.apply(c);
            if (real != null && (ownName == null || !real.equalsIgnoreCase(ownName))) return real;
        }
        return null;
    }

    private static String accept(String name, long now) {
        if (name.equalsIgnoreCase(lastName) && now - lastAt < SAME_OPPONENT_MS) return null; // schon geprüft
        lastName = name;
        lastAt = now;
        return name;
    }

    public static void resetForTests() {
        lastName = null; lastAt = 0; pending = List.of(); pendingAt = 0;
    }
}
