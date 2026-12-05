// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.GlyphAtlas;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Uploads the code-drawn glyph atlas once and draws button glyphs and the cursor from it. */
public final class Glyphs {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(ModInfo.MOD_ID, "dynamic/glyphs");

    private final ResinControllerClient client;
    private boolean uploaded;

    Glyphs(ResinControllerClient client) {
        this.client = client;
    }

    private void ensure() {
        if (uploaded) return;
        Canvas c = GlyphAtlas.build();
        NativeImage image = new NativeImage(c.width, c.height, true);
        for (int y = 0; y < c.height; y++) {
            for (int x = 0; x < c.width; x++) {
                int argb = c.argb[y * c.width + x];
                // NativeImage stores ABGR.
                int abgr = (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
                image.setPixelRGBA(x, y, abgr);
            }
        }
        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(true, false);
        client.mc.getTextureManager().register(ATLAS, texture);
        uploaded = true;
    }

    public void draw(GuiGraphics g, Button b, float x, float y, float size) {
        draw(g, b, client.padType(), x, y, size);
    }

    public void draw(GuiGraphics g, Button b, PadType type, float x, float y, float size) {
        cell(g, GlyphAtlas.u(b), GlyphAtlas.v(type), x, y, size);
    }

    /** The pointer, with its tip at (x, y). */
    void drawCursor(GuiGraphics g, float x, float y, float size) {
        float scale = size / GlyphAtlas.CELL;
        cell(g, GlyphAtlas.cursorU(), GlyphAtlas.cursorV(), x - 4f * scale, y - 3f * scale, size);
    }

    private void cell(GuiGraphics g, int u, int v, float x, float y, float size) {
        ensure();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(size / GlyphAtlas.CELL, size / GlyphAtlas.CELL, 1f);
        g.blit(ATLAS, 0, 0, (float) u, (float) v, GlyphAtlas.CELL, GlyphAtlas.CELL, GlyphAtlas.WIDTH, GlyphAtlas.HEIGHT);
        g.pose().popPose();
        RenderSystem.disableBlend();
    }
}
