package com.norynex.invisreveal.extra;

import com.norynex.invisreveal.fix.Palette;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Zeichnet Info-HUD, Rüstungs-HUD und Tastenanzeige. */
public final class ExtraHud {
    private static final int PAD = 4;
    private static final int[] offset = new int[6];

    private ExtraHud() {}

    public static void draw(GuiGraphicsExtractor g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        try { if (mc.getDebugOverlay().showDebugScreen()) return; } catch (Throwable ignored) {}
        java.util.Arrays.fill(offset, 0);
        try { if (ExtraModules.infoOn()) info(g, mc, p); } catch (Throwable ignored) {}
        try { if (ExtraModules.armorOn()) armor(g, mc, p); } catch (Throwable ignored) {}
        try { if (ExtraModules.keysOn()) keys(g, mc); } catch (Throwable ignored) {}
    }

    // ---------- Platzierung ----------
    private interface Body { void draw(GuiGraphicsExtractor g); }

    private static void place(GuiGraphicsExtractor g, int pos, int w, int h, int scalePct, Body body) {
        float s = Math.max(0.5f, Math.min(2f, scalePct / 100f));
        int sw = Math.round(w * s), sh = Math.round(h * s);
        int W = g.guiWidth(), H = g.guiHeight();
        int x = (pos % 2 == 0) ? PAD : W - sw - PAD;
        int y = switch (pos) {
            case 0, 1 -> PAD + offset[pos];
            case 2, 3 -> (H - sh) / 2 + offset[pos];
            default -> H - sh - PAD - offset[pos];
        };
        offset[pos] += sh + 3;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        body.draw(g);
        g.pose().popMatrix();
    }

    private static int bg() { return (0xB0 << 24) | (Palette.panel() & 0xFFFFFF); }

    // ---------- Info-HUD ----------
    private static void info(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p) {
        Font f = mc.font;
        List<String[]> rows = new ArrayList<>();
        if (X.flag("xInfoFps", true)) rows.add(new String[]{"FPS", String.valueOf(mc.getFps())});
        if (X.flag("xInfoPing", true)) rows.add(new String[]{"Ping", ping(mc, p) + " ms"});
        if (X.flag("xInfoXyz", true)) rows.add(new String[]{"XYZ", (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ())});
        if (X.flag("xInfoDir", true)) rows.add(new String[]{"Richtung", dir(p)});
        if (X.flag("xInfoClock", false)) { LocalTime t = LocalTime.now(); rows.add(new String[]{"Uhrzeit", String.format("%02d:%02d", t.getHour(), t.getMinute())}); }
        if (rows.isEmpty()) return;
        int lw = 0, vw = 0;
        for (String[] r : rows) { lw = Math.max(lw, f.width(r[0])); vw = Math.max(vw, f.width(r[1])); }
        int w = lw + vw + 16, h = rows.size() * 11 + 7;
        final int flw = lw;
        place(g, X.num("xInfoPos", 0), w, h, X.num("xInfoScale", 100), gg -> {
            gg.fill(0, 0, w, h, bg());
            gg.fill(0, 0, 2, h, Palette.accent());
            int y = 4;
            for (String[] r : rows) {
                gg.text(f, r[0], 6, y, Palette.muted(), false);
                gg.text(f, r[1], 6 + flw + 6, y, Palette.text(), false);
                y += 11;
            }
        });
    }

    private static int ping(Minecraft mc, LocalPlayer p) {
        try {
            PlayerInfo i = mc.getConnection().getPlayerInfo(p.getUUID());
            return i == null ? 0 : i.getLatency();
        } catch (Throwable t) { return 0; }
    }

    private static String dir(LocalPlayer p) {
        float yaw = ((p.getYRot() % 360) + 360) % 360;
        String[] n = {"Süd (+Z)", "Südwest", "West (-X)", "Nordwest", "Nord (-Z)", "Nordost", "Ost (+X)", "Südost"};
        return n[Math.round(yaw / 45f) & 7];
    }

    // ---------- Rüstungs-HUD ----------
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void armor(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p) {
        Font f = mc.font;
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot s : ARMOR) { ItemStack st = p.getItemBySlot(s); if (!st.isEmpty()) items.add(st); }
        if (X.flag("xArmorHand", true)) {
            if (!p.getMainHandItem().isEmpty()) items.add(p.getMainHandItem());
            if (!p.getOffhandItem().isEmpty()) items.add(p.getOffhandItem());
        }
        int totems = 0;
        if (X.flag("xArmorTotem", true)) {
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (!st.isEmpty() && st.getItem() == Items.TOTEM_OF_UNDYING) totems += st.getCount();
            }
        }
        if (items.isEmpty() && totems == 0) return;
        int rows = items.size() + (totems > 0 ? 1 : 0);
        int w = 62, h = rows * 18 + 4;
        final int tot = totems;
        boolean pct = X.num("xArmorMode", 0) == 1;
        place(g, X.num("xArmorPos", 1), w, h, X.num("xArmorScale", 100), gg -> {
            gg.fill(0, 0, w, h, bg());
            int y = 2;
            for (ItemStack st : items) {
                gg.item(st, 3, y + 1);
                String val; int col;
                if (st.isDamageableItem() && st.getMaxDamage() > 0) {
                    int left = st.getMaxDamage() - st.getDamageValue();
                    int pc = left * 100 / st.getMaxDamage();
                    val = pct ? pc + "%" : String.valueOf(left);
                    col = pc > 50 ? 0xFF4ADE80 : pc > 20 ? 0xFFFACC15 : 0xFFF2555A;
                } else {
                    val = "x" + st.getCount();
                    col = Palette.text();
                }
                gg.text(f, val, 23, y + 5, col, false);
                y += 18;
            }
            if (tot > 0) {
                gg.item(new ItemStack(Items.TOTEM_OF_UNDYING), 3, y + 1);
                gg.text(f, "x" + tot, 23, y + 5, Palette.text(), false);
            }
        });
    }

    // ---------- Tastenanzeige ----------
    private static void keys(GuiGraphicsExtractor g, Minecraft mc) {
        Font f = mc.font;
        var o = mc.options;
        int k = 18, gap = 2, w = k * 3 + gap * 2;
        boolean mouse = X.flag("xKeysMouse", true), space = X.flag("xKeysSpace", true);
        int h = k * 2 + gap + (mouse ? k + gap : 0) + (space ? 10 + gap : 0);
        place(g, X.num("xKeysPos", 5), w, h, X.num("xKeysScale", 100), gg -> {
            key(gg, f, o.keyUp, k + gap, 0, k, k);
            key(gg, f, o.keyLeft, 0, k + gap, k, k);
            key(gg, f, o.keyDown, k + gap, k + gap, k, k);
            key(gg, f, o.keyRight, (k + gap) * 2, k + gap, k, k);
            int y = (k + gap) * 2;
            if (mouse) {
                int mw = (w - gap) / 2;
                box(gg, f, o.keyAttack.isDown(), 0, y, mw, k, "LMB", Cps.get(true) + " CPS");
                box(gg, f, o.keyUse.isDown(), mw + gap, y, w - mw - gap, k, "RMB", Cps.get(false) + " CPS");
                y += k + gap;
            }
            if (space) {
                boolean dn = o.keyJump.isDown();
                gg.fill(0, y, w, y + 10, dn ? Palette.accent() : bg());
                gg.fill(w / 2 - 8, y + 4, w / 2 + 8, y + 5, dn ? 0xFFFFFFFF : Palette.muted());
            }
        });
    }

    private static void key(GuiGraphicsExtractor g, Font f, KeyMapping km, int x, int y, int w, int h) {
        String l = km.getTranslatedKeyMessage().getString();
        if (l.length() > 3) l = l.substring(0, 3);
        boolean dn = km.isDown();
        g.fill(x, y, x + w, y + h, dn ? Palette.accent() : bg());
        g.text(f, l, x + (w - f.width(l)) / 2, y + (h - 8) / 2, dn ? 0xFFFFFFFF : Palette.text(), false);
    }

    private static void box(GuiGraphicsExtractor g, Font f, boolean dn, int x, int y, int w, int h, String a, String b) {
        g.fill(x, y, x + w, y + h, dn ? Palette.accent() : bg());
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2f, y + 3);
        g.pose().scale(0.75f, 0.75f);
        g.text(f, a, -f.width(a) / 2, 0, dn ? 0xFFFFFFFF : Palette.text(), false);
        g.text(f, b, -f.width(b) / 2, 10, dn ? 0xFFFFFFFF : Palette.muted(), false);
        g.pose().popMatrix();
    }
}
