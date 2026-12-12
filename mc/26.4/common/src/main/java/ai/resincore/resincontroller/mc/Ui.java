// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small drawing helpers for the overlay: pixel-rounded panels and section headings. Fills only, so they look the same everywhere. */
final class Ui {
    private Ui() {}

    /** A rectangle with 2-pixel rounded corners, drawn without overlapping fills so translucent colours stay even. */
    static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w < 4 || h < 4) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    /** The 1-pixel outline of {@link #round}. */
    static void roundOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    /** A panel: soft shadow, translucent body, thin border. */
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        round(g, x + 1, y + 2, w, h, Theme.SHADOW);
        // Body inside the border, so the translucent fill doesn't double up on it.
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, Theme.PANEL);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, Theme.PANEL);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, Theme.PANEL);
        roundOutline(g, x, y, w, h, Theme.PANEL_BORDER);
    }

    /** A small heading with a hairline running to the right edge. */
    static void heading(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w) {
        g.text(font, text, x, y, Theme.TEXT, true);
        int lineX = x + font.width(text) + 6;
        if (lineX < x + w) {
            g.fill(lineX + 1, y + 5, x + w + 1, y + 6, 0x40000000);
            g.fill(lineX, y + 4, x + w, y + 5, Theme.RULE);
        }
    }
}
