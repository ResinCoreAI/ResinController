// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * The drawing calls the overlay uses, over a pose stack. Before 1.20 there is no GuiGraphics: fills, text and
 * textures are drawn straight away through GuiComponent, Font and RenderSystem, so there is nothing to flush.
 */
public final class Gfx {
    private final PoseStack pose;

    public Gfx(PoseStack pose) {
        this.pose = pose;
    }

    public PoseStack pose() {
        return pose;
    }

    /** Fills and text are drawn at once here; kept so the drawing code reads the same on every version. */
    public void flush() {
    }

    public int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public int guiHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(pose, x1, y1, x2, y2, color);
    }

    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        font.drawShadow(pose, text, x - font.width(text) / 2f, y, color);
    }

    /** A region of a texture, like GuiGraphics.blit(texture, x, y, u, v, w, h, textureW, textureH). */
    public void blit(ResourceLocation texture, int x, int y, float u, float v, int w, int h, int textureW, int textureH) {
        // Before 1.17 the texture is bound and the colour set the fixed-function way.
        Minecraft.getInstance().getTextureManager().bind(texture);
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        GuiComponent.blit(pose, x, y, u, v, w, h, textureW, textureH);
    }
}
