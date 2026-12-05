// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

import java.util.Arrays;

/** One reading of a gamepad: the raw buttons and axes, in GLFW's layout. */
public final class GamepadState {
    public final boolean[] buttons = new boolean[Button.DIGITAL];
    public final float[] axes = new float[Axis.COUNT];

    public GamepadState() {
        clear();
    }

    public void clear() {
        Arrays.fill(buttons, false);
        Arrays.fill(axes, 0f);
        // Released triggers read -1 in GLFW.
        axes[Axis.LEFT_TRIGGER.ordinal()] = -1f;
        axes[Axis.RIGHT_TRIGGER.ordinal()] = -1f;
    }

    public void copyFrom(GamepadState other) {
        System.arraycopy(other.buttons, 0, buttons, 0, buttons.length);
        System.arraycopy(other.axes, 0, axes, 0, axes.length);
    }

    public float axis(Axis a) {
        return axes[a.ordinal()];
    }

    public void setAxis(Axis a, float value) {
        axes[a.ordinal()] = value;
    }

    /** A trigger from 0 (released) to 1 (fully pulled). */
    public float trigger(Axis a) {
        return Math.max(0f, Math.min(1f, (axes[a.ordinal()] + 1f) / 2f));
    }

    public void setTrigger(Axis a, float pulled) {
        axes[a.ordinal()] = pulled * 2f - 1f;
    }

    public boolean down(Button b, float triggerThreshold) {
        if (b == Button.LEFT_TRIGGER) return trigger(Axis.LEFT_TRIGGER) >= triggerThreshold;
        if (b == Button.RIGHT_TRIGGER) return trigger(Axis.RIGHT_TRIGGER) >= triggerThreshold;
        return buttons[b.glfw];
    }

    public void set(Button b, boolean down) {
        if (b == Button.LEFT_TRIGGER) setTrigger(Axis.LEFT_TRIGGER, down ? 1f : 0f);
        else if (b == Button.RIGHT_TRIGGER) setTrigger(Axis.RIGHT_TRIGGER, down ? 1f : 0f);
        else buttons[b.glfw] = down;
    }
}
