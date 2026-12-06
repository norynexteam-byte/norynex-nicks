package com.norynex.invisreveal.fix;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gegner-Erkennung für RTP-Invsee.
 * 1. Spieler aus der Zeile ist in der Tab-Liste -> sofort.
 * 2. Sonst: bis zu 3 s auf ihn warten, danach genau EIN Versuch mit dem Namen aus „Gegner gefunden … Name“.
 * Füllwörter („Teleport“, „hat“, „in“ …) werden nie als Name benutzt.
 */
public final class RtpLogic {
    private static final Pattern TOKEN = Pattern.compile("\\.?[A-Za-z0-9_]{3,16}");
    private static final Set<String> STOP = Set.of(
        "gegner", "gefunden", "spieler", "teleport", "teleportiere", "teleportiert", "teleportieren", "wirst", "wird",
        "hat", "ist", "bist", "dein", "deinen", "deine", "der", "die", "das", "den", "dem", "mit", "auf", "von", "vom",
        "gegen", "und", "oder", "sekunden", "sekunde", "sek", "kampf", "runde", "startet", "start", "beginnt", "rtp",
        "rtpq", "queue", "warteschlange", "warte", "bitte", "jetzt", "nun", "noch", "fight", "found", "opponent",
        "name", "spielername", "match", "duel", "duell", "bedrock", "java", "arena", "welt", "world", "nrxn", "inventar", "achtung", "totems", "totem", "invsee");
    private static final long SAME_OPPONENT_MS = 30_000;
    private static final long WAIT_MS = 3_000;

    private static String lastName;
    private static long lastAt;

    private static List<String> pending = List.of();
    private static String pendingGuess;
    private static long pendingAt;

    private static long awaitingSince = -100_000;
    private static String debugLine;
    private static long debugAt;
    private static long lastDebugShown = -100_000;

    private RtpLogic() {}

    static boolean ownLine(String s) {
        String t = s.trim();
        return t.startsWith("NRXN") || t.startsWith("[NRXN") || t.startsWith("[SBC");
    }

    /** Zeile handelt von einem gefundenen Gegner? */
    public static boolean isFoundLine(String msg) {
        if (msg == null || ownLine(msg)) return false;
        String low = msg.toLowerCase(Locale.ROOT);
        if (!low.contains("gegner") && !low.contains("opponent")) return false;
        return !low.contains("nicht gefunden") && !low.contains("kein gegner") && !low.contains("keinen gegner")
            && !low.contains("suche") && !low.contains("sucht") && !low.contains("abgebrochen") && !low.contains("verlassen") && !low.contains("achtung");
    }

    private static final Pattern BRACKETS = Pattern.compile("\\[[^\\]]*\\]|\\([^)]*\\)|<[^>]*>|\\{[^}]*\\}");

    public static List<String> candidates(String msg) {
        List<String> out = new ArrayList<>();
        msg = BRACKETS.matcher(msg).replaceAll(" "); // Ränge wie [VIP] sind nie der Name
        String low = msg.toLowerCase(Locale.ROOT);
        int i = low.indexOf("gefunden");
        if (i < 0) i = low.indexOf("gegner");
        String after = i >= 0 ? msg.substring(i) : msg;
        String before = i >= 0 ? msg.substring(0, i) : "";
        for (String part : new String[]{after, before}) {
            Matcher m = TOKEN.matcher(part);
            while (m.find()) {
                String t = m.group();
                String bare = t.startsWith(".") ? t.substring(1) : t;
                if (STOP.contains(bare.toLowerCase(Locale.ROOT))) continue;
                if (bare.chars().allMatch(Character::isDigit)) continue;
                if (!out.contains(t)) out.add(t);
            }
        }
        return out;
    }

    public static String resolve(String msg, String ownName, Function<String, String> online, long now) {
        if (!isFoundLine(msg)) return null;
        List<String> cand = candidates(msg);
        cand.removeIf(c -> ownName != null && c.equalsIgnoreCase(ownName));
        String hit = firstOnline(cand, ownName, online);
        if (hit != null) return accept(hit, now);
        if (cand.isEmpty()) {
            awaitingSince = now; // Name kommt evtl. in der nächsten Zeile
            if (now - lastDebugShown > 30_000) { debugLine = msg.trim(); debugAt = now; }
            return null;
        }
        // Noch nicht in der Tab-Liste: kurz warten, danach ein Versuch mit dem ersten Namen
        pending = cand;
        pendingGuess = cand.get(0);
        pendingAt = now;
        return null;
    }

    /** Folgezeilen nach „Gegner gefunden!“ ohne Namen (z. B. „Name: Steve“). */
    public static void followUp(String msg, String ownName, Function<String, String> online, long now) {
        if (msg == null || ownLine(msg) || now - awaitingSince > WAIT_MS) return;
        String low = msg.toLowerCase(Locale.ROOT);
        if (low.contains("gegner") || low.contains("nicht gefunden")) return;
        List<String> cand = candidates(msg);
        cand.removeIf(c -> ownName != null && c.equalsIgnoreCase(ownName));
        if (cand.isEmpty()) return;
        awaitingSince = -100_000;
        debugLine = null;
        pending = cand;
        pendingGuess = cand.get(0);
        pendingAt = now;
    }

    /** Im Tick aufrufen. Liefert einen Namen, sobald er feststeht. */
    public static String pollPending(String ownName, Function<String, String> online, long now) {
        if (pending.isEmpty()) return null;
        String hit = firstOnline(pending, ownName, online);
        if (hit != null) { clearPending(); return accept(hit, now); }
        if (now - pendingAt >= WAIT_MS) {
            String guess = pendingGuess;
            clearPending();
            return guess == null ? null : accept(guess, now);
        }
        return null;
    }

    /** Für die Diagnose: Gegner-Zeile ohne erkennbaren Namen (einmalig abholen). */
    public static String takeDebugLine(long now) {
        String d = debugLine;
        if (d == null || now - debugAt > 5_000) { debugLine = null; return null; }
        debugLine = null;
        lastDebugShown = now;
        return d;
    }

    private static void clearPending() { pending = List.of(); pendingGuess = null; }

    private static String firstOnline(List<String> cand, String ownName, Function<String, String> online) {
        for (String c : cand) {
            String real = online.apply(c);
            if (real != null && (ownName == null || !real.equalsIgnoreCase(ownName))) return real;
        }
        return null;
    }

    private static String accept(String name, long now) {
        if (name.equalsIgnoreCase(lastName) && now - lastAt < SAME_OPPONENT_MS) return null;
        lastName = name;
        lastAt = now;
        return name;
    }

    public static void resetForTests() {
        lastName = null; lastAt = 0; clearPending(); pendingAt = 0; debugLine = null; lastDebugShown = -100_000; awaitingSince = -100_000;
    }
}
