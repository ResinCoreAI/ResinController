// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

/** Small drawing helpers for the overlay: plain fills (pixel-rounded panels), so they look the same everywhere. */
final class Ui {
    private Ui() {}

    static void fill(int x0, int y0, int x1, int y1, int color) {
        if (x1 <= x0 || y1 <= y0) return;
        Gui.drawRect(x0, y0, x1, y1, color);
    }

    /** A rectangle with 2-pixel rounded corners, drawn without overlapping fills so translucent colours stay even. */
    static void round(int x, int y, int w, int h, int color) {
        if (w < 4 || h < 4) {
            fill(x, y, x + w, y + h, color);
            return;
        }
        fill(x + 2, y, x + w - 2, y + 1, color);
        fill(x + 1, y + 1, x + w - 1, y + 2, color);
        fill(x, y + 2, x + w, y + h - 2, color);
        fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    /** The 1-pixel outline of {@link #round}. */
    static void roundOutline(int x, int y, int w, int h, int color) {
        fill(x + 2, y, x + w - 2, y + 1, color);
        fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        fill(x, y + 2, x + 1, y + h - 2, color);
        fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        fill(x + 1, y + 1, x + 2, y + 2, color);
        fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    /** A panel: soft shadow, translucent body, thin border. */
    static void panel(int x, int y, int w, int h) {
        round(x + 1, y + 2, w, h, Theme.SHADOW);
        fill(x + 2, y + 1, x + w - 2, y + h - 1, Theme.PANEL);
        fill(x + 1, y + 2, x + 2, y + h - 2, Theme.PANEL);
        fill(x + w - 2, y + 2, x + w - 1, y + h - 2, Theme.PANEL);
        roundOutline(x, y, w, h, Theme.PANEL_BORDER);
    }

    static FontRenderer font() {
        return Minecraft.getMinecraft().fontRendererObj;
    }

    static int width(String s) {
        return font().getStringWidth(s);
    }

    static void text(String s, float x, float y, int color) {
        font().drawString(s, x, y, color, false);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void textShadow(String s, float x, float y, int color) {
        font().drawString(s, x, y, color, true);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void text(String s, float x, float y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        text(s, 0f, 0f, color);
        GlStateManager.popMatrix();
    }

    /** A small heading with a hairline running to the right edge. */
    static void heading(String text, int x, int y, int w) {
        textShadow(text, x, y, Theme.TEXT);
        int lineX = x + width(text) + 6;
        if (lineX < x + w) {
            fill(lineX + 1, y + 5, x + w + 1, y + 6, 0x40000000);
            fill(lineX, y + 4, x + w, y + 5, Theme.RULE);
        }
    }
}
