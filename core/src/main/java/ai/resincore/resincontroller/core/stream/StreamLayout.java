// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.stream;

import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import java.util.Locale;
import java.util.Properties;

/**
 * Where each button sits on the stream overlay's controller picture, on a {@link #W} x {@link #H} grid (GUI pixels
 * at size 1). Xbox and Nintendo pads put the left stick above the D-pad, PlayStation pads put the sticks side by side
 * at the bottom. A custom skin can move any button with a {@code layout.properties} file.
 */
public final class StreamLayout {
    public static final int W = 120, H = 80;

    /** Per button: centre x, centre y, size. */
    private final float[][] places = new float[Button.values().length][];

    private StreamLayout() {}

    public static StreamLayout standard(PadType type) {
        StreamLayout l = new StreamLayout();
        l.set(Button.LEFT_TRIGGER, 22, 7, 10);
        l.set(Button.RIGHT_TRIGGER, 98, 7, 10);
        l.set(Button.LEFT_BUMPER, 22, 19, 10);
        l.set(Button.RIGHT_BUMPER, 98, 19, 10);
        l.set(Button.Y, 90, 30, 9);
        l.set(Button.X, 82, 38, 9);
        l.set(Button.B, 98, 38, 9);
        l.set(Button.A, 90, 46, 9);
        if (type == PadType.PLAYSTATION) {
            l.dpad(30, 38);
            l.set(Button.LEFT_STICK, 45, 59, 18);
            l.set(Button.RIGHT_STICK, 75, 59, 18);
            l.set(Button.BACK, 46, 30, 7);
            l.set(Button.START, 74, 30, 7);
            l.set(Button.GUIDE, 60, 44, 8);
        } else {
            l.set(Button.LEFT_STICK, 30, 38, 18);
            l.dpad(44, 58);
            l.set(Button.RIGHT_STICK, 76, 58, 18);
            l.set(Button.BACK, 51, 36, 7);
            l.set(Button.GUIDE, 60, 29, 9);
            l.set(Button.START, 69, 36, 7);
        }
        return l;
    }

    private void dpad(float cx, float cy) {
        set(Button.DPAD_UP, cx, cy - 7, 8);
        set(Button.DPAD_DOWN, cx, cy + 7, 8);
        set(Button.DPAD_LEFT, cx - 7, cy, 8);
        set(Button.DPAD_RIGHT, cx + 7, cy, 8);
    }

    private void set(Button b, float x, float y, float size) {
        places[b.ordinal()] = new float[]{x, y, size};
    }

    /** {centre x, centre y, size} of a button on the grid. */
    public float[] place(Button b) {
        return places[b.ordinal()];
    }

    /** Moves buttons as a skin's layout file says: {@code a = 90, 46, 9} (centre x, centre y, optional size). */
    public StreamLayout with(Properties p) {
        StreamLayout l = new StreamLayout();
        for (Button b : Button.values()) {
            float[] base = places[b.ordinal()];
            l.places[b.ordinal()] = base.clone();
            String v = p.getProperty(b.id);
            if (v == null) continue;
            String[] parts = v.split(",");
            try {
                if (parts.length >= 2) {
                    l.places[b.ordinal()][0] = clamp(Float.parseFloat(parts[0].trim()), 0, W);
                    l.places[b.ordinal()][1] = clamp(Float.parseFloat(parts[1].trim()), 0, H);
                }
                if (parts.length >= 3) l.places[b.ordinal()][2] = clamp(Float.parseFloat(parts[2].trim()), 2, 40);
            } catch (NumberFormatException ignored) {
                // keep the standard place
            }
        }
        return l;
    }

    /** The layout as a skin's layout file, to start a custom skin from. */
    public String describe() {
        StringBuilder s = new StringBuilder();
        for (Button b : Button.values()) {
            float[] p = places[b.ordinal()];
            s.append(b.id).append(" = ").append(num(p[0])).append(", ").append(num(p[1])).append(", ").append(num(p[2])).append('\n');
        }
        return s.toString();
    }

    private static String num(float v) {
        return v == Math.round(v) ? Integer.toString(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static float clamp(float v, float min, float max) {
        return Float.isNaN(v) ? min : Math.max(min, Math.min(max, v));
    }

    public static boolean isStick(Button b) {
        return b == Button.LEFT_STICK || b == Button.RIGHT_STICK;
    }
}
