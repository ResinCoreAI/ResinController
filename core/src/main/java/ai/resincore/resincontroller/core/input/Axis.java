// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

/** Gamepad axes in GLFW order. Sticks go from -1 to 1 (down and right are positive), triggers from -1 (released) to 1. */
public enum Axis {
    LEFT_X,
    LEFT_Y,
    RIGHT_X,
    RIGHT_Y,
    LEFT_TRIGGER,
    RIGHT_TRIGGER;

    public static final int COUNT = 6;
}
