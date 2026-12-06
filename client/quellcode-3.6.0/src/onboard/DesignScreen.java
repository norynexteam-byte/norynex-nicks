package com.norynex.invisreveal.onboard;

import com.mojang.blaze3d.platform.InputConstants;
import com.norynex.invisreveal.InvisConfig;
import com.norynex.invisreveal.Menu;
import com.norynex.invisreveal.Theme;
import com.norynex.invisreveal.fix.Palette;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Darstellung: Stil, Akzentfarbe, Menü-Ansicht, Schrift, Animationen. Öffnen: /nrxn oder Hauptmenü → Design. */
public final class DesignScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("norynexclient", "textures/gui/logo_hd.png");

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean in(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private int px, py, pw, ph;

    public DesignScreen(Screen parent) {
        super(Component.literal("Norynex – Darstellung"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        pw = Math.min(400, width - 24);
        ph = Math.min(226, height - 10);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float d) {
        if (minecraft != null && minecraft.level == null) super.extractBackground(g, mx, my, d);
        g.fill(0, 0, width, height, Palette.scrim());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float d) {
        super.extractRenderState(g, mx, my, d);
        hits.clear();
        Font f = font;
        int text = Palette.text(), muted = Palette.muted(), dim = Palette.dim(), border = Palette.border();
        int accent = Palette.accent();

        fill(g, px - 1, py - 1, pw + 2, ph + 2, border);
        fill(g, px, py, pw, ph, Palette.panel());

        // Kopf
        try {
            g.blit(RenderPipelines.GUI_TEXTURED, LOGO, px + 14, py + 12, 0f, 0f, 18, 18, 256, 256, 256, 256);
        } catch (Throwable ignored) {}
        g.text(f, "Darstellung", px + 38, py + 13, text, false);
        g.text(f, "Norynex Client", px + 38, py + 23, dim, false);
        int cx = px + pw - 26, cy = py + 12;
        boolean hc = in(mx, my, cx, cy, 16, 16);
        if (hc) fill(g, cx, cy, 16, 16, Palette.hover());
        g.text(f, "✕", cx + 5, cy + 4, hc ? text : muted, false);
        hits.add(new Hit(cx, cy, 16, 16, this::onClose));
        g.horizontalLine(px + 14, px + pw - 15, py + 38, border);

        int x = px + 16, y = py + 46, w = pw - 32;

        // Stil
        g.text(f, "STIL", x, y, dim, false);
        g.text(f, Palette.STYLE_INFO[Palette.style()], x + f.width("STIL") + 8, y, muted, false);
        y += 11;
        int n = Palette.STYLES.length, gap = 6, cw = (w - gap * (n - 1)) / n, ch = 34;
        for (int i = 0; i < n; i++) {
            int bx = x + i * (cw + gap);
            int[] pv = Palette.preview(i);
            boolean sel = Palette.style() == i, hov = in(mx, my, bx, y, cw, ch);
            fill(g, bx, y, cw, ch, sel ? accent : (hov ? Palette.muted() : border));
            fill(g, bx + 1, y + 1, cw - 2, ch - 2, pv[0]);
            fill(g, bx + 5, y + 5, cw - 10, 10, pv[1]);
            fill(g, bx + 8, y + 8, Math.max(8, cw / 3), 4, pv[3]);
            fill(g, bx + cw - 17, y + 7, 9, 6, accent);
            g.text(f, Palette.STYLES[i], bx + 5, y + ch - 12, sel ? pv[3] : 0xFF000000 | Palette.mix(pv[3], pv[0], 0.35f), false);
            final int idx = i;
            hits.add(new Hit(bx, y, cw, ch, () -> Palette.setStyle(idx)));
        }
        y += ch + 8;

        // Akzentfarbe (eine Zeile)
        g.text(f, "Akzentfarbe", x, y + 6, text, false);
        int cur = safeThemeIndex();
        int cnt = themeCount();
        int sx = x + w - cnt * 20 + 4;
        g.text(f, themeName(cur), sx - 8 - f.width(themeName(cur)), y + 6, muted, false);
        for (int i = 0; i < cnt; i++) {
            int c = 0xFF000000 | (swatch(i) & 0xFFFFFF);
            boolean sel = i == cur, hov = in(mx, my, sx - 2, y + 1, 18, 18);
            if (sel || hov) fill(g, sx - 2, y + 1, 18, 18, sel ? text : border);
            fill(g, sx, y + 3, 14, 14, c);
            final int idx = i;
            hits.add(new Hit(sx - 2, y + 1, 18, 18, () -> { try { Theme.set(idx); } catch (Throwable ignored) {} }));
            sx += 20;
        }
        y += 22;

        // Einstellungen
        boolean classic = safe(() -> Menu.classic(), false);
        y = row(g, f, mx, my, x, y, w, "Menü-Ansicht", new String[]{"Neu", "Klassisch"}, classic ? 1 : 0,
            i -> { try { Menu.setStyle(i); } catch (Throwable ignored) {} });
        boolean modern = safe(() -> Theme.modernFont(), false);
        y = row(g, f, mx, my, x, y, w, "Schrift", new String[]{"Minecraft", "Modern"}, modern ? 1 : 0,
            i -> { try { Theme.setModernFont(i == 1); } catch (Throwable ignored) {} });
        boolean anim = safe(() -> Menu.animations(), true);
        row(g, f, mx, my, x, y, w, "Animationen", new String[]{"An", "Aus"}, anim ? 0 : 1,
            i -> { try { InvisConfig.setFlag("menuAnim", i == 0); InvisConfig.save(); } catch (Throwable ignored) {} });

        // Fuß
        int by = py + ph - 28, bw = 84;
        button(g, f, mx, my, px + pw - 16 - bw, by, bw, "Fertig", true, this::onClose);
        button(g, f, mx, my, px + pw - 16 - bw * 2 - 8, by, bw, "Menü öffnen", false,
            () -> WelcomeScreen.openMenu(parent));
        button(g, f, mx, my, px + 16, by, 80, "Einführung", false,
            () -> minecraft.setScreenAndShow(new WelcomeScreen(this)));
    }

    private interface IntAction { void run(int i); }

    private int row(GuiGraphicsExtractor g, Font f, int mx, int my, int x, int y, int w, String label,
                    String[] opts, int sel, IntAction act) {
        g.text(f, label, x, y + 6, Palette.text(), false);
        int segW = Math.max(f.width("Minecraft"), f.width("Klassisch")) + 14;
        int total = segW * opts.length, sx = x + w - total;
        fill(g, sx - 1, y - 1, total + 2, 22, Palette.border());
        fill(g, sx, y, total, 20, Palette.card());
        for (int i = 0; i < opts.length; i++) {
            int bx = sx + i * segW;
            boolean s = i == sel, hov = in(mx, my, bx, y, segW, 20);
            if (s) fill(g, bx + 2, y + 2, segW - 4, 16, Palette.accent());
            else if (hov) fill(g, bx + 2, y + 2, segW - 4, 16, Palette.hover());
            g.text(f, opts[i], bx + (segW - f.width(opts[i])) / 2, y + 6, s ? 0xFFFFFFFF : Palette.muted(), false);
            final int idx = i;
            hits.add(new Hit(bx, y, segW, 20, () -> act.run(idx)));
        }
        return y + 22;
    }

    private void button(GuiGraphicsExtractor g, Font f, int mx, int my, int x, int y, int w, String label, boolean primary, Runnable r) {
        boolean hov = in(mx, my, x, y, w, 20);
        if (primary) {
            fill(g, x, y, w, 20, hov ? Palette.accentHover() : Palette.accent());
            g.text(f, label, x + (w - f.width(label)) / 2, y + 6, 0xFFFFFFFF, false);
        } else {
            fill(g, x, y, w, 20, Palette.border());
            fill(g, x + 1, y + 1, w - 2, 18, hov ? Palette.hover() : Palette.card());
            g.text(f, label, x + (w - f.width(label)) / 2, y + 6, Palette.text(), false);
        }
        hits.add(new Hit(x, y, w, 20, r));
    }

    private static void fill(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + h, c);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private interface B { boolean get(); }

    private static boolean safe(B b, boolean def) {
        try { return b.get(); } catch (Throwable t) { return def; }
    }

    private static int safeThemeIndex() { try { return Theme.index(); } catch (Throwable t) { return 0; } }
    private static int themeCount() { try { return Theme.NAMES.length; } catch (Throwable t) { return 0; } }
    private static String themeName(int i) { try { return Theme.NAMES[i]; } catch (Throwable t) { return ""; } }
    private static int swatch(int i) { try { return Theme.swatch(i, 0); } catch (Throwable t) { return 0x4C8DFF; } }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (e.button() != 2 && e.button() != 3) {
            for (Hit h : List.copyOf(hits)) {
                if (h.in(e.x(), e.y())) {
                    try { com.norynex.invisreveal.Ui.click(); } catch (Throwable ignored) {}
                    h.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
