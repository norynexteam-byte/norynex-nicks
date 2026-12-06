package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.fix.RtpLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RTP-Invsee: Titel und Untertitel nach dem Gegnernamen durchsuchen. */
@Mixin(Hud.class)
public abstract class TitleMixin {
    @Inject(method = "setTitle", at = @At("HEAD"))
    private void nrxn$title(Component c, CallbackInfo ci) { feed(c); }

    @Inject(method = "setSubtitle", at = @At("HEAD"))
    private void nrxn$subtitle(Component c, CallbackInfo ci) { feed(c); }

    private static void feed(Component c) {
        try {
            if (c == null || !com.norynex.invisreveal.InvisConfig.flag("rtpinvsee", false)) return;
            String own = null;
            try { own = Minecraft.getInstance().getUser().getName(); } catch (Throwable ignored) {}
            RtpLogic.offer(c.getString().replaceAll("§.", ""), own, TitleMixin::online, System.currentTimeMillis());
        } catch (Throwable ignored) {}
    }

    private static String online(String name) {
        try {
            ClientPacketListener cl = Minecraft.getInstance().getConnection();
            if (cl == null) return null;
            PlayerInfo p = cl.getPlayerInfoIgnoreCase(name);
            return p == null ? null : p.getProfile().name();
        } catch (Throwable t) { return null; }
    }
}
