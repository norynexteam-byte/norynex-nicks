package com.norynex.invisreveal.onboard;

/** Führt etwas nach dem nächsten Tick aus (z. B. nachdem sich der Chat geschlossen hat). */
public final class Later {
    private static volatile Runnable next;
    private static int wait;

    private Later() {}

    public static void run(Runnable r) {
        next = r;
        wait = 2;
    }

    public static void tick() {
        Runnable r = next;
        if (r == null) return;
        if (--wait > 0) return;
        next = null;
        try { r.run(); } catch (Throwable t) { System.err.println("[NRXN] " + t); }
    }
}
