package com.norynex.invisreveal.fix;

import com.norynex.invisreveal.InvisConfig;
import com.norynex.invisreveal.Theme;

/**
 * Laufzeit-Farbschema. Alle Farbkonstanten der Menüs laufen über {@link #map(int)},
 * dadurch kann der Stil ohne Neustart gewechselt werden.
 */
public final class Palette {
    public static final String[] STYLES = {"Graphit", "Mitternacht", "OLED", "Klassisch"};
    public static final String[] STYLE_INFO = {
        "Neutrales Dunkelgrau, ruhig und klar",
        "Tiefes Blau-Schwarz",
        "Echtes Schwarz, maximaler Kontrast",
        "Original-Look der alten Versionen"
    };
    private static final String KEY = "nrxnStyle";
    private static int style = -1;

    private Palette() {}

    public static int style() {
        if (style < 0) {
            try { style = clamp(InvisConfig.num(KEY, 0)); } catch (Throwable t) { style = 0; }
        }
        return style;
    }

    public static void setStyle(int s) {
        style = clamp(s);
        try { InvisConfig.setNum(KEY, style); InvisConfig.save(); } catch (Throwable ignored) {}
    }

    private static int clamp(int s) { return Math.max(0, Math.min(STYLES.length - 1, s)); }

    // ---- Original-Farben der alten Version (Lila-Look) ----
    private static boolean isAccent(int rgb) { return rgb == 0xE26FE8; }
    private static boolean isAccentLight(int rgb) { return rgb == 0xEC8AF1; }
    private static boolean isAccentPale(int rgb) { return rgb == 0xF8D4FA; }
    private static boolean isAccent2(int rgb) { return rgb == 0xA855F7; }
    private static boolean isAccentDark(int rgb) { return rgb == 0x2E1636; }

    /** Soll eine Konstante beim Laden umgeleitet werden? (wird vom Mixin-Plugin genutzt) */
    public static boolean isColorConstant(int c) {
        int a = c >>> 24;
        if (a < 0x30) return false;
        int rgb = c & 0xFFFFFF;
        if (isAccent(rgb) || isAccentLight(rgb) || isAccentPale(rgb) || isAccent2(rgb) || isAccentDark(rgb)) return true;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        return mx - mn <= 60 && !(r == g && g == b);
    }

    public static int map(int c) {
        int s = style();
        if (s == 3) return c; // Klassisch
        int a = c >>> 24, rgb = c & 0xFFFFFF;
        try {
            if (isAccent(rgb)) return withAlpha(Theme.accent(), a);
            if (isAccent2(rgb)) return withAlpha(Theme.accent2(), a);
            if (isAccentLight(rgb)) return withAlpha(mix(Theme.accent(), 0xFFFFFF, 0.22f), a);
            if (isAccentPale(rgb)) return withAlpha(mix(Theme.accent(), 0xFFFFFF, 0.75f), a);
            if (isAccentDark(rgb)) return withAlpha(mix(neutral(0x15, s), Theme.accent(), 0.22f), a);
        } catch (Throwable ignored) {
            return c;
        }
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        if (r == g && g == b) return c;
        int y = Math.round(0.299f * r + 0.587f * g + 0.114f * b);
        return (a << 24) | neutral(y, s);
    }

    /** Neutrale Farbe gleicher Helligkeit im aktuellen Stil. */
    private static int neutral(int y, int s) {
        int r, g, b;
        switch (s) {
            case 1 -> { // Mitternacht
                r = Math.round(y * 0.80f);
                g = Math.round(y * 0.90f);
                b = Math.round(y * 1.12f + 8);
            }
            case 2 -> { // OLED
                if (y < 64) { int v = Math.round(y * 0.38f); r = v; g = v; b = v; }
                else { r = y; g = y; b = y; }
            }
            default -> { // Graphit
                r = y - 2; g = y; b = y + 4;
            }
        }
        return (cl(r) << 16) | (cl(g) << 8) | cl(b);
    }

    private static int cl(int v) { return Math.max(0, Math.min(255, v)); }

    private static int withAlpha(int argb, int a) { return (a << 24) | (argb & 0xFFFFFF); }

    public static int mix(int c1, int c2, float t) {
        int r = Math.round((c1 >> 16 & 255) * (1 - t) + (c2 >> 16 & 255) * t);
        int g = Math.round((c1 >> 8 & 255) * (1 - t) + (c2 >> 8 & 255) * t);
        int b = Math.round((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    // ---- Rollen für die neuen Bildschirme ----
    public static int scrim()  { return map(0xE60D0A12); }
    public static int panel()  { return map(0xFF15111C); }
    public static int card()   { return map(0xFF1C1724); }
    public static int hover()  { return map(0xFF251E2F); }
    public static int border() { return map(0xFF2C2437); }
    public static int text()   { return map(0xFFF1EBF6); }
    public static int muted()  { return map(0xFF9C92A9); }
    public static int dim()    { return map(0xFF675D74); }
    public static int accent() { try { return 0xFF000000 | (Theme.accent() & 0xFFFFFF); } catch (Throwable t) { return 0xFF4C8DFF; } }
    public static int accentHover() { return 0xFF000000 | mix(accent(), 0xFFFFFF, 0.18f); }

    /** Vorschaufarben eines Stils (Hintergrund, Karte, Rand) ohne ihn zu aktivieren. */
    public static int[] preview(int s) {
        int old = style;
        style = s;
        int[] out = {panel(), card(), border(), text()};
        style = old;
        return out;
    }
}
