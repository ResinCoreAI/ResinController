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
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Uploads the code-drawn glyph atlas once and draws button glyphs and the cursor from it. */
public final class Glyphs {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath(ModInfo.MOD_ID, "dynamic/glyphs");

    private final ResinControllerClient client;
    private boolean uploaded;

    Glyphs(ResinControllerClient client) {
        this.client = client;
    }

    private void ensure() {
        if (uploaded) return;
        client.mc.getTextureManager().register(ATLAS, texture(GlyphAtlas.build(), "glyphs"));
        uploaded = true;
    }

    /** A canvas as a texture that scales smoothly. */
    private static DynamicTexture texture(Canvas c, String name) {
        NativeImage image = new NativeImage(c.width, c.height, true);
        for (int y = 0; y < c.height; y++) {
            for (int x = 0; x < c.width; x++) {
                image.setPixel(x, y, c.argb[y * c.width + x]); // ARGB since 1.21.2
            }
        }
        // Smooth scaling: since 1.21.11 the filter comes from the texture's sampler.
        DynamicTexture texture = new DynamicTexture(() -> "resincontroller " + name, image) {
            {
                sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            }
        };
        return texture;
    }

    public void draw(GuiGraphicsExtractor g, Button b, float x, float y, float size) {
        // Shown pressed while it is held on the pad in use.
        cell(g, GlyphAtlas.u(b), GlyphAtlas.v(client.padType(), held(b)), x, y, size);
    }

    public void draw(GuiGraphicsExtractor g, Button b, PadType type, float x, float y, float size) {
        cell(g, GlyphAtlas.u(b), GlyphAtlas.v(type), x, y, size);
    }

    /** A button's glyph for a pad family, at rest or pressed. */
    public void draw(GuiGraphicsExtractor g, Button b, PadType type, boolean pressed, float x, float y, float size) {
        cell(g, GlyphAtlas.u(b), GlyphAtlas.v(type, pressed), x, y, size);
    }

    /** True while the button is held on the controller in use (a trigger once pulled past the threshold). */
    private boolean held(Button b) {
        return client.controllerMode() && client.controllers.state().down(b, client.config.triggerThreshold);
    }

    /** The pointer, with its tip at (x, y). */
    void drawCursor(GuiGraphicsExtractor g, float x, float y, float size) {
        float scale = size / GlyphAtlas.CELL;
        cell(g, GlyphAtlas.cursorU(), GlyphAtlas.cursorV(), x - 4f * scale, y - 3f * scale, size);
    }

    /** A stick for the controller preview: base centred on (cx, cy), knob pushed by (sx, sy) in -1..1. */
    void drawStick(GuiGraphicsExtractor g, float cx, float cy, float size, float sx, float sy, boolean pressed) {
        cell(g, GlyphAtlas.stickBaseU(), GlyphAtlas.cursorV(), cx - size / 2f, cy - size / 2f, size);
        float knob = size * (pressed ? 0.42f : 0.5f);
        float travel = (size - knob) / 2f * 0.85f;
        cell(g, GlyphAtlas.stickKnobU(), GlyphAtlas.cursorV(), cx + sx * travel - knob / 2f, cy + sy * travel - knob / 2f, knob);
    }

    private void cell(GuiGraphicsExtractor g, int u, int v, float x, float y, float size) {
        ensure();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / GlyphAtlas.CELL, size / GlyphAtlas.CELL);
        g.blit(RenderPipelines.GUI_TEXTURED, ATLAS, 0, 0, (float) u, (float) v, GlyphAtlas.CELL, GlyphAtlas.CELL, GlyphAtlas.WIDTH, GlyphAtlas.HEIGHT);
        g.pose().popMatrix();
    }

    /** Canvases uploaded by {@link #image}, by key. */
    private final java.util.Map<String, Canvas> images = new java.util.HashMap<String, Canvas>();

    /** A picture from a canvas stretched over w x h, uploaded again when another canvas comes for the same key. */
    void image(GuiGraphicsExtractor g, String key, Canvas c, float x, float y, float w, float h) {
        Identifier id = Identifier.fromNamespaceAndPath(ModInfo.MOD_ID, "dynamic/" + key);
        if (images.get(key) != c) {
            client.mc.getTextureManager().register(id, texture(c, key));
            images.put(key, c);
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(w / c.width, h / c.height);
        g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, c.width, c.height, c.width, c.height);
        g.pose().popMatrix();
    }
}
