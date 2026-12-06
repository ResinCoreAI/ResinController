// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.glyph;

import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import static ai.resincore.resincontroller.core.glyph.Canvas.circle;
import static ai.resincore.resincontroller.core.glyph.Canvas.minus;
import static ai.resincore.resincontroller.core.glyph.Canvas.polygon;
import static ai.resincore.resincontroller.core.glyph.Canvas.rect;
import static ai.resincore.resincontroller.core.glyph.Canvas.ring;
import static ai.resincore.resincontroller.core.glyph.Canvas.roundRect;
import static ai.resincore.resincontroller.core.glyph.Canvas.segment;
import static ai.resincore.resincontroller.core.glyph.Canvas.union;

/**
 * Every button glyph for every pad family, drawn in code into one image: one column per {@link Button}, one row per
 * {@link PadType}, and a last row for the cursor. Each cell is {@link #CELL} pixels square.
 */
public final class GlyphAtlas {
    public static final int CELL = 32;
    public static final int COLUMNS = Button.values().length;
    public static final int ROWS = PadType.values().length + 1;
    public static final int WIDTH = COLUMNS * CELL, HEIGHT = ROWS * CELL;

    private static final int BODY = 0xEE24262B;
    private static final int EDGE = 0xFF5A5F69;
    private static final int LIGHT = 0xFFF2F2F2;
    private static final int DIM = 0xFF7D828C;
    private static final int CAP = 0xFF454B56;
    private static final int ARROW = 0xFFB9BDC6;

    private static final int XB_A = 0xFF62C150, XB_B = 0xFFE5483D, XB_X = 0xFF3C8CE6, XB_Y = 0xFFF5C52C;
    private static final int PS_CROSS = 0xFF8AB4F8, PS_CIRCLE = 0xFFF07878, PS_SQUARE = 0xFFE893CF, PS_TRIANGLE = 0xFF45CBA8;

    private GlyphAtlas() {}

    public static int u(Button b) {
        return b.ordinal() * CELL;
    }

    public static int v(PadType t) {
        return t.ordinal() * CELL;
    }

    /** The cursor cell (top-left), with its hot spot at the cell's top-left corner plus (4, 3). */
    public static int cursorU() {
        return 0;
    }

    public static int cursorV() {
        return PadType.values().length * CELL;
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
                c.origin(u(b), v(t));
                draw(c, b, t);
            }
        }
        c.origin(cursorU(), cursorV());
        drawCursor(c);
        c.origin(stickBaseU(), cursorV());
        fill(c, circle(16, 16, 15f), 0xFF1A1C21);
        fill(c, ring(16, 16, 15f, 1.5f), 0xFF3A3F49);
        fill(c, circle(16, 16, 1.5f), 0xFF3A3F49);
        c.origin(stickKnobU(), cursorV());
        fill(c, circle(16, 16, 14f), 0xFF0D1117);
        fill(c, circle(16, 16, 12f), LIGHT);
        c.origin(0, 0);
        return c;
    }

    private static void fill(Canvas c, Canvas.Shape s, int color) {
        c.fill(s, color, 0, 0, CELL, CELL);
    }

    private static void draw(Canvas c, Button b, PadType t) {
        switch (b) {
            case A:
            case B:
            case X:
            case Y:
                face(c, b, t);
                break;
            case LEFT_BUMPER:
            case RIGHT_BUMPER:
                bumper(c, label(b, t));
                break;
            case LEFT_TRIGGER:
            case RIGHT_TRIGGER:
                trigger(c, label(b, t));
                break;
            case LEFT_STICK:
            case RIGHT_STICK:
                stick(c, label(b, t));
                break;
            case DPAD_UP:
            case DPAD_DOWN:
            case DPAD_LEFT:
            case DPAD_RIGHT:
                dpad(c, b);
                break;
            case BACK:
                back(c, t);
                break;
            case START:
                start(c, t);
                break;
            case GUIDE:
                guide(c, t);
                break;
            default:
                break;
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

    private static void face(Canvas c, Button b, PadType t) {
        fill(c, circle(16, 16, 14.5f), BODY);
        fill(c, ring(16, 16, 14.5f, 1.5f), EDGE);
        switch (t) {
            case XBOX: {
                int color = b == Button.A ? XB_A : b == Button.B ? XB_B : b == Button.X ? XB_X : XB_Y;
                fill(c, ring(16, 16, 14.5f, 1.5f), color);
                fill(c, PixelFont.centred(b.name(), 16, 16, 2.4f), color);
                break;
            }
            case PLAYSTATION:
                if (b == Button.A) {
                    fill(c, union(segment(9.5f, 9.5f, 22.5f, 22.5f, 3f), segment(22.5f, 9.5f, 9.5f, 22.5f, 3f)), PS_CROSS);
                } else if (b == Button.B) {
                    fill(c, ring(16, 16, 7.5f, 2.8f), PS_CIRCLE);
                } else if (b == Button.X) {
                    fill(c, minus(rect(9, 9, 23, 23), rect(11.8f, 11.8f, 20.2f, 20.2f)), PS_SQUARE);
                } else {
                    fill(c, union(segment(16, 8.5f, 8.5f, 21.5f, 2.8f), segment(16, 8.5f, 23.5f, 21.5f, 2.8f),
                            segment(8.5f, 21.5f, 23.5f, 21.5f, 2.8f)), PS_TRIANGLE);
                }
                break;
            case NINTENDO: {
                // Nintendo prints A on the right and B at the bottom: label by position, not by GLFW name.
                String letter = b == Button.A ? "B" : b == Button.B ? "A" : b == Button.X ? "Y" : "X";
                fill(c, PixelFont.centred(letter, 16, 16, 2.4f), LIGHT);
                break;
            }
            default: {
                // Four dots in a diamond, the one for this button lit.
                float[][] pos = {{16, 23}, {23, 16}, {9, 16}, {16, 9}};
                for (int i = 0; i < 4; i++) {
                    boolean lit = i == b.ordinal();
                    fill(c, circle(pos[i][0], pos[i][1], lit ? 4f : 2.6f), lit ? LIGHT : DIM);
                }
            }
        }
    }

    private static void bumper(Canvas c, String text) {
        fill(c, roundRect(1, 7, 31, 25, 5), BODY);
        fill(c, minus(roundRect(1, 7, 31, 25, 5), roundRect(2.5f, 8.5f, 29.5f, 23.5f, 3.5f)), EDGE);
        fill(c, PixelFont.centred(text, 16, 16, 2f), LIGHT);
    }

    private static void trigger(Canvas c, String text) {
        Canvas.Shape body = union(roundRect(3, 2, 29, 30, 9), rect(3, 16, 29, 30));
        Canvas.Shape inner = union(roundRect(4.5f, 3.5f, 27.5f, 28.5f, 7.5f), rect(4.5f, 16, 27.5f, 28.5f));
        fill(c, body, BODY);
        fill(c, minus(body, inner), EDGE);
        fill(c, PixelFont.centred(text, 16, 17, 2f), LIGHT);
    }

    /** A thumbstick seen from above: the well with four arrows, the raised cap with its grip ring, and L or R. */
    private static void stick(Canvas c, String text) {
        fill(c, circle(16, 16, 14.5f), BODY);
        fill(c, ring(16, 16, 14.5f, 1.5f), EDGE);
        // Arrows in the well, pointing out: the stick moves every way.
        fill(c, union(polygon(16, 2.8f, 12.6f, 6.4f, 19.4f, 6.4f), polygon(16, 29.2f, 12.6f, 25.6f, 19.4f, 25.6f),
                polygon(2.8f, 16, 6.4f, 12.6f, 6.4f, 19.4f), polygon(29.2f, 16, 25.6f, 12.6f, 25.6f, 19.4f)), ARROW);
        // The raised cap: a shadow around it, then the cap with its grip ring.
        fill(c, circle(16, 16, 10.6f), 0xFF121418);
        fill(c, circle(16, 16, 9.2f), CAP);
        fill(c, ring(16, 16, 9.2f, 1.6f), LIGHT);
        fill(c, PixelFont.centred(text.substring(0, 1), 16, 16, 1.5f), LIGHT);
    }

    private static void dpad(Canvas c, Button lit) {
        Canvas.Shape plus = union(roundRect(11, 1.5f, 21, 30.5f, 2.5f), roundRect(1.5f, 11, 30.5f, 21, 2.5f));
        fill(c, plus, BODY);
        Canvas.Shape inner = union(roundRect(12.5f, 3, 19.5f, 29, 1.5f), roundRect(3, 12.5f, 29, 19.5f, 1.5f));
        fill(c, minus(plus, inner), EDGE);
        Canvas.Shape arm;
        switch (lit) {
            case DPAD_UP:
                arm = roundRect(12.5f, 3, 19.5f, 12, 1.5f);
                break;
            case DPAD_DOWN:
                arm = roundRect(12.5f, 20, 19.5f, 29, 1.5f);
                break;
            case DPAD_LEFT:
                arm = roundRect(3, 12.5f, 12, 19.5f, 1.5f);
                break;
            default:
                arm = roundRect(20, 12.5f, 29, 19.5f, 1.5f);
                break;
        }
        fill(c, arm, LIGHT);
    }

    private static void smallButton(Canvas c) {
        fill(c, circle(16, 16, 12.5f), BODY);
        fill(c, ring(16, 16, 12.5f, 1.5f), EDGE);
    }

    private static void back(Canvas c, PadType t) {
        smallButton(c);
        switch (t) {
            case NINTENDO:
                fill(c, PixelFont.centred("-", 16, 16, 2.2f), LIGHT);
                break;
            case PLAYSTATION:
                // A narrow upright pill, like a "create" button.
                fill(c, minus(roundRect(12.5f, 8, 19.5f, 24, 3.5f), roundRect(14.3f, 9.8f, 17.7f, 22.2f, 1.7f)), LIGHT);
                break;
            default:
                // Two overlapping windows.
                fill(c, minus(rect(9, 10, 19, 18), rect(10.8f, 11.8f, 17.2f, 16.2f)), LIGHT);
                fill(c, rect(13, 14, 23, 22), LIGHT);
                break;
        }
    }

    private static void start(Canvas c, PadType t) {
        smallButton(c);
        if (t == PadType.NINTENDO) {
            fill(c, PixelFont.centred("+", 16, 16, 2.2f), LIGHT);
            return;
        }
        fill(c, union(rect(10, 10.5f, 22, 12.5f), rect(10, 15, 22, 17), rect(10, 19.5f, 22, 21.5f)), LIGHT);
    }

    private static void guide(Canvas c, PadType t) {
        smallButton(c);
        if (t == PadType.NINTENDO) {
            // A house for Home.
            fill(c, union(polygon(16, 8, 24, 15, 8, 15), rect(10.5f, 15, 21.5f, 23)), LIGHT);
            fill(c, rect(14.5f, 18, 17.5f, 23), BODY);
        } else if (t == PadType.PLAYSTATION) {
            fill(c, PixelFont.centred("P", 16, 16, 2f), LIGHT);
        } else {
            fill(c, ring(16, 16, 7, 2f), LIGHT);
            fill(c, circle(16, 16, 2.5f), LIGHT);
        }
    }

    private static void drawCursor(Canvas c) {
        float[] arrow = {4, 3, 4, 24, 9.2f, 19.2f, 12.8f, 27.2f, 16.6f, 25.4f, 13.2f, 17.6f, 20.2f, 17.6f};
        // A soft shadow down and to the right, a dark outline, then the white arrow.
        float[] shadow = new float[arrow.length];
        for (int i = 0; i < arrow.length; i += 2) {
            shadow[i] = arrow[i] + 1.6f;
            shadow[i + 1] = arrow[i + 1] + 2f;
        }
        fill(c, polygon(grow(shadow, 2.4f)), 0x26000000);
        fill(c, polygon(grow(shadow, 1.4f)), 0x30000000);
        fill(c, polygon(grow(arrow, 1.5f)), 0xFF0D1117);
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
