// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.glyph;

import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import static ai.resincore.resincontroller.core.glyph.Canvas.circle;
import static ai.resincore.resincontroller.core.glyph.Canvas.polygon;
import static ai.resincore.resincontroller.core.glyph.Canvas.rect;
import static ai.resincore.resincontroller.core.glyph.Canvas.ring;
import static ai.resincore.resincontroller.core.glyph.Canvas.roundRect;
import static ai.resincore.resincontroller.core.glyph.Canvas.union;

/**
 * Every button glyph for every pad family, in one image: one column per {@link Button}; one row per {@link PadType}
 * for the button at rest, then one row per {@link PadType} for the button pressed; and a last row for the cursor and
 * the stick preview. Each cell is {@link #CELL} pixels square.
 *
 * <p>Button glyphs are laid out on a {@link #G} x {@link #G} design grid and rendered at {@link #ART} x {@link #ART}:
 * a 22 unit body with a dark outline, light from the top left, a drop shadow one unit down and right, and an engraved
 * symbol smoothed with Scale2x. Pressed, the body sinks into its shadow and lights up in a colour. A glyph drawn 12 GUI
 * pixels wide shows every pixel at GUI scale 4 and is scaled down cleanly (2:1) at GUI scale 2.
 */
public final class GlyphAtlas {
    public static final int ART = 48;
    public static final int ZOOM = 1;
    public static final int CELL = ART * ZOOM;
    public static final int COLUMNS = Button.values().length;
    public static final int ROWS = PadType.values().length * 2 + 1;
    public static final int WIDTH = COLUMNS * CELL, HEIGHT = ROWS * CELL;

    /** The design grid glyphs are laid out on, and the pixels per design unit. */
    private static final int G = 24, R = ART / G;
    /** Centre of the 22 unit body, in design units. */
    private static final float C = 11f;

    private static final int OUT = 0xFF0B0C10;
    private static final int SHADOW = 0x80000000;
    private static final int LIGHT = 0xFFF2F2F2;
    private static final int DIM = 0xFF5F6571;
    private static final int ENGRAVE = 0xFF16181D;

    /** Body colours at rest: specular, top rim, upper body, lower body, bottom rim. */
    private static final int[] UP = {0xFF646B79, 0xFF474D59, 0xFF363A44, 0xFF2B2E36, 0xFF1F2228};
    /** Body colours of a pressed d-pad, which stays dark and lights only the arm. */
    private static final int[] DOWN = {0xFF15171B, 0xFF1A1C21, 0xFF2A2D35, 0xFF25282F, 0xFF363A44};
    /** A pressed button lights up in this colour unless it has its own (Xbox and PlayStation face buttons). */
    private static final int ACCENT = 0xFF8AB4F8;
    /** Symbols on a lit, pressed button. */
    private static final int INK = 0xFF111317;
    private static final int CAP = 0xFF4A505C, CAP_LOW = 0xFF3D424D, CAP_RIM = 0xFF7D8490;

    private static final int XB_A = 0xFF62C150, XB_B = 0xFFE5483D, XB_X = 0xFF3C8CE6, XB_Y = 0xFFF5C52C;
    private static final int PS_CROSS = 0xFF8AB4F8, PS_CIRCLE = 0xFFF07878, PS_SQUARE = 0xFFE893CF, PS_TRIANGLE = 0xFF45CBA8;

    // ---- symbols, # = drawn; all even sized so they centre on the body ----

    private static final String[] FACE_A = {
            "..####..", ".######.", "###..###", "##....##", "##....##",
            "########", "########", "##....##", "##....##", "##....##"};
    private static final String[] FACE_B = {
            "######..", "#######.", "##...###", "##...###", "######..",
            "#######.", "##....##", "##...###", "#######.", "######.."};
    private static final String[] FACE_X = {
            "##....##", "###..###", ".##..##.", "..####..", "...##...",
            "...##...", "..####..", ".##..##.", "###..###", "##....##"};
    private static final String[] FACE_Y = {
            "##....##", "###..###", ".##..##.", "..####..", "...##...",
            "...##...", "...##...", "...##...", "...##...", "...##..."};
    private static final String[] FACE_P = {
            "######..", "#######.", "##...###", "##....##", "##...###",
            "#######.", "######..", "##......", "##......", "##......"};

    private static final String[] PS_CROSS_ART = {
            "##......##", "###....###", ".###..###.", "..######..", "...####...",
            "...####...", "..######..", ".###..###.", "###....###", "##......##"};
    private static final String[] PS_CIRCLE_ART = {
            "...####...", ".########.", ".##....##.", "##......##", "##......##",
            "##......##", "##......##", ".##....##.", ".########.", "...####..."};
    private static final String[] PS_SQUARE_ART = {
            "##########", "##########", "##......##", "##......##", "##......##",
            "##......##", "##......##", "##......##", "##########", "##########"};
    private static final String[] PS_TRIANGLE_ART = {
            ".....##.....", "....####....", "...##..##...", "...##..##...", "..##....##..",
            "..##....##..", ".##......##.", ".##......##.", "############", "############"};

    private static final String[] VIEW = {
            "######....", "#....#....", "#...######", "#...######", "#...######",
            "###.######", "....######", "....######"};
    private static final String[] MENU = {
            "##########", "##########", "..........", "..........", "##########",
            "##########", "..........", "..........", "##########", "##########"};
    private static final String[] HOME_RING = {
            "...####...", ".########.", ".##....##.", "##......##", "##..##..##",
            "##..##..##", "##......##", ".##....##.", ".########.", "...####..."};
    private static final String[] CREATE = {
            ".####.", "##..##", "##..##", "##..##", "##..##", "##..##", "##..##", "##..##", "##..##", ".####."};
    private static final String[] MINUS = {"##########", "##########"};
    private static final String[] PLUS = {
            "....##....", "....##....", "....##....", "....##....", "##########",
            "##########", "....##....", "....##....", "....##....", "....##...."};
    private static final String[] HOUSE = {
            "....##....", "...####...", "..######..", ".########.", "##########",
            ".########.", ".###..###.", ".###..###.", ".###..###.", ".###..###."};
    private static final String[] STICK_L = {"##....", "##....", "##....", "##....", "######", "######"};
    private static final String[] STICK_R = {"#####.", "##..##", "#####.", "##.##.", "##..##", "##..##"};
    private static final String[] DOT = {".##.", "####", "####", ".##."};
    private static final String[] ARROW_UP = {".##.", "####"};
    private static final String[] ARROW_DOWN = {"####", ".##."};
    private static final String[] ARROW_LEFT = {".#", "##", "##", ".#"};
    private static final String[] ARROW_RIGHT = {"#.", "##", "##", "#."};

    /** A 6x10 font for labels, in design units, with two unit strokes. */
    private static final String[][] LABEL_FONT = new String[128][];

    static {
        LABEL_FONT['L'] = new String[]{"##....", "##....", "##....", "##....", "##....",
                "##....", "##....", "##....", "######", "######"};
        LABEL_FONT['B'] = new String[]{"#####.", "######", "##..##", "##..##", "#####.",
                "#####.", "##..##", "##..##", "######", "#####."};
        LABEL_FONT['R'] = new String[]{"#####.", "######", "##..##", "##..##", "######",
                "#####.", "##.##.", "##..##", "##..##", "##..##"};
        LABEL_FONT['T'] = new String[]{"######", "######", "..##..", "..##..", "..##..",
                "..##..", "..##..", "..##..", "..##..", "..##.."};
        LABEL_FONT['Z'] = new String[]{"######", "######", "....##", "...##.", "..##..",
                "..##..", ".##...", "##....", "######", "######"};
        LABEL_FONT['1'] = new String[]{"..##..", ".###..", "####..", "..##..", "..##..",
                "..##..", "..##..", "..##..", "######", "######"};
        LABEL_FONT['2'] = new String[]{".####.", "######", "##..##", "....##", "...###",
                "..###.", ".###..", "###...", "######", "######"};
        LABEL_FONT['3'] = new String[]{"#####.", "######", "....##", "....##", "..####",
                "..####", "....##", "....##", "######", "#####."};
    }

    private GlyphAtlas() {}

    public static int u(Button b) {
        return b.ordinal() * CELL;
    }

    public static int v(PadType t) {
        return v(t, false);
    }

    /** The row of a pad family's glyphs, at rest or pressed. */
    public static int v(PadType t, boolean pressed) {
        return ((pressed ? PadType.values().length : 0) + t.ordinal()) * CELL;
    }

    /** The cursor cell (top-left), with its hot spot at the cell's top-left corner plus (4, 3). */
    public static int cursorU() {
        return 0;
    }

    public static int cursorV() {
        return PadType.values().length * 2 * CELL;
    }

    /** Controller preview pieces, in the cursor row: a stick's base and its knob. */
    public static int stickBaseU() {
        return CELL;
    }

    public static int stickKnobU() {
        return 2 * CELL;
    }

    public static Canvas build() {
        Canvas c = new Canvas(WIDTH, HEIGHT);
        for (PadType t : PadType.values()) {
            for (Button b : Button.values()) {
                put(c, u(b), v(t, false), art(b, t, false));
                put(c, u(b), v(t, true), art(b, t, true));
            }
        }
        // The cursor and the stick preview stay smooth: they are drawn larger than a glyph.
        float k = CELL / 32f;
        c.origin(cursorU(), cursorV());
        drawCursor(c, k);
        c.origin(stickBaseU(), cursorV());
        fill(c, circle(16 * k, 16 * k, 15f * k), 0xFF1A1C21);
        fill(c, ring(16 * k, 16 * k, 15f * k, 1.5f * k), 0xFF3A3F49);
        fill(c, circle(16 * k, 16 * k, 1.5f * k), 0xFF3A3F49);
        c.origin(stickKnobU(), cursorV());
        fill(c, circle(16 * k, 16 * k, 14f * k), 0xFF0D1117);
        fill(c, circle(16 * k, 16 * k, 12f * k), LIGHT);
        c.origin(0, 0);
        return c;
    }

    /** One glyph on its own, for skin templates. */
    public static Canvas glyph(Button b, PadType t, boolean pressed) {
        Canvas c = new Canvas(CELL, CELL);
        put(c, 0, 0, art(b, t, pressed));
        return c;
    }

    /** The glyph for a button on a pad family, as {@link #ART} x {@link #ART} ARGB pixels. */
    static int[] art(Button b, PadType t, boolean pressed) {
        switch (b) {
            case A:
            case B:
            case X:
            case Y:
                return face(b, t, pressed);
            case LEFT_BUMPER:
            case RIGHT_BUMPER: {
                Art a = new Art(roundRect(0, 3, 22, 19, 5), pressed, ACCENT);
                a.label(label(b, t), 6);
                return a.px;
            }
            case LEFT_TRIGGER:
            case RIGHT_TRIGGER: {
                Art a = new Art(union(roundRect(1, 0, 21, 22, 8), rect(1, 12, 21, 22)), pressed, ACCENT);
                a.label(label(b, t), 9);
                return a.px;
            }
            case LEFT_STICK:
            case RIGHT_STICK:
                return stick(label(b, t).substring(0, 1), pressed);
            case DPAD_UP:
            case DPAD_DOWN:
            case DPAD_LEFT:
            case DPAD_RIGHT:
                return dpad(b, pressed);
            case BACK: {
                Art a = small(pressed);
                if (t == PadType.NINTENDO) a.symbol(MINUS, LIGHT);
                else if (t == PadType.PLAYSTATION) a.symbol(CREATE, LIGHT);
                else a.symbol(VIEW, LIGHT);
                return a.px;
            }
            case START: {
                Art a = small(pressed);
                a.symbol(t == PadType.NINTENDO ? PLUS : MENU, LIGHT);
                return a.px;
            }
            case GUIDE: {
                Art a = small(pressed);
                a.symbol(t == PadType.NINTENDO ? HOUSE : t == PadType.PLAYSTATION ? FACE_P : HOME_RING, LIGHT);
                return a.px;
            }
            default:
                return new int[ART * ART];
        }
    }

    /** Text printed on shoulder buttons and sticks for each family. */
    static String label(Button b, PadType t) {
        boolean ps = t == PadType.PLAYSTATION, nin = t == PadType.NINTENDO;
        switch (b) {
            case LEFT_BUMPER:
                return ps ? "L1" : nin ? "L" : "LB";
            case RIGHT_BUMPER:
                return ps ? "R1" : nin ? "R" : "RB";
            case LEFT_TRIGGER:
                return ps ? "L2" : nin ? "ZL" : "LT";
            case RIGHT_TRIGGER:
                return ps ? "R2" : nin ? "ZR" : "RT";
            case LEFT_STICK:
                return ps ? "L3" : "LS";
            case RIGHT_STICK:
                return ps ? "R3" : "RS";
            default:
                return "";
        }
    }

    private static Art small(boolean pressed) {
        return new Art(circle(C, C, 9f), pressed, ACCENT);
    }

    /** The colour a face button lights up in when pressed: its own on Xbox and PlayStation pads. */
    private static int faceColor(Button b, PadType t) {
        if (t == PadType.XBOX) return b == Button.A ? XB_A : b == Button.B ? XB_B : b == Button.X ? XB_X : XB_Y;
        if (t == PadType.PLAYSTATION) return b == Button.A ? PS_CROSS : b == Button.B ? PS_CIRCLE : b == Button.X ? PS_SQUARE : PS_TRIANGLE;
        return ACCENT;
    }

    private static int[] face(Button b, PadType t, boolean pressed) {
        int color = faceColor(b, t);
        Art a = new Art(circle(C, C, 11f), pressed, color);
        switch (t) {
            case XBOX:
                a.symbol(b == Button.A ? FACE_A : b == Button.B ? FACE_B : b == Button.X ? FACE_X : FACE_Y, color);
                break;
            case PLAYSTATION:
                if (b == Button.A) a.symbol(PS_CROSS_ART, color);
                else if (b == Button.B) a.symbol(PS_CIRCLE_ART, color);
                else if (b == Button.X) a.symbol(PS_SQUARE_ART, color);
                else a.symbol(PS_TRIANGLE_ART, color);
                break;
            case NINTENDO:
                // Nintendo prints A on the right and B at the bottom: label by position, not by GLFW name.
                a.symbol(b == Button.A ? FACE_B : b == Button.B ? FACE_A : b == Button.X ? FACE_Y : FACE_X, LIGHT);
                break;
            default: {
                // Four dots in a diamond (bottom, right, left, top), the one for this button lit.
                int[][] pos = {{9, 15}, {15, 9}, {3, 9}, {9, 3}};
                for (int i = 0; i < 4; i++) {
                    int dot = i == b.ordinal() ? a.ink(LIGHT) : pressed ? scale(ACCENT, 0.6f) : DIM;
                    a.stamp(DOT, pos[i][0], pos[i][1], dot, true);
                }
            }
        }
        return a.px;
    }

    /**
     * A thumbstick seen from a low angle, so it reads as a stick: a round base, a short stem, and a cap with L or R
     * on top. Pressed in (L3/R3), the stick sinks into the base and the cap lights up.
     */
    private static int[] stick(String letter, boolean pressed) {
        float dy = pressed ? 2f : 0f;
        Canvas.Shape base = ellipse(C, 17.5f, 11f, 4.5f);
        Canvas.Shape stem = rect(8, 12 + dy, 14, 17);
        Canvas.Shape side = union(rect(2.5f, 5.5f + dy, 19.5f, 8.5f + dy), ellipse(C, 8.5f + dy, 8.5f, 4f));
        Canvas.Shape top = ellipse(C, 5.5f + dy, 8.5f, 5f);
        Art a = new Art(union(base, stem, side, top), pressed ? 1 : 0, UP, !pressed);
        a.layer(base, OUT, UP[1], UP[3], UP[4]);
        a.layer(ellipse(C, 16.5f, 5f, 1.8f), ENGRAVE, ENGRAVE, ENGRAVE, ENGRAVE);
        a.layer(stem, OUT, CAP_LOW, CAP_LOW, UP[4]);
        int capTop = pressed ? ACCENT : CAP, capSide = pressed ? scale(ACCENT, 0.66f) : CAP_LOW;
        a.layer(side, OUT, capSide, capSide, scale(capSide, 0.75f));
        a.layer(top, OUT, pressed ? lighter(ACCENT) : CAP_RIM, capTop, capTop);
        // A glint on the cap's rim.
        int glint = pressed ? 0xFFFFFFFF : UP[0];
        a.set(5, (int) (2 + dy), glint);
        a.set(6, (int) (2 + dy), glint);
        a.set(4, (int) (3 + dy), glint);
        a.stamp(letter.equals("L") ? STICK_L : STICK_R, 8, (int) (3 + dy), pressed ? INK : LIGHT, !pressed);
        return a.px;
    }

    private static Canvas.Shape ellipse(final float cx, final float cy, final float rx, final float ry) {
        return new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                float dx = (x - cx) / rx, dy = (y - cy) / ry;
                return dx * dx + dy * dy <= 1f;
            }
        };
    }

    private static int[] dpad(Button lit, boolean pressed) {
        Canvas.Shape plus = union(roundRect(7, 0, 15, 22, 2), roundRect(0, 7, 22, 15, 2));
        // Pressed, the pad sinks but stays dark: only the pressed arm lights up, in the accent colour.
        Art a = new Art(plus, pressed ? 1 : 0, pressed ? DOWN : UP, !pressed);
        int light = pressed ? ACCENT : LIGHT, lightLow = pressed ? scale(ACCENT, 0.85f) : 0xFFD0D4DB;
        int x0 = 8, y0 = 8, x1 = 14, y1 = 14;
        if (lit == Button.DPAD_UP) y0 = 1;
        else if (lit == Button.DPAD_DOWN) y1 = 21;
        else if (lit == Button.DPAD_LEFT) x0 = 1;
        else x1 = 21;
        for (int y = 0; y < G; y++) {
            for (int x = 0; x < G; x++) {
                boolean arm = x >= x0 && x < x1 && y >= y0 && y < y1 && !(x >= 8 && x < 14 && y >= 8 && y < 14);
                // Two tones: the far end of the arm and its top half catch the light.
                boolean high = lit == Button.DPAD_UP ? y < 5 : lit == Button.DPAD_DOWN ? y < 17 : y < 11;
                if (arm && a.inner(x, y)) a.set(x, y, high ? light : lightLow);
            }
        }
        // The other arms have their arrow pressed into them.
        if (lit != Button.DPAD_UP) a.stamp(ARROW_UP, 9, 2, ENGRAVE, false);
        if (lit != Button.DPAD_DOWN) a.stamp(ARROW_DOWN, 9, 18, ENGRAVE, false);
        if (lit != Button.DPAD_LEFT) a.stamp(ARROW_LEFT, 2, 9, ENGRAVE, false);
        if (lit != Button.DPAD_RIGHT) a.stamp(ARROW_RIGHT, 18, 9, ENGRAVE, false);
        // A shallow dish in the middle.
        a.stamp(DOT, 9, 9, pressed ? DOWN[3] : UP[3], false);
        return a.px;
    }

    /** Body colours lit up in a colour, for a pressed button: shadowed at the top, bright at the bottom. */
    private static int[] litRamp(int color) {
        return new int[]{scale(color, 0.5f), scale(color, 0.62f), scale(color, 0.88f), color, lighter(color)};
    }

    /**
     * One glyph being drawn. Callers place things in design units on a {@link #G} x {@link #G} grid; the glyph is
     * rendered at {@link #ART} x {@link #ART}, {@link #R} pixels to a unit, so curves, outlines and rims are finer than
     * the grid. A lit body comes from a shape, then symbols go on it. Pressed, it sinks one unit down-right into its
     * shadow and lights up in a colour, with dark symbols.
     */
    private static final class Art {
        final int[] px = new int[ART * ART];
        /** Pixels inside a body, not on an outline. */
        final boolean[] body = new boolean[ART * ART];
        /** Lit up: symbols are drawn dark. */
        final boolean lit;
        /** How far the glyph is moved down-right, in pixels. */
        final int shift;

        Art(Canvas.Shape shape, boolean pressed, int color) {
            this(shape, pressed ? 1 : 0, pressed ? litRamp(color) : UP, !pressed);
        }

        Art(Canvas.Shape shape, int units, int[] pal, boolean shadow) {
            this.lit = pal != UP && pal != DOWN;
            this.shift = units * R;
            boolean[] in = mask(shape);
            boolean[] out = outline(in);
            int top = ART, bottom = -1;
            for (int i = 0; i < in.length; i++) {
                if (!in[i]) continue;
                top = Math.min(top, i / ART);
                bottom = Math.max(bottom, i / ART);
            }
            int mid = (top + bottom + 1) / 2;
            if (shadow) {
                for (int y = 0; y + R < ART; y++) {
                    for (int x = 0; x + R < ART; x++) {
                        if (in[y * ART + x]) px[(y + R) * ART + x + R] = SHADOW;
                    }
                }
            }
            for (int y = 0; y < ART; y++) {
                for (int x = 0; x < ART; x++) {
                    if (!in[y * ART + x]) continue;
                    int color;
                    if (out[y * ART + x]) {
                        color = OUT;
                    } else {
                        boolean up = near(out, x, y, 0, -1), down = near(out, x, y, 0, 1);
                        boolean left = near(out, x, y, -1, 0), right = near(out, x, y, 1, 0);
                        if ((up || left) && x + y < mid * 2 - 4 * R) color = pal[0];
                        else if (up || (left && y < mid)) color = pal[1];
                        else if (down || (right && y >= mid)) color = pal[4];
                        else if (y < mid - R || (y < mid && ((x + y) & 1) == 0)) color = pal[2];
                        else color = pal[3];
                    }
                    put(x, y, color);
                }
            }
        }

        /** The shape sampled at each pixel's centre. */
        private static boolean[] mask(Canvas.Shape s) {
            boolean[] in = new boolean[ART * ART];
            for (int y = 0; y < ART; y++) {
                for (int x = 0; x < ART; x++) in[y * ART + x] = s.in((x + 0.5f) / R, (y + 0.5f) / R);
            }
            return in;
        }

        /** Pixels of the shape within {@link #R} pixels of its edge, round so curves keep an even outline. */
        private static boolean[] outline(boolean[] in) {
            boolean[] out = new boolean[ART * ART];
            for (int y = 0; y < ART; y++) {
                for (int x = 0; x < ART; x++) {
                    if (!in[y * ART + x]) continue;
                    search:
                    for (int dy = -R; dy <= R; dy++) {
                        for (int dx = -R; dx <= R; dx++) {
                            if (dx * dx + dy * dy > R * R) continue;
                            if (!at(in, x + dx, y + dy)) {
                                out[y * ART + x] = true;
                                break search;
                            }
                        }
                    }
                }
            }
            return out;
        }

        /** True if the outline is within {@link #R} pixels in direction (dx, dy). */
        private static boolean near(boolean[] out, int x, int y, int dx, int dy) {
            for (int k = 1; k <= R; k++) if (at(out, x + dx * k, y + dy * k)) return true;
            return false;
        }

        private static boolean at(boolean[] in, int x, int y) {
            return x >= 0 && y >= 0 && x < ART && y < ART && in[y * ART + x];
        }

        /** Writes a pixel moved by the press, and keeps track of what is body. */
        private void put(int x, int y, int color) {
            int tx = x + shift, ty = y + shift;
            if (tx >= ART || ty >= ART) return;
            px[ty * ART + tx] = color;
            body[ty * ART + tx] = color != OUT;
        }

        /** True if the design unit at (x, y) is body, not outline. */
        boolean inner(int x, int y) {
            int tx = x * R + shift, ty = y * R + shift;
            return tx < ART && ty < ART && body[ty * ART + tx];
        }

        /** Fills the design unit at (x, y). */
        void set(int x, int y, int color) {
            for (int j = 0; j < R; j++) {
                for (int i = 0; i < R; i++) {
                    int tx = x * R + i + shift, ty = y * R + j + shift;
                    if (tx < ART && ty < ART) px[ty * ART + tx] = color;
                }
            }
        }

        /** Paints one part over the body: its own outline, a top rim, a fill and a bottom rim. */
        void layer(Canvas.Shape s, int out, int hi, int fill, int lo) {
            boolean[] in = mask(s);
            boolean[] edge = outline(in);
            for (int y = 0; y < ART; y++) {
                for (int x = 0; x < ART; x++) {
                    if (!in[y * ART + x]) continue;
                    int color = edge[y * ART + x] ? out : near(edge, x, y, 0, -1) ? hi : near(edge, x, y, 0, 1) ? lo : fill;
                    put(x, y, color);
                }
            }
        }

        /** The colour a symbol is drawn in: as given at rest, dark on a lit body. */
        int ink(int color) {
            return lit ? INK : color;
        }

        /** A symbol drawn in design units, centred on the body, two-tone, engraved when at rest. */
        void symbol(String[] art, int color) {
            int w = art[0].length(), h = art.length;
            stamp(art, Math.round(C - w / 2f), Math.round(C - h / 2f), ink(color), true);
        }

        /** Art drawn in design units with its top-left at (x0, y0), smoothed to the full resolution. */
        void stamp(String[] art, int x0, int y0, int color, boolean shaded) {
            stamp(art, x0, y0, color, shaded, 1);
        }

        /**
         * Art doubled {@code passes} times with Scale2x, which rounds corners and smooths diagonals instead of making
         * blocks, then drawn with its top-left at design unit (x0, y0). One pass makes one art cell one design unit.
         */
        void stamp(String[] art, int x0, int y0, int color, boolean shaded, int passes) {
            int w = art[0].length(), h = art.length;
            boolean[] on = new boolean[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) on[y * w + x] = art[y].charAt(x) == '#';
            }
            for (int p = 0; p < passes; p++) {
                on = scale2x(on, w, h);
                w *= 2;
                h *= 2;
            }
            int ox = x0 * R + shift, oy = y0 * R + shift;
            if (shaded && !lit) {
                // An engraved shadow just under each stroke.
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (!on[y * w + x]) continue;
                        for (int k = 1; k <= R; k++) {
                            int by = y + k;
                            if (by < h && on[by * w + x]) break;
                            int tx = ox + x, ty = oy + by;
                            if (tx < ART && ty < ART && body[ty * ART + tx]) px[ty * ART + tx] = ENGRAVE;
                        }
                    }
                }
            }
            int low = shaded && !lit ? scale(color, 0.8f) : color;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int tx = ox + x, ty = oy + y;
                    if (on[y * w + x] && tx < ART && ty < ART) px[ty * ART + tx] = y >= h * 0.6f ? low : color;
                }
            }
        }

        /** Text in the label font, centred across the glyph with its top on row y0. */
        void label(String s, int y0) {
            int w = s.length() * 8 - 2;
            int x = Math.round(C - w / 2f);
            for (int i = 0; i < s.length(); i++) {
                String[] letter = LABEL_FONT[s.charAt(i)];
                if (letter != null) stamp(letter, x, y0, ink(LIGHT), true);
                x += 8;
            }
        }
    }

    /** Scale2x (EPX): doubles a bitmap, filling a corner where both neighbours agree, so edges round off. */
    private static boolean[] scale2x(boolean[] b, int w, int h) {
        boolean[] o = new boolean[w * h * 4];
        int ow = w * 2;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean p = b[y * w + x];
                boolean a = y > 0 && b[(y - 1) * w + x], d = y < h - 1 && b[(y + 1) * w + x];
                boolean c = x > 0 && b[y * w + x - 1], r = x < w - 1 && b[y * w + x + 1];
                boolean e0 = c == a && c != d && a != r ? a : p;
                boolean e1 = a == r && a != c && r != d ? r : p;
                boolean e2 = d == c && d != r && c != a ? c : p;
                boolean e3 = r == d && r != a && d != c ? d : p;
                o[(y * 2) * ow + x * 2] = e0;
                o[(y * 2) * ow + x * 2 + 1] = e1;
                o[(y * 2 + 1) * ow + x * 2] = e2;
                o[(y * 2 + 1) * ow + x * 2 + 1] = e3;
            }
        }
        return o;
    }

    /** The colour with red, green and blue multiplied by {@code k}. */
    private static int scale(int argb, float k) {
        int r = Math.round(((argb >> 16) & 255) * k), g = Math.round(((argb >> 8) & 255) * k), b = Math.round((argb & 255) * k);
        return (argb & 0xFF000000) | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    /** The colour a third of the way to white. */
    private static int lighter(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return (argb & 0xFF000000) | ((r + (255 - r) / 3) << 16) | ((g + (255 - g) / 3) << 8) | (b + (255 - b) / 3);
    }

    /** Copies pixel art into the atlas, each art pixel {@link #ZOOM} x {@link #ZOOM} atlas pixels. */
    private static void put(Canvas c, int u, int v, int[] art) {
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                c.argb[(v + y) * c.width + u + x] = art[(y / ZOOM) * ART + x / ZOOM];
            }
        }
    }

    private static void fill(Canvas c, Canvas.Shape s, int color) {
        c.fill(s, color, 0, 0, CELL, CELL);
    }

    private static void drawCursor(Canvas c, float k) {
        float[] arrow = {4, 3, 4, 24, 9.2f, 19.2f, 12.8f, 27.2f, 16.6f, 25.4f, 13.2f, 17.6f, 20.2f, 17.6f};
        // Scaled about the tip, so the hot spot stays at (4, 3).
        for (int i = 0; i < arrow.length; i += 2) {
            arrow[i] = 4 + (arrow[i] - 4) * k;
            arrow[i + 1] = 3 + (arrow[i + 1] - 3) * k;
        }
        // A soft shadow down and to the right, a dark outline, then the white arrow.
        float[] shadow = new float[arrow.length];
        for (int i = 0; i < arrow.length; i += 2) {
            shadow[i] = arrow[i] + 1.6f * k;
            shadow[i + 1] = arrow[i + 1] + 2f * k;
        }
        fill(c, polygon(grow(shadow, 2.4f * k)), 0x26000000);
        fill(c, polygon(grow(shadow, 1.4f * k)), 0x30000000);
        fill(c, polygon(grow(arrow, 1.5f * k)), 0xFF0D1117);
        fill(c, polygon(arrow), LIGHT);
    }

    /** Pushes each point away from the shape's centre, for an outline. */
    private static float[] grow(float[] pts, float by) {
        float cx = 0, cy = 0;
        int n = pts.length / 2;
        for (int i = 0; i < n; i++) {
            cx += pts[i * 2];
            cy += pts[i * 2 + 1];
        }
        cx /= n;
        cy /= n;
        float[] out = new float[pts.length];
        for (int i = 0; i < n; i++) {
            float dx = pts[i * 2] - cx, dy = pts[i * 2 + 1] - cy;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            out[i * 2] = pts[i * 2] + dx / len * by;
            out[i * 2 + 1] = pts[i * 2 + 1] + dy / len * by;
        }
        return out;
    }
}
