package com.norynex.invisreveal.extra;

import com.norynex.invisreveal.InvisConfig;

/** Einstellungen der neuen Module (gespeichert in der normalen Client-Config). */
final class X {
    private X() {}
    static boolean flag(String k, boolean d) { try { return InvisConfig.flag(k, d); } catch (Throwable t) { return d; } }
    static int num(String k, int d) { try { return InvisConfig.num(k, d); } catch (Throwable t) { return d; } }
    static void set(String k, boolean v) { try { InvisConfig.setFlag(k, v); InvisConfig.save(); } catch (Throwable ignored) {} }
    static void set(String k, int v) { try { InvisConfig.setNum(k, v); InvisConfig.save(); } catch (Throwable ignored) {} }
    static void toggle(String k, boolean d) { set(k, !flag(k, d)); }

    static final String[] POS = {"Oben links", "Oben rechts", "Links Mitte", "Rechts Mitte", "Unten links", "Unten rechts"};
}
