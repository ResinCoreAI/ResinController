// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

/**
 * A mouse pointer driven by a stick. Speed grows with how far the stick is pushed (squared, for precision near the
 * centre) and with how long it has been pushed, so crossing a big screen stays quick.
 */
public final class VirtualCursor {
    /** Screen units per second at full tilt, before acceleration. */
    public static final float BASE_SPEED = 240f;

    private float x, y;
    private float heldSeconds;

    public void set(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    /**
     * Moves by a shaped stick reading (already through the deadzone). Returns whether the cursor moved.
     * {@code speed} is the player's multiplier; bounds keep it inside the screen.
     */
    public boolean move(float sx, float sy, float seconds, float speed, float width, float height) {
        float mag = (float) Math.sqrt(sx * sx + sy * sy);
        if (mag <= 0f) {
            heldSeconds = 0f;
            return false;
        }
        heldSeconds = Math.min(heldSeconds + seconds, 2f);
        float accel = 1f + Math.max(0f, heldSeconds - 0.35f) * 0.9f;
        float v = BASE_SPEED * speed * accel * mag;
        float nx = clamp(x + sx / mag * v * mag * seconds, 0f, width - 1f);
        float ny = clamp(y + sy / mag * v * mag * seconds, 0f, height - 1f);
        boolean moved = nx != x || ny != y;
        x = nx;
        y = ny;
        return moved;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
