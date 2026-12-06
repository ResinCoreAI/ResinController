// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.stream;

import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import java.util.Locale;
import java.util.Properties;

/**
 * Where each button sits on the stream overlay's controller picture, on a {@link #W} x {@link #H} grid (GUI pixels
 * at size 1). Xbox and Nintendo pads put the left stick above the D-pad, PlayStation pads put the D-pad and face
 * buttons level and the sticks side by side below. A custom skin can move any button with a {@code layout.properties} file.
 */
public final class StreamLayout {
    public static final int W = 120, H = 100;

    /** Per button: centre x, centre y, size. */
    private final float[][] places = new float[Button.values().length][];

    private StreamLayout() {}

    public static StreamLayout standard(PadType type) {
        return standard(StreamParts.family(type));
    }

    /** The places on one of the built-in looks ({@link StreamParts#FAMILIES}), as its pictures were drawn. */
    public static StreamLayout standard(String family) {
        StreamLayout l = fallback("playstation".equals(family) ? PadType.PLAYSTATION : PadType.XBOX);
        for (Button b : Button.values()) {
            float[] p = StreamParts.place(family, b);
            if (p != null) l.places[b.ordinal()] = p;
        }
        return l;
    }

    /** Places to fall back on if the pictures' places can't be read. */
    private static StreamLayout fallback(PadType type) {
        StreamLayout l = new StreamLayout();
        // Matches the built-in pictures (StreamParts): shoulders on top, then the face of the pad.
        if (type == PadType.PLAYSTATION) {
            l.shoulders(26);
            l.dpad(22.6f, 43, 6.4f, 6.8f);
            l.face(97.4f, 43);
            l.set(Button.LEFT_STICK, 42, 62, 14);
            l.set(Button.RIGHT_STICK, 78, 62, 14);
            l.set(Button.BACK, 32.4f, 27, 4.4f);
            l.set(Button.START, 87.6f, 27, 4.4f);
            l.set(Button.GUIDE, 60, 66.5f, 6);
        } else {
            l.shoulders(27);
            l.dpad(45, 62, 5.6f, 5.6f);
            l.face(89, 42);
            l.set(Button.LEFT_STICK, 31, 42, 14);
            l.set(Button.RIGHT_STICK, 75, 62, 14);
            l.set(Button.BACK, 51, 42, 4.8f);
            l.set(Button.START, 69, 42, 4.8f);
            l.set(Button.GUIDE, 60, 28.5f, 8.8f);
        }
        return l;
    }

    private void shoulders(float x) {
        set(Button.LEFT_TRIGGER, x, 10, 9);
        set(Button.RIGHT_TRIGGER, W - x, 10, 9);
        set(Button.LEFT_BUMPER, x, 19, 8);
        set(Button.RIGHT_BUMPER, W - x, 19, 8);
    }

    private void face(float cx, float cy) {
        float gap = 8.2f, size = 7.8f;
        set(Button.Y, cx, cy - gap, size);
        set(Button.X, cx - gap, cy, size);
        set(Button.B, cx + gap, cy, size);
        set(Button.A, cx, cy + gap, size);
    }

    private void dpad(float cx, float cy, float arm, float size) {
        set(Button.DPAD_UP, cx, cy - arm, size);
        set(Button.DPAD_DOWN, cx, cy + arm, size);
        set(Button.DPAD_LEFT, cx - arm, cy, size);
        set(Button.DPAD_RIGHT, cx + arm, cy, size);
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
