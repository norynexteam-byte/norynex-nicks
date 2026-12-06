package com.norynex.invisreveal.onboard.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Leer: dient nur dazu, dass NrxnMixinPlugin diese Klassen umfärben kann. */
@Mixin(targets = {
    "com.norynex.invisreveal.SbcScreen",
    "com.norynex.invisreveal.NrxnScreen",
    "com.norynex.invisreveal.Hud",
    "com.norynex.invisreveal.HudEditScreen",
    "com.norynex.invisreveal.ChestViewer",
    "com.norynex.invisreveal.InvViewer"
}, remap = false)
public abstract class PaletteTargetsMixin {
}
