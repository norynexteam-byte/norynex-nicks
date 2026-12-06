package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.onboard.DesignScreen;
import com.norynex.invisreveal.onboard.Later;
import com.norynex.invisreveal.onboard.WelcomeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

/** /nrxn  -> Design-Einstellungen,  /nrxn hilfe -> Einführung */
@Mixin(ClientPacketListener.class)
public abstract class CommandMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void nrxn$command(String command, CallbackInfo ci) {
        String c = command.trim().toLowerCase(Locale.ROOT);
        if (c.equals("nrxn") || c.equals("nrxn design") || c.equals("design")) {
            ci.cancel();
            Later.run(() -> Minecraft.getInstance().setScreenAndShow(new DesignScreen(null)));
        } else if (c.equals("nrxn hilfe") || c.equals("nrxn help") || c.equals("nrxn tutorial")) {
            ci.cancel();
            Later.run(() -> Minecraft.getInstance().setScreenAndShow(new WelcomeScreen(null)));
        }
    }
}
