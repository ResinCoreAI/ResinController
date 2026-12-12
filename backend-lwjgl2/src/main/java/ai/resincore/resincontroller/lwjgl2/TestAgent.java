// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

/**
 * Dev test runs only ({@code -javaagent}): starts the {@link TestWindow} watcher before the game does anything, so the
 * game window is hidden within milliseconds of being created instead of after the mod loader reaches the mod.
 */
public final class TestAgent {
    private TestAgent() {}

    public static void premain(String args) {
        TestWindow.hideSoon();
    }
}
