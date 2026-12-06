// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.config;

import ai.resincore.resincontroller.core.input.Button;

/** Where the in-game guide goes: split over both sides like the controller's hands, or all on one side. */
public enum GuideLayout {
    SPLIT,
    LEFT,
    RIGHT;

    /** True when this button sits on the controller's left half (left trigger, bumper and stick, D-pad, View). */
    public static boolean leftHand(Button b) {
        switch (b) {
            case LEFT_TRIGGER:
            case LEFT_BUMPER:
            case LEFT_STICK:
            case BACK:
            case DPAD_UP:
            case DPAD_DOWN:
            case DPAD_LEFT:
            case DPAD_RIGHT:
                return true;
            default:
                return false;
        }
    }

    /** Which panel (0 left, 1 right) shows a row whose first button is {@code b}. */
    public int side(Button b) {
        if (this == LEFT) return 0;
        if (this == RIGHT) return 1;
        return leftHand(b) ? 0 : 1;
    }

    /**
     * A panel's position along one axis: {@code frac} 0 puts it against the start edge, 1 against the end edge, so the
     * place stays the same whatever the panel's or the screen's size.
     */
    public static int place(float frac, int screen, int size, int margin) {
        float room = Math.max(0, screen - 2 * margin - size);
        return margin + Math.round(Math.max(0f, Math.min(1f, frac)) * room);
    }

    /** The inverse of {@link #place}: the fraction that puts a panel's start edge at {@code pos}. */
    public static float frac(float pos, int screen, int size, int margin) {
        float room = screen - 2 * margin - size;
        if (room <= 0) return 0.5f;
        return Math.max(0f, Math.min(1f, (pos - margin) / room));
    }
}
