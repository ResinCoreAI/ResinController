// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

import java.util.List;

/** Where gamepad readings come from: GLFW on LWJGL 3 games, something else on older ones, a script in tests. */
public interface GamepadBackend {
    String name();

    /** Gamepads connected right now. Called once per frame; must be cheap. */
    List<PadInfo> pads();

    /** Reads one pad into {@code out}. Returns false (and leaves {@code out} cleared) if it is gone. */
    boolean read(int padId, GamepadState out);

    /** Sets the pad's motors, 0 to 1 each (low frequency = left/heavy, high frequency = right/light). */
    void rumble(int padId, float lowFrequency, float highFrequency);

    /** Whether {@link #rumble} does anything for this pad. */
    boolean canRumble(int padId);
}
