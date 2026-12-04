package com.norynex.invisreveal;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Einstiegspunkte, die in InvViewer eingehaengt werden. Fehler im Kisten-Viewer bleiben hier drin. */
public final class ChestHooks {
    private ChestHooks() {}

    public static void tick(Minecraft mc) {
        try { ChestViewer.tick(mc); } catch (Throwable ignored) { }
    }

    public static void draw(GuiGraphicsExtractor g) {
        try { ChestViewer.draw(g); } catch (Throwable ignored) { }
    }

    public static boolean swallow(Screen s) {
        try { return ChestViewer.swallow(s); } catch (Throwable ignored) { return false; }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void addModule(List mods) {
        try { ChestViewer.addModule(mods); } catch (Throwable ignored) { }
    }
}
