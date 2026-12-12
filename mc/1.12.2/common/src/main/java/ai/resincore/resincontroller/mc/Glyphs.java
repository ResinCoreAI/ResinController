// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.GlyphAtlas;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Uploads the code-drawn glyph atlas once and draws button glyphs and the cursor from it. */
final class Glyphs {
    private static final ResourceLocation ATLAS = new ResourceLocation(ModInfo.MOD_ID, "dynamic/glyphs");

    private final ResinControllerClient client;
    private boolean uploaded;

    Glyphs(ResinControllerClient client) {
        this.client = client;
    }

    private void ensure() {
        if (uploaded) return;
        Canvas c = GlyphAtlas.build();
        DynamicTexture texture = new DynamicTexture(c.width, c.height);
        System.arraycopy(c.argb, 0, texture.getTextureData(), 0, c.argb.length);
        texture.updateDynamicTexture();
        client.mc.getTextureManager().loadTexture(ATLAS, texture);
        uploaded = true;
    }

    void draw(Button b, float x, float y, float size) {
        // Shown pressed while it is held on the pad in use.
        cell(GlyphAtlas.u(b), GlyphAtlas.v(client.padType(), held(b)), x, y, size);
    }

    void draw(Button b, PadType type, float x, float y, float size) {
        cell(GlyphAtlas.u(b), GlyphAtlas.v(type), x, y, size);
    }

    private boolean held(Button b) {
        return client.controllerMode() && client.controllers.state().down(b, client.config.triggerThreshold);
    }

    /** The pointer, with its tip at (x, y). */
    void drawCursor(float x, float y, float size) {
        float scale = size / GlyphAtlas.CELL;
        cell(GlyphAtlas.cursorU(), GlyphAtlas.cursorV(), x - 4f * scale, y - 3f * scale, size);
    }

    /** A stick for the controller preview: base centred on (cx, cy), knob pushed by (sx, sy) in -1..1. */
    void drawStick(float cx, float cy, float size, float sx, float sy, boolean pressed) {
        cell(GlyphAtlas.stickBaseU(), GlyphAtlas.cursorV(), cx - size / 2f, cy - size / 2f, size);
        float knob = size * (pressed ? 0.42f : 0.5f);
        float travel = (size - knob) / 2f * 0.85f;
        cell(GlyphAtlas.stickKnobU(), GlyphAtlas.cursorV(), cx + sx * travel - knob / 2f, cy + sy * travel - knob / 2f, knob);
    }

    private void cell(int u, int v, float x, float y, float size) {
        ensure();
        client.mc.getTextureManager().bindTexture(ATLAS);
        // Smooth scaling: the atlas is drawn large and shown small.
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        float s = size / GlyphAtlas.CELL;
        GlStateManager.scale(s, s, 1f);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, u, v, GlyphAtlas.CELL, GlyphAtlas.CELL, GlyphAtlas.WIDTH, GlyphAtlas.HEIGHT);
        GlStateManager.popMatrix();
    }
}
