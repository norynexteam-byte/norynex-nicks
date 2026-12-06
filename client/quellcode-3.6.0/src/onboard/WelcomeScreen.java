package com.norynex.invisreveal.onboard;

import com.norynex.invisreveal.InvisConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.norynex.invisreveal.SbcScreen;
import com.norynex.invisreveal.fix.Palette;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Einführung für neue Nutzer. Erscheint beim ersten Start im Minecraft-Hauptmenü
 * und kann dort jederzeit über den „?“-Knopf wieder geöffnet werden.
 */
public final class WelcomeScreen extends Screen {
    public static final String DONE_FLAG = "onboardingDone_v1";

    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("norynexclient", "textures/gui/logo_hd.png");

    // Farben kommen aus dem gewählten Stil
    private static int SCRIM() { return Palette.scrim(); }
    private static int PANEL() { return Palette.panel(); }
    private static int BORDER() { return Palette.border(); }
    private static int CARD() { return Palette.card(); }
    private static int TEXT() { return Palette.text(); }
    private static int MUTED() { return Palette.muted(); }
    private static int DIM() { return Palette.dim(); }
    private static int ACCENT() { return Palette.accent(); }
    private static int ACCENT_HOVER() { return Palette.accentHover(); }

    private record Page(String kicker, String title, String body, String[] points) {}

    private static final Page[] PAGES = {
        new Page("WILLKOMMEN", "Norynex Client",
            "Schön, dass du da bist. Diese kurze Einführung zeigt dir in einer Minute, wo du alles findest.",
            new String[]{
                "Alle Funktionen sind Module, die du einzeln an- und ausschaltest.",
                "Deine Einstellungen werden automatisch gespeichert.",
                "Diese Einführung findest du jederzeit wieder: Hauptmenü, oben links auf „?“."
            }),
        new Page("SCHRITT 1", "Das Menü öffnen",
            "Alle Module und Einstellungen findest du an einem Ort.",
            new String[]{
                "Im Spiel: Taste F7 drücken.",
                "Oder im Chat: /sbc eingeben.",
                "Im Hauptmenü: oben links auf „Norynex“ klicken.",
                "Es gibt zwei Ansichten: das neue ClickGUI und das klassische Menü. Umschalten geht oben im Menü über „Klassisch“ bzw. „Neu“."
            }),
        new Page("SCHRITT 2", "Module benutzen",
            "Im neuen Menü sind die Module nach Kategorien in Fenstern sortiert.",
            new String[]{
                "Linksklick auf ein Modul: an oder aus.",
                "Rechtsklick auf ein Modul: Einstellungen öffnen.",
                "Suchen: Einfach lostippen, während das Menü offen ist.",
                "Fenster lassen sich an der Titelleiste verschieben."
            }),
        new Page("SCHRITT 3", "Die wichtigsten Funktionen",
            "Eine Auswahl dessen, was der Client kann:",
            new String[]{
                "Kampf: Totem Switch, Auto Armor, Auto D-Tap, Hitboxen.",
                "Inventar: Kit-Editor, Auto-Sort, Inventar- und Kisten-Viewer.",
                "Spieler: Anti-Invis, Nicknames, Freunde, Spielerzähler.",
                "RTP-Invsee: zeigt dir die Ausrüstung deines Gegners."
            }),
        new Page("SCHRITT 4", "Tasten, HUD und Design",
            "Ein paar Dinge, die man leicht übersieht:",
            new String[]{
                "Tasten: in den Modul-Einstellungen belegen, Rechtsklick löscht.",
                "HUD: Über „HUD“ oben im Menü Anzeigen frei verschieben.",
                "Design: /nrxn oder Hauptmenü → „Design“ (Stil, Farbe, Schrift)."
            }),
        new Page("FERTIG", "Alles bereit",
            "Viel Spaß! Wenn etwas nicht funktioniert, melde es mit Versionsnummer und kurzer Beschreibung.",
            new String[]{
                "Menü: F7 oder /sbc  ·  Design: /nrxn",
                "Updates kommen automatisch und sind nach einem Neustart aktiv.",
                "Einführung erneut öffnen: Hauptmenü, oben links auf „?“."
            }),
    };

    private final Screen parent;
    private int page;
    private long pageAt = System.currentTimeMillis();

    // Layout (in init berechnet)
    private int px, py, pw, ph;
    private int backX, nextX, btnY, btnW, btnH, skipX, skipY, skipW;

    public WelcomeScreen(Screen parent) {
        super(Component.literal("Norynex Client – Einführung"));
        this.parent = parent;
    }

    public static boolean shouldShow() {
        try {
            return !InvisConfig.flag(DONE_FLAG, false);
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    protected void init() {
        pw = Math.min(380, width - 40);
        ph = Math.min(300, height - 24);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        btnW = 96;
        btnH = 20;
        btnY = py + ph - btnH - 16;
        nextX = px + pw - btnW - 16;
        backX = nextX - btnW - 8;
        skipW = font.width("Überspringen") + 12;
        skipX = px + pw - skipW - 12;
        skipY = py + 12;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Hauptmenü im Hintergrund lassen, nur abdunkeln
        if (parent != null && minecraft != null && minecraft.level == null) {
            super.extractBackground(g, mouseX, mouseY, delta);
        }
        g.fill(0, 0, width, height, SCRIM());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Font f = font;
        float t = Math.min(1f, (System.currentTimeMillis() - pageAt) / 180f);
        int slide = Math.round((1f - ease(t)) * 6);

        // Panel
        box(g, px - 1, py - 1, pw + 2, ph + 2, BORDER());
        box(g, px, py, pw, ph, PANEL());

        // Kopf: Logo + Name
        try {
            g.blit(RenderPipelines.GUI_TEXTURED, LOGO, px + 16, py + 14, 0f, 0f, 20, 20, 256, 256, 256, 256);
        } catch (Throwable ignored) {
            box(g, px + 16, py + 14, 20, 20, ACCENT());
        }
        g.text(f, "Norynex Client", px + 42, py + 16, TEXT(), false);
        g.text(f, "Einführung", px + 42, py + 27, DIM(), false);

        // Überspringen
        if (page < PAGES.length - 1) {
            boolean hs = in(mouseX, mouseY, skipX, skipY, skipW, 14);
            g.text(f, "Überspringen", skipX + 6, skipY + 3, hs ? TEXT() : MUTED(), false);
        }

        g.horizontalLine(px + 16, px + pw - 17, py + 42, BORDER());

        // Inhalt
        Page p = PAGES[page];
        int x = px + 20, y = py + 54 + slide, w = pw - 40;
        g.text(f, p.kicker(), x, y, ACCENT(), false);
        y += 12;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1.5f, 1.5f);
        g.text(f, p.title(), 0, 0, TEXT(), false);
        g.pose().popMatrix();
        y += 18;
        y = wrap(g, f, p.body(), x, y, w, MUTED()) + 8;

        int maxY = btnY - 10;
        for (String point : p.points()) {
            List<FormattedCharSequence> lines = f.split(Component.literal(point), w - 12);
            if (y + lines.size() * 10 > maxY) break;
            box(g, x, y + 3, 3, 3, ACCENT());
            for (FormattedCharSequence line : lines) {
                g.text(f, line, x + 10, y, TEXT(), false);
                y += 10;
            }
            y += 4;
        }

        // Fortschritt
        int dotsW = (PAGES.length - 1) * 8 + 12;
        int dx = px + 20, dy = btnY + btnH / 2 - 1;
        for (int i = 0; i < PAGES.length; i++) {
            int dw = i == page ? 12 : 4;
            box(g, dx, dy, dw, 3, i == page ? ACCENT() : (i < page ? Palette.dim() : BORDER()));
            dx += dw + 4;
        }
        g.text(f, (page + 1) + " / " + PAGES.length, px + 20 + dotsW + 14, btnY + 6, DIM(), false);

        // Knöpfe
        if (page > 0) button(g, f, backX, btnY, btnW, btnH, "Zurück", false, mouseX, mouseY);
        button(g, f, nextX, btnY, btnW, btnH, page == PAGES.length - 1 ? "Los geht's" : "Weiter", true, mouseX, mouseY);
    }

    private static float ease(float t) {
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + h, c);
    }

    private int wrap(GuiGraphicsExtractor g, Font f, String s, int x, int y, int w, int color) {
        for (FormattedCharSequence line : f.split(Component.literal(s), w)) {
            g.text(f, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void button(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, String label, boolean primary, int mx, int my) {
        boolean hover = in(mx, my, x, y, w, h);
        if (primary) {
            box(g, x, y, w, h, hover ? ACCENT_HOVER() : ACCENT());
            g.text(f, label, x + (w - f.width(label)) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
        } else {
            box(g, x, y, w, h, BORDER());
            box(g, x + 1, y + 1, w - 2, h - 2, hover ? Palette.hover() : CARD());
            g.text(f, label, x + (w - f.width(label)) / 2, y + (h - 8) / 2, TEXT(), false);
        }
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void go(int to) {
        if (to < 0) return;
        if (to >= PAGES.length) {
            finish();
            return;
        }
        page = to;
        pageAt = System.currentTimeMillis();
    }

    private void finish() {
        try {
            InvisConfig.setFlag(DONE_FLAG, true);
            InvisConfig.save();
        } catch (Throwable ignored) {
        }
        if (minecraft != null) minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        // 26.3 (SDL): 1 = links, 2 = Mitte, 3 = rechts
        if (e.button() != 2 && e.button() != 3) {
            double mx = e.x(), my = e.y();
            if (in(mx, my, nextX, btnY, btnW, btnH)) { click(); go(page + 1); return true; }
            if (page > 0 && in(mx, my, backX, btnY, btnW, btnH)) { click(); go(page - 1); return true; }
            if (page < PAGES.length - 1 && in(mx, my, skipX, skipY, skipW, 14)) { click(); finish(); return true; }
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == InputConstants.KEY_RIGHT || k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) { go(page + 1); return true; }
        if (k == InputConstants.KEY_LEFT) { go(page - 1); return true; }
        if (k == InputConstants.KEY_ESCAPE) { finish(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        finish();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void click() {
        try {
            com.norynex.invisreveal.Ui.click();
        } catch (Throwable ignored) {
        }
    }

    /** Öffnet das Norynex-Menü aus dem Hauptmenü heraus. */
    public static void openMenu(Screen parent) {
        try {
            com.norynex.invisreveal.Menu.open(parent);
        } catch (Throwable t) {
            net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new SbcScreen(parent));
        }
    }
}
