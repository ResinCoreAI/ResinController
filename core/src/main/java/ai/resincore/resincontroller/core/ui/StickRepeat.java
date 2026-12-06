// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

/**
 * Turns a stick into direction presses for menu navigation: one press when it is pushed, then repeats after a short
 * delay, faster when the stick is pushed all the way. It lets go a little later than it engages, so a stick resting
 * near the threshold doesn't flicker.
 */
public final class StickRepeat {
    private static final float ENGAGE = 0.5f, RELEASE = 0.35f, FULL = 0.9f;
    private static final long DELAY = 320, INTERVAL = 130, FAST_INTERVAL = 70;

    private Direction held;
    private long next;

    /** The direction to move this frame, or null. {@code y} grows downwards. */
    public Direction update(float x, float y, long nowMillis) {
        float m = Math.max(Math.abs(x), Math.abs(y));
        Direction d = Direction.of(x, y, held == null ? ENGAGE : RELEASE);
        if (d == null) {
            held = null;
            return null;
        }
        if (d != held) {
            held = d;
            next = nowMillis + DELAY;
            return d;
        }
        if (nowMillis >= next) {
            next = nowMillis + (m >= FULL ? FAST_INTERVAL : INTERVAL);
            return d;
        }
        return null;
    }

    public void reset() {
        held = null;
    }
}
