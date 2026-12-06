package com.norynex.invisreveal.extra;

import com.norynex.invisreveal.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Warnt einmal, wenn Rüstung oder Werkzeug fast kaputt ist. */
public final class DurabilityWarn {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    private static final Map<EquipmentSlot, String> warned = new HashMap<>();
    private static int t;

    private DurabilityWarn() {}

    public static void tick() {
        if (++t % 10 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ExtraModules.warnOn()) return;
        int limit = X.num("xWarnPct", 15);
        for (EquipmentSlot s : SLOTS) {
            ItemStack st = mc.player.getItemBySlot(s);
            if (st.isEmpty() || !st.isDamageableItem() || st.getMaxDamage() <= 0) { warned.remove(s); continue; }
            int left = st.getMaxDamage() - st.getDamageValue();
            int pct = left * 100 / st.getMaxDamage();
            String id = st.getHoverName().getString();
            if (pct > limit) { warned.remove(s); continue; }
            if (id.equals(warned.get(s))) continue;
            warned.put(s, id);
            try {
                Ui.chat("§c⚠ §f" + id + " §7ist fast kaputt: §c" + left + " §7(" + pct + "%)");
            } catch (Throwable ignored) {}
            if (X.flag("xWarnSound", true)) {
                try { mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f, 1.0f)); } catch (Throwable ignored) {}
            }
        }
    }
}
