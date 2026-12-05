// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

/** Screen directions; y grows downwards like screen coordinates. */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    public final int dx, dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** The direction a stick points in, or null inside the threshold. */
    public static Direction of(float x, float y, float threshold) {
        if (Math.abs(x) < threshold && Math.abs(y) < threshold) return null;
        if (Math.abs(x) > Math.abs(y)) return x > 0 ? RIGHT : LEFT;
        return y > 0 ? DOWN : UP;
    }
}
