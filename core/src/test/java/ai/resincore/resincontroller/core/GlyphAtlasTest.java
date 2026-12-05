// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core;

import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.GlyphAtlas;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GlyphAtlasTest {
    @Test
    void everyCellHasAGlyph() throws Exception {
        Canvas c = GlyphAtlas.build();
        for (PadType t : PadType.values()) {
            for (Button b : Button.values()) {
                int opaque = 0;
                for (int y = 0; y < GlyphAtlas.CELL; y++) {
                    for (int x = 0; x < GlyphAtlas.CELL; x++) {
                        int px = c.argb[(GlyphAtlas.v(t) + y) * c.width + GlyphAtlas.u(b) + x];
                        if ((px >>> 24) > 128) opaque++;
                    }
                }
                assertTrue(opaque > 150, t + " " + b + " is nearly empty: " + opaque);
            }
        }
        // Written out so the glyphs can be looked at: core/build/glyphs.png (4x).
        String out = System.getProperty("glyphs.out");
        if (out != null) {
            int scale = 4;
            BufferedImage img = new BufferedImage(c.width * scale, c.height * scale, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < c.height * scale; y++) {
                for (int x = 0; x < c.width * scale; x++) {
                    int px = c.argb[(y / scale) * c.width + x / scale];
                    int bg = ((x / 16 + y / 16) % 2 == 0) ? 0xFF6B6B6B : 0xFF8A8A8A;
                    img.setRGB(x, y, over(px, bg));
                }
            }
            ImageIO.write(img, "png", new File(out));
        }
    }

    private static int over(int src, int dst) {
        float a = (src >>> 24) / 255f;
        int r = Math.round(((src >> 16) & 255) * a + ((dst >> 16) & 255) * (1 - a));
        int g = Math.round(((src >> 8) & 255) * a + ((dst >> 8) & 255) * (1 - a));
        int b = Math.round((src & 255) * a + (dst & 255) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
