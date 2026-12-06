package com.norynex.invisreveal.extra;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/** Registriert die neuen HUD-Anzeigen. */
public final class ExtraInit implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        try {
            HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("norynexclient", "extra_hud"), ExtraHud::draw);
        } catch (Throwable t) {
            System.err.println("[NRXN] HUD konnte nicht registriert werden (Fabric API fehlt?): " + t);
        }
    }
}
