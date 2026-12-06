package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.onboard.Later;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class TickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void nrxn$later(CallbackInfo ci) {
        Later.tick();
        try { com.norynex.invisreveal.extra.DurabilityWarn.tick(); } catch (Throwable ignored) {}
    }
}
