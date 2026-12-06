package com.norynex.invisreveal.onboard.mixin;

import com.norynex.invisreveal.onboard.WelcomeScreen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hauptmenü: „Norynex“- und „?“-Knopf oben links, Einführung beim ersten Start. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    @Unique
    private static boolean nrxn$shownThisSession;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void nrxn$addButtons(CallbackInfo ci) {
        Screen self = this;
        this.addRenderableWidget(Button.builder(Component.literal("Norynex"),
                b -> WelcomeScreen.openMenu(self))
            .bounds(6, 6, 64, 20)
            .tooltip(Tooltip.create(Component.literal("Norynex-Menü öffnen (im Spiel: F7 oder /sbc)")))
            .build());
        this.addRenderableWidget(Button.builder(Component.literal("Design"),
                b -> this.minecraft.setScreenAndShow(new com.norynex.invisreveal.onboard.DesignScreen(self)))
            .bounds(74, 6, 52, 20)
            .tooltip(Tooltip.create(Component.literal("Stil, Akzentfarbe, Schrift (im Spiel: /nrxn)")))
            .build());
        this.addRenderableWidget(Button.builder(Component.literal("?"),
                b -> this.minecraft.setScreenAndShow(new WelcomeScreen(self)))
            .bounds(130, 6, 20, 20)
            .tooltip(Tooltip.create(Component.literal("Einführung anzeigen")))
            .build());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void nrxn$firstStart(CallbackInfo ci) {
        if (!nrxn$shownThisSession && WelcomeScreen.shouldShow()) {
            nrxn$shownThisSession = true;
            this.minecraft.setScreenAndShow(new WelcomeScreen(this));
        }
    }
}
