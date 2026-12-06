package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.Modules;
import com.norynex.invisreveal.extra.ExtraModules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Hängt die neuen Module an die Modul-Liste des Menüs an. */
@Mixin(value = Modules.class, remap = false)
public abstract class ModulesMixin {
    @Inject(method = "all", at = @At("RETURN"), cancellable = true, remap = false)
    private static void nrxn$extra(CallbackInfoReturnable<List<Modules.Mod>> cir) {
        List<Modules.Mod> out = new ArrayList<>(cir.getReturnValue());
        out.addAll(ExtraModules.all());
        cir.setReturnValue(out);
    }
}
