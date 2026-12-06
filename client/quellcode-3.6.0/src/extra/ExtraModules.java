package com.norynex.invisreveal.extra;

import com.norynex.invisreveal.Modules;

import java.util.ArrayList;
import java.util.List;

/** Die neuen Module, wie sie im Norynex-Menü erscheinen. */
public final class ExtraModules {
    private ExtraModules() {}

    static boolean infoOn() { return X.flag("xInfoHud", false); }
    static boolean armorOn() { return X.flag("xArmorHud", false); }
    static boolean keysOn() { return X.flag("xKeys", false); }
    static boolean warnOn() { return X.flag("xWarn", true); }

    private static List<Modules.Mod> cache;

    public static List<Modules.Mod> all() {
        if (cache != null) return cache;
        List<Modules.Mod> l = new ArrayList<>();

        l.add(mod("infohud", "☰", "Info-HUD", "FPS, Ping, Koordinaten, Richtung", "HUD", "xInfoHud", false, List.of(
            tog("FPS", "xInfoFps", true),
            tog("Ping", "xInfoPing", true),
            tog("Koordinaten", "xInfoXyz", true),
            tog("Richtung", "xInfoDir", true),
            tog("Uhrzeit", "xInfoClock", false),
            pos("xInfoPos", 0),
            size("xInfoScale"))));

        l.add(mod("armorhud", "⛨", "Rüstungs-HUD", "Rüstung, Haltbarkeit und Totems", "HUD", "xArmorHud", false, List.of(
            new Modules.Choice("Anzeige", new String[]{"Haltbarkeit", "Prozent"}, () -> X.num("xArmorMode", 0), v -> X.set("xArmorMode", v)),
            tog("Hand-Items zeigen", "xArmorHand", true),
            tog("Totems zählen", "xArmorTotem", true),
            pos("xArmorPos", 1),
            size("xArmorScale"))));

        l.add(mod("keystrokes", "⌨", "Tastenanzeige", "WASD, Maus mit CPS, Leertaste", "HUD", "xKeys", false, List.of(
            tog("Maustasten + CPS", "xKeysMouse", true),
            tog("Leertaste", "xKeysSpace", true),
            pos("xKeysPos", 5),
            size("xKeysScale"))));

        l.add(mod("durawarn", "⚠", "Haltbarkeits-Warnung", "Warnt, bevor Rüstung oder Werkzeug kaputtgeht", "Utility", "xWarn", true, List.of(
            new Modules.Slider("Warnen ab", 5, 50, () -> X.num("xWarnPct", 15), v -> X.set("xWarnPct", v), " %"),
            tog("Ton abspielen", "xWarnSound", true))));

        cache = List.copyOf(l);
        return cache;
    }

    private static Modules.Mod mod(String id, String icon, String name, String desc, String cat, String key, boolean def, List<Modules.Setting> settings) {
        return new Modules.Mod(id, icon, name, desc, cat, () -> X.flag(key, def), () -> X.toggle(key, def), settings, false);
    }

    private static Modules.Setting tog(String label, String key, boolean def) {
        return new Modules.Toggle(label, () -> X.flag(key, def), v -> X.set(key, v));
    }

    private static Modules.Setting pos(String key, int def) {
        return new Modules.Choice("Position", X.POS, () -> X.num(key, def), v -> X.set(key, v));
    }

    private static Modules.Setting size(String key) {
        return new Modules.Slider("Größe", 50, 150, () -> X.num(key, 100), v -> X.set(key, v), " %");
    }
}
