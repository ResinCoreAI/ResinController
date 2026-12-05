// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

/** Deadzones and response curves for analog sticks. */
public final class StickMath {
    private StickMath() {}

    /**
     * Applies a radial deadzone (the stick's distance from the centre, so diagonals aren't cut) and rescales the rest
     * to 0..1, then bends it with {@code curve} (1 = linear, 2 = gentle near the centre). Writes into {@code out}.
     */
    public static void shape(float x, float y, float deadzone, float curve, float[] out) {
        float len = (float) Math.sqrt(x * x + y * y);
        if (len <= deadzone || len == 0f) {
            out[0] = 0f;
            out[1] = 0f;
            return;
        }
        float clamped = Math.min(1f, len);
        float scaled = (clamped - deadzone) / (1f - deadzone);
        float bent = (float) Math.pow(scaled, curve);
        out[0] = x / len * bent;
        out[1] = y / len * bent;
    }

    /** One axis with a deadzone and rescale, for triggers and single-axis use. */
    public static float axis(float v, float deadzone) {
        float a = Math.abs(v);
        if (a <= deadzone) return 0f;
        return Math.signum(v) * Math.min(1f, (a - deadzone) / (1f - deadzone));
    }
}
