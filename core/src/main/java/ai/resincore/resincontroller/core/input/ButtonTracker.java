// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

/**
 * Turns successive readings into presses, releases, hold times and auto-repeat. Times are in nanoseconds from any
 * fixed origin ({@link System#nanoTime()} in the game, made-up values in tests).
 */
public final class ButtonTracker {
    private static final int N = Button.values().length;

    private final boolean[] down = new boolean[N];
    private final boolean[] was = new boolean[N];
    private final long[] since = new long[N];
    private final long[] nextRepeat = new long[N];
    /** Swallowed until released: the press that opened a screen must not also click inside it. */
    private final boolean[] blocked = new boolean[N];
    private long now;

    public void update(GamepadState s, float triggerThreshold, long nowNanos) {
        now = nowNanos;
        for (Button b : Button.values()) {
            int i = b.ordinal();
            was[i] = down[i];
            down[i] = s.down(b, triggerThreshold);
            if (down[i] && !was[i]) {
                since[i] = now;
                nextRepeat[i] = 0L;
            }
            if (!down[i]) blocked[i] = false;
        }
    }

    public boolean down(Button b) {
        return down[b.ordinal()] && !blocked[b.ordinal()];
    }

    public boolean pressed(Button b) {
        int i = b.ordinal();
        return down[i] && !was[i] && !blocked[i];
    }

    public boolean released(Button b) {
        int i = b.ordinal();
        return !down[i] && was[i];
    }

    public long heldMillis(Button b) {
        return down[b.ordinal()] ? (now - since[b.ordinal()]) / 1_000_000L : 0L;
    }

    /** True on the press, then again every {@code intervalMs} once held for {@code delayMs}. */
    public boolean repeat(Button b, int delayMs, int intervalMs) {
        int i = b.ordinal();
        if (!down[i] || blocked[i]) return false;
        if (!was[i]) return true;
        long held = (now - since[i]) / 1_000_000L;
        if (held < delayMs) return false;
        if (nextRepeat[i] == 0L || now >= nextRepeat[i]) {
            nextRepeat[i] = now + intervalMs * 1_000_000L;
            return true;
        }
        return false;
    }

    /** Ignores every button held right now until it is released. */
    public void blockHeld() {
        for (int i = 0; i < N; i++) if (down[i]) blocked[i] = true;
    }

    public boolean anyDown() {
        for (int i = 0; i < N; i++) if (down[i]) return true;
        return false;
    }

    public boolean anyPressed() {
        for (int i = 0; i < N; i++) if (down[i] && !was[i]) return true;
        return false;
    }

    /** The first button pressed this update, for "press a button" prompts. */
    public Button firstPressed() {
        for (Button b : Button.values()) if (down[b.ordinal()] && !was[b.ordinal()]) return b;
        return null;
    }
}
