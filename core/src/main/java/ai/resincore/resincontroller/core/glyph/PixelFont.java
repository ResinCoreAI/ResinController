// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.glyph;

import java.util.HashMap;
import java.util.Map;

/** A 5x7 block font for the few letters glyphs need, drawn as a {@link Canvas.Shape}. */
final class PixelFont {
    static final int W = 5, H = 7;
    private static final Map<Character, String[]> GLYPHS = new HashMap<Character, String[]>();

    static {
        put('A', " ### ", "#   #", "#   #", "#####", "#   #", "#   #", "#   #");
        put('B', "#### ", "#   #", "#   #", "#### ", "#   #", "#   #", "#### ");
        put('L', "#    ", "#    ", "#    ", "#    ", "#    ", "#    ", "#####");
        put('P', "#### ", "#   #", "#   #", "#### ", "#    ", "#    ", "#    ");
        put('R', "#### ", "#   #", "#   #", "#### ", "# #  ", "#  # ", "#   #");
        put('S', " ####", "#    ", "#    ", " ### ", "    #", "    #", "#### ");
        put('T', "#####", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ");
        put('X', "#   #", "#   #", " # # ", "  #  ", " # # ", "#   #", "#   #");
        put('Y', "#   #", "#   #", " # # ", "  #  ", "  #  ", "  #  ", "  #  ");
        put('Z', "#####", "    #", "   # ", "  #  ", " #   ", "#    ", "#####");
        put('1', "  #  ", " ##  ", "  #  ", "  #  ", "  #  ", "  #  ", " ### ");
        put('2', " ### ", "#   #", "    #", "   # ", "  #  ", " #   ", "#####");
        put('3', "#### ", "    #", "    #", " ### ", "    #", "    #", "#### ");
        put('+', "     ", "  #  ", "  #  ", "#####", "  #  ", "  #  ", "     ");
        put('-', "     ", "     ", "     ", "#####", "     ", "     ", "     ");
    }

    private PixelFont() {}

    private static void put(char c, String... rows) {
        GLYPHS.put(c, rows);
    }

    /** Width in font pixels of a string (one pixel gap between letters). */
    static int width(String s) {
        return s.isEmpty() ? 0 : s.length() * (W + 1) - 1;
    }

    /** The text with its top-left corner at (x, y), each font pixel {@code scale} canvas pixels. */
    static Canvas.Shape text(final String s, final float x, final float y, final float scale) {
        return new Canvas.Shape() {
            @Override
            public boolean in(float px, float py) {
                int gx = (int) Math.floor((px - x) / scale);
                int gy = (int) Math.floor((py - y) / scale);
                if (gy < 0 || gy >= H || gx < 0) return false;
                int index = gx / (W + 1);
                int col = gx % (W + 1);
                if (index >= s.length() || col >= W) return false;
                String[] g = GLYPHS.get(s.charAt(index));
                return g != null && g[gy].charAt(col) == '#';
            }
        };
    }

    /** The text centred on (cx, cy). */
    static Canvas.Shape centred(String s, float cx, float cy, float scale) {
        return text(s, cx - width(s) * scale / 2f, cy - H * scale / 2f, scale);
    }
}
