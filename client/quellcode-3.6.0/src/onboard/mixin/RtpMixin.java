package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.fix.RtpLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ersetzt die Namenserkennung von RTP-Invsee durch eine Prüfung gegen die Tab-Liste. */
@Mixin(targets = "com.norynex.invisreveal.Rtp", remap = false)
public abstract class RtpMixin {
    @Shadow private static volatile String opponent;
    @Shadow private static volatile long sendAt;
    @Shadow private static volatile long foundAt;
    @Shadow private static boolean checked;

    @Inject(method = "nameFrom", at = @At("HEAD"), cancellable = true, remap = false)
    private static void nrxn$nameFrom(String msg, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(RtpLogic.resolve(msg, ownName(), RtpMixin::onlineName, System.currentTimeMillis()));
    }

    @Inject(method = "onGameMessage", at = @At("HEAD"), remap = false)
    private static void nrxn$line(net.minecraft.network.chat.Component c, boolean overlay, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (!com.norynex.invisreveal.InvisConfig.flag("rtpinvsee", false)) return;
            String msg = c.getString().replaceAll("\u00a7.", "");
            long now = System.currentTimeMillis();
            RtpLogic.remember(msg, now);
            RtpLogic.followUp(msg, ownName(), RtpMixin::onlineName, now);
        } catch (Throwable ignored) {}
    }

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private static void nrxn$tick(Minecraft mc, CallbackInfo ci) {
        long now = System.currentTimeMillis();
        String dbg = RtpLogic.takeDebugLine(now);
        if (dbg != null) {
            try { com.norynex.invisreveal.Ui.chat("\u00a77RTP: Gegner-Meldung ohne Namen erkannt: \u00a7f" + dbg); } catch (Throwable ignored) {}
        }
        if (opponent != null) return;
        String name = RtpLogic.pollPending(ownName(), RtpMixin::onlineName, now);
        if (name != null) {
            opponent = name;
            foundAt = now;
            sendAt = now + 150;
            checked = false;
        }
    }

    private static String ownName() {
        try {
            Minecraft mc = Minecraft.getInstance();
            return mc.getUser().getName();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String onlineName(String name) {
        try {
            ClientPacketListener c = Minecraft.getInstance().getConnection();
            if (c == null) return null;
            PlayerInfo p = c.getPlayerInfoIgnoreCase(name);
            return p == null ? null : p.getProfile().name();
        } catch (Throwable t) {
            return null;
        }
    }
}
