package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.extra.Cps;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zählt Klicks für die CPS-Anzeige (26.3/SDL: 1 = links, 3 = rechts). */
@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void nrxn$cps(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (action != 1 || com.norynex.invisreveal.Ui.current() != null) return;
        int b = info.button();
        if (b == 1) Cps.click(true);
        else if (b == 3) Cps.click(false);
    }
}
