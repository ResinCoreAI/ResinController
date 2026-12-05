// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.binding;

/** Where the player is: each context has its own bindings, so one button can do different things in each. */
public enum Context {
    /** Playing, no screen open. */
    GAME,
    /** A menu or container screen is open. */
    SCREEN,
    /** The on-screen keyboard is open over a screen. */
    KEYBOARD
}
