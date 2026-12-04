package com.norynex.invisreveal;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Kisten-Viewer: Kiste, Doppelkiste, Shulker-Kiste oder Fass anschauen -> Inhalt in der Ecke,
 * ohne dass ein Fenster aufgeht. Funktioniert wie der Inventory Viewer: kurz anvisieren, der
 * Client oeffnet den Block unsichtbar, merkt sich den Inhalt und schliesst ihn sofort wieder.
 *
 * Alles, was die restliche Mod nicht schon benutzt, wird per Reflection gesucht. Fehlt etwas in
 * dieser Minecraft-Version, schaltet sich nur dieses Modul ab.
 */
public final class ChestViewer {
    public static final String ID = "chestviewer";
    static final String CFG_SHULKER = "chestviewerShulker";
    static final String CFG_BARREL = "chestviewerBarrel";
    static final String CFG_CORNER = "chestviewerCorner";
    static final String CFG_DELAY = "chestviewerDelay";
    static final String CFG_REFRESH = "chestviewerRefresh";

    static final long PENDING_TIMEOUT = 2500L;
    static final long BLOCK_TIME = 60_000L;
    static final long SEND_GAP = 800L;

    record Snap(List<ItemStack> items, String title, long at) {}

    static final Map<Object, Snap> snaps = new HashMap<>();
    static final Map<Object, Long> blocked = new HashMap<>();

    static Object levelRef;
    static Object aimPos;
    static Object aimHit;
    static String aimKind;
    static long aimSince;

    static Object pendingPos;
    static long pendingAt;
    static long lastSend;

    static boolean captured;
    static AbstractContainerMenu capturedMenu;
    static String capturedTitle;
    static int captureTicks;

    static int errors;
    static boolean broken;
    static String brokenWhy;

    private ChestViewer() {}

    // ---------------------------------------------------------------- Einstellungen

    public static boolean enabled() { return InvisConfig.flag(ID, true); }
    static boolean shulker() { return InvisConfig.flag(CFG_SHULKER, true); }
    static boolean barrel() { return InvisConfig.flag(CFG_BARREL, true); }
    static int delay() { return Math.max(0, InvisConfig.num(CFG_DELAY, 250)); }
    static int refresh() { return Math.max(2, InvisConfig.num(CFG_REFRESH, 10)); }
    static int corner() {
        return Math.max(0, Math.min(InvViewer.CORNERS.length - 1, InvisConfig.num(CFG_CORNER, 0)));
    }

    static void addModule(List<Modules.Mod> mods) {
        for (Modules.Mod m : mods) if (ID.equals(m.id())) return;

        List<Modules.Setting> s = new ArrayList<>();
        s.add(new Modules.Toggle("Aktiviert", ChestViewer::enabled, v -> InvisConfig.setFlag(ID, v)));
        s.add(new Modules.Toggle("Shulker-Kisten", ChestViewer::shulker, v -> InvisConfig.setFlag(CFG_SHULKER, v)));
        s.add(new Modules.Toggle("Fässer", ChestViewer::barrel, v -> InvisConfig.setFlag(CFG_BARREL, v)));
        s.add(new Modules.Choice("Ecke", InvViewer.CORNERS, ChestViewer::corner, v -> InvisConfig.setNum(CFG_CORNER, v)));
        s.add(new Modules.Slider("Anvisieren bis zum Laden", 0, 1500, ChestViewer::delay, v -> InvisConfig.setNum(CFG_DELAY, v), " ms"));
        s.add(new Modules.Slider("Neu laden nach", 2, 120, ChestViewer::refresh, v -> InvisConfig.setNum(CFG_REFRESH, v), " s"));
        s.add(new Modules.Info("Status", ChestViewer::status));

        Modules.Mod mod = new Modules.Mod(ID, "▦", "Kisten-Viewer",
                "Kiste/Shulker anschauen: Inhalt in der Ecke, ohne Fenster (auch Doppelkisten)",
                "HugoSMP", ChestViewer::enabled, () -> InvisConfig.setFlag(ID, !enabled()), s, false);

        int at = -1;
        for (int i = 0; i < mods.size(); i++) {
            if (InvViewer.ID.equals(mods.get(i).id())) { at = i + 1; break; }
        }
        if (at < 0) {
            for (int i = 0; i < mods.size(); i++) if ("HugoSMP".equals(mods.get(i).cat())) at = i + 1;
        }
        if (at < 0 || at > mods.size()) mods.add(mod); else mods.add(at, mod);
    }

    static String status() {
        if (broken) return "nicht verfügbar" + (brokenWhy == null ? "" : " (" + brokenWhy + ")");
        if (!enabled()) return "aus";
        if (pendingPos != null) return "lädt…";
        return snaps.isEmpty() ? "bereit" : snaps.size() + " gemerkt";
    }

    // ---------------------------------------------------------------- Tick

    public static void tick(Minecraft mc) {
        if (broken) return;
        try {
            tick0(mc);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static void tick0(Minecraft mc) throws Exception {
        if (mc == null || mc.player == null || mc.level == null) {
            reset();
            levelRef = null;
            return;
        }
        if (mc.level != levelRef) {
            levelRef = mc.level;
            snaps.clear();
            blocked.clear();
            reset();
        }
        long now = System.currentTimeMillis();

        if (captured) {
            captureTicks++;
            AbstractContainerMenu menu = mc.player.containerMenu;
            if (menu != capturedMenu) {
                // Server hat das Fenster selbst geschlossen oder ein anderes geoeffnet.
                captured = false;
                capturedMenu = null;
                pendingPos = null;
                return;
            }
            // Der Inhalt kommt meist direkt nach dem Fenster-Paket; leere Kisten nach ein paar Ticks speichern.
            if (hasItems(menu) || captureTicks >= 4) {
                store(mc, menu, now);
                finish(mc);
            }
            return;
        }

        if (pendingPos != null && now - pendingAt > PENDING_TIMEOUT) {
            // Kein Fenster bekommen (z. B. kein Zugriff, Shulker blockiert) -> eine Minute in Ruhe lassen.
            blocked.put(pendingPos, now + BLOCK_TIME);
            pendingPos = null;
        }

        if (!enabled()) {
            aimPos = null;
            aimHit = null;
            return;
        }

        Object hit = field(mc, "hitResult");
        Object pos = null;
        String kind = null;
        if (hit != null && "BLOCK".equals(String.valueOf(call(hit, "getType")))) {
            pos = call(hit, "getBlockPos");
            if (pos != null) kind = kind(call1(mc.level, "getBlockEntity", pos));
        }
        if (kind == null) {
            aimPos = null;
            aimHit = null;
            aimKind = null;
            return;
        }
        if (!pos.equals(aimPos)) {
            aimPos = pos;
            aimSince = now;
        }
        aimHit = hit;
        aimKind = kind;
        maybeRequest(mc, now);
    }

    static String kind(Object be) {
        if (be == null) return null;
        for (Class<?> c = be.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            String n = c.getSimpleName();
            if (n.equals("ChestBlockEntity")) return "chest";
            if (n.equals("ShulkerBoxBlockEntity")) return shulker() ? "shulker" : null;
            if (n.equals("BarrelBlockEntity")) return barrel() ? "barrel" : null;
            if (n.equals("EnderChestBlockEntity")) return null;
        }
        return null;
    }

    static void maybeRequest(Minecraft mc, long now) throws Exception {
        if (pendingPos != null || captured) return;
        if (InvViewer.pending != null || InvViewer.captured) return;
        if (Ui.current() != null) return;
        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu == null || menu.containerId != 0) return;
        if (now - aimSince < delay() || now - lastSend < SEND_GAP) return;
        Long until = blocked.get(aimPos);
        if (until != null && until > now) return;
        Snap snap = snaps.get(aimPos);
        if (snap != null && now - snap.at() < refresh() * 1000L) return;
        // Beim Schleichen wuerde ein Rechtsklick einen Block auf die Kiste setzen -> dann nichts tun.
        if (!Boolean.FALSE.equals(call(mc.player, "isShiftKeyDown"))) return;
        if (mc.gameMode == null || aimHit == null) return;

        pendingPos = aimPos;
        pendingAt = now;
        lastSend = now;
        use(mc, aimHit);
    }

    private static Method useMethod;

    static void use(Minecraft mc, Object hit) throws Exception {
        if (useMethod == null) {
            for (Method m : mc.gameMode.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("useItemOn") && p.length == 3 && p[1].isEnum()
                        && p[0].isInstance(mc.player) && p[2].isInstance(hit)) {
                    useMethod = m;
                    break;
                }
            }
            if (useMethod == null) throw new NoSuchMethodException("useItemOn");
        }
        Object hand = enumConst(useMethod.getParameterTypes()[1], "MAIN_HAND");
        useMethod.invoke(mc.gameMode, mc.player, hand, hit);
    }

    // ---------------------------------------------------------------- Fenster abfangen

    public static boolean swallow(Screen screen) {
        if (broken || screen == null || pendingPos == null || captured) return false;
        try {
            if (System.currentTimeMillis() - pendingAt > PENDING_TIMEOUT) return false;
            if (!(screen instanceof AbstractContainerScreen)) return false;
            Minecraft mc = Ui.mc();
            if (mc == null || mc.player == null) return false;
            captured = true;
            capturedMenu = mc.player.containerMenu;
            captureTicks = 0;
            capturedTitle = null;
            try {
                capturedTitle = ((AbstractContainerScreen) screen).getTitle().getString();
            } catch (Throwable ignored) {
            }
            return true;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    static boolean hasItems(AbstractContainerMenu menu) {
        if (menu == null) return false;
        for (Slot s : menu.slots) {
            if (s.container instanceof Inventory) continue;
            ItemStack st = s.getItem();
            if (st != null && !st.isEmpty()) return true;
        }
        return false;
    }

    static void store(Minecraft mc, AbstractContainerMenu menu, long now) {
        if (menu == null || pendingPos == null) return;
        List<ItemStack> items = new ArrayList<>();
        for (Slot s : menu.slots) {
            if (s.container instanceof Inventory) continue;
            ItemStack st = s.getItem();
            items.add(st == null || st.isEmpty() ? ItemStack.EMPTY : st.copy());
        }
        int n = Math.min(54, items.size() / 9 * 9);
        if (n <= 0) return;
        Snap snap = new Snap(new ArrayList<>(items.subList(0, n)), capturedTitle, now);
        if (snaps.size() > 600) snaps.clear();
        snaps.put(pendingPos, snap);
        if (n == 54) {
            // Doppelkiste: gleicher Inhalt auch fuer die andere Haelfte merken.
            Object other = partner(mc, pendingPos);
            if (other != null) snaps.put(other, snap);
        }
        blocked.remove(pendingPos);
    }

    static Object partner(Minecraft mc, Object pos) {
        try {
            Object state = call1(mc.level, "getBlockState", pos);
            Object block = state == null ? null : call(state, "getBlock");
            if (block == null) return null;
            for (Class<?> c = block.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                if (!c.getSimpleName().equals("ChestBlock")) continue;
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals("getConnectedDirection") && Modifier.isStatic(m.getModifiers())
                            && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(state)) {
                        m.setAccessible(true);
                        Object dir = m.invoke(null, state);
                        return dir == null ? null : call1(pos, "relative", dir);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    static void finish(Minecraft mc) {
        captured = false;
        capturedMenu = null;
        pendingPos = null;
        if (mc == null || mc.player == null) return;
        try {
            Screen cur = Ui.current();
            mc.player.closeContainer();
            if (cur != null) Ui.open(cur);
        } catch (Throwable t) {
            fail(t);
        }
    }

    static void reset() {
        aimPos = null;
        aimHit = null;
        aimKind = null;
        pendingPos = null;
        captured = false;
        capturedMenu = null;
    }

    // ---------------------------------------------------------------- Anzeige

    public static void draw(GuiGraphicsExtractor g) {
        if (broken || aimPos == null || !enabled()) return;
        try {
            Minecraft mc = Ui.mc();
            if (mc == null || mc.player == null || Ui.current() != null) return;
            Font font = mc.font;
            Snap snap = snaps.get(aimPos);
            int rows = snap == null ? 0 : snap.items().size() / 9;
            int w = 170;
            int h = 19 + (rows > 0 ? rows * 18 + 6 : 14);
            int sw = g.guiWidth();
            int sh = g.guiHeight();
            int c = corner();
            int x = c == 0 ? 6 : sw - w - 6;
            int y = c == 2 ? sh - h - 40 : 6;

            Theme.round(g, x, y, w, h, -435024360);
            Theme.gradient(g, x + 4, y + 15, w - 8, 1, Theme.accent2(), Theme.accent());
            Theme.text(g, font, "▦", x + 5, y + 4, Theme.accent());
            String title = snap != null && snap.title() != null && !snap.title().isBlank() ? snap.title() : defaultTitle();
            Theme.text(g, font, Theme.fit(font, title, w - 60), x + 16, y + 4, -922634);

            long now = System.currentTimeMillis();
            String right = aimPos.equals(pendingPos) ? "⟳" : snap != null ? ((now - snap.at()) / 1000L) + "s" : "";
            Theme.text(g, font, right, x + w - 6 - Theme.width(font, right), y + 4, -10003084);

            int top = y + 19;
            if (rows > 0) {
                for (int i = 0; i < rows * 9; i++) {
                    int sx = x + 4 + (i % 9) * 18;
                    int sy = top + (i / 9) * 18;
                    slot(g, sx, sy);
                    item(g, font, snap.items().get(i), sx + 1, sy + 1);
                }
            } else {
                Long until = blocked.get(aimPos);
                String msg = until != null && until > now ? "Kein Zugriff" : "Inhalt wird geladen…";
                Theme.text(g, font, msg, x + 6, top + 1, -6516055);
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    static String defaultTitle() {
        if ("shulker".equals(aimKind)) return "Shulker-Kiste";
        if ("barrel".equals(aimKind)) return "Fass";
        return "Kiste";
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 1073741824);
        g.fill(x + 1, y + 1, x + 17, y + 17, 352321535);
    }

    private static void item(GuiGraphicsExtractor g, Font font, ItemStack st, int x, int y) {
        if (st == null || st.isEmpty()) return;
        g.item(st, x, y);
        g.itemDecorations(font, st, x, y, null);
    }

    // ---------------------------------------------------------------- Reflection

    private static final Map<String, Method> methods = new HashMap<>();
    private static final Map<String, Field> fields = new HashMap<>();

    static Object call(Object o, String name) throws Exception {
        if (o == null) return null;
        String key = o.getClass().getName() + "#" + name;
        Method m = methods.get(key);
        if (m == null) {
            m = o.getClass().getMethod(name);
            m.setAccessible(true);
            methods.put(key, m);
        }
        return m.invoke(o);
    }

    static Object call1(Object o, String name, Object arg) throws Exception {
        if (o == null || arg == null) return null;
        String key = o.getClass().getName() + "#" + name + "(" + arg.getClass().getName() + ")";
        Method m = methods.get(key);
        if (m == null) {
            for (Method cand : o.getClass().getMethods()) {
                if (cand.getName().equals(name) && cand.getParameterCount() == 1
                        && cand.getParameterTypes()[0].isInstance(arg)) {
                    m = cand;
                    break;
                }
            }
            if (m == null) throw new NoSuchMethodException(name);
            m.setAccessible(true);
            methods.put(key, m);
        }
        return m.invoke(o, arg);
    }

    static Object field(Object o, String name) throws Exception {
        String key = o.getClass().getName() + "." + name;
        Field f = fields.get(key);
        if (f == null) {
            for (Class<?> c = o.getClass(); c != null && f == null; c = c.getSuperclass()) {
                try {
                    f = c.getDeclaredField(name);
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (f == null) throw new NoSuchFieldException(name);
            f.setAccessible(true);
            fields.put(key, f);
        }
        return f.get(o);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object enumConst(Class<?> type, String name) {
        return Enum.valueOf((Class) type, name);
    }

    static void fail(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        System.err.println("[Norynex] Kisten-Viewer: " + root);
        reset();
        if (++errors >= 5 || root instanceof NoSuchMethodException || root instanceof NoSuchFieldException
                || root instanceof LinkageError) {
            broken = true;
            brokenWhy = root.getClass().getSimpleName() + (root.getMessage() == null ? "" : ": " + root.getMessage());
            try {
                Ui.chat("§7Kisten-Viewer ist in dieser Version nicht verfügbar (" + brokenWhy + ").");
            } catch (Throwable ignored) {
            }
        }
    }
}
