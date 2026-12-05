// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

/**
 * Gamepad buttons by position, in GLFW's gamepad order (GLFW_GAMEPAD_BUTTON_A = 0 ... DPAD_LEFT = 14):
 * {@link #A} is the bottom face button whatever its printed label is. The two triggers are analog axes in
 * GLFW; here they also count as buttons once pulled past the trigger threshold, so they can be bound.
 */
public enum Button {
    A("a", 0),
    B("b", 1),
    X("x", 2),
    Y("y", 3),
    LEFT_BUMPER("lb", 4),
    RIGHT_BUMPER("rb", 5),
    BACK("back", 6),
    START("start", 7),
    GUIDE("guide", 8),
    LEFT_STICK("ls", 9),
    RIGHT_STICK("rs", 10),
    DPAD_UP("up", 11),
    DPAD_RIGHT("right", 12),
    DPAD_DOWN("down", 13),
    DPAD_LEFT("left", 14),
    LEFT_TRIGGER("lt", -1),
    RIGHT_TRIGGER("rt", -1);

    /** Number of real (digital) buttons GLFW reports. */
    public static final int DIGITAL = 15;

    public final String id;
    /** GLFW gamepad button index, or -1 for the triggers. */
    public final int glfw;

    Button(String id, int glfw) {
        this.id = id;
        this.glfw = glfw;
    }

    public boolean isTrigger() {
        return glfw < 0;
    }

    public boolean isDpad() {
        return this == DPAD_UP || this == DPAD_DOWN || this == DPAD_LEFT || this == DPAD_RIGHT;
    }

    public static Button byId(String id) {
        for (Button b : values()) if (b.id.equalsIgnoreCase(id)) return b;
        return null;
    }
}
