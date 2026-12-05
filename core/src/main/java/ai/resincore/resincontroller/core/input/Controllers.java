// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

import ai.resincore.resincontroller.core.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps track of connected pads, picks the one in use, reads it once per frame and drives its rumble. The pad in use
 * is the last one that was touched, so a second pad can take over just by pressing a button.
 */
public final class Controllers {
    public interface Listener {
        void connected(PadInfo pad);

        void disconnected(PadInfo pad);
    }

    private GamepadBackend backend;
    private final List<Listener> listeners = new ArrayList<Listener>();
    private List<PadInfo> known = new ArrayList<PadInfo>();
    private PadInfo active;
    private final GamepadState state = new GamepadState();
    private final GamepadState scratch = new GamepadState();
    private final ButtonTracker buttons = new ButtonTracker();
    private final Rumble rumble = new Rumble();
    private boolean input;
    private float lastLow = -1f, lastHigh = -1f;

    public Controllers(GamepadBackend backend) {
        this.backend = backend;
    }

    public void addListener(Listener l) {
        listeners.add(l);
    }

    /** Swaps the source, for the scripted pad in tests. */
    public void setBackend(GamepadBackend b) {
        stopRumble();
        backend = b;
        known = new ArrayList<PadInfo>();
        active = null;
    }

    public GamepadBackend backend() {
        return backend;
    }

    /**
     * Reads the pads. {@code activity} is how far a stick must move (or a trigger be pulled) to count as the player
     * using the controller this frame, which is what switches the game into controller mode.
     */
    public void update(long nowNanos, float triggerThreshold, float activity) {
        List<PadInfo> pads;
        try {
            pads = backend.pads();
        } catch (RuntimeException e) {
            Log.warn("Gamepad backend " + backend.name() + " failed", e);
            pads = new ArrayList<PadInfo>();
        }
        for (PadInfo p : pads) {
            if (!known.contains(p)) for (Listener l : listeners) l.connected(p);
        }
        for (PadInfo p : known) {
            if (!pads.contains(p)) for (Listener l : listeners) l.disconnected(p);
        }
        known = new ArrayList<PadInfo>(pads);

        if (active != null && !known.contains(active)) {
            active = null;
            lastLow = lastHigh = -1f;
        }
        // Another pad takes over when it is used.
        for (PadInfo p : known) {
            if (p.equals(active)) continue;
            if (backend.read(p.id, scratch) && touched(scratch, triggerThreshold, activity)) {
                active = p;
                break;
            }
        }
        if (active == null && !known.isEmpty()) active = known.get(0);

        if (active == null || !backend.read(active.id, state)) state.clear();
        buttons.update(state, triggerThreshold, nowNanos);
        input = buttons.anyPressed() || touched(state, 2f, activity);

        float strength = rumble.level(nowNanos / 1_000_000L);
        float low = rumble.low(), high = rumble.high();
        if (strength <= 0f) low = high = 0f;
        if (active != null && (low != lastLow || high != lastHigh)) {
            backend.rumble(active.id, low, high);
            lastLow = low;
            lastHigh = high;
        }
    }

    private static boolean touched(GamepadState s, float triggerThreshold, float activity) {
        for (boolean b : s.buttons) if (b) return true;
        for (int i = 0; i < 4; i++) if (Math.abs(s.axes[i]) > activity) return true;
        return s.trigger(Axis.LEFT_TRIGGER) > Math.min(triggerThreshold, activity)
                || s.trigger(Axis.RIGHT_TRIGGER) > Math.min(triggerThreshold, activity);
    }

    /** Whether the player pressed a button or moved a stick this frame. */
    public boolean hadInput() {
        return input;
    }

    public PadInfo active() {
        return active;
    }

    public List<PadInfo> pads() {
        return known;
    }

    public GamepadState state() {
        return state;
    }

    public ButtonTracker buttons() {
        return buttons;
    }

    public void rumble(float low, float high, int millis, long nowNanos) {
        rumble.play(low, high, millis, nowNanos / 1_000_000L);
    }

    public void stopRumble() {
        rumble.clear();
        if (active != null && backend != null) backend.rumble(active.id, 0f, 0f);
        lastLow = lastHigh = 0f;
    }

    public boolean canRumble() {
        return active != null && backend.canRumble(active.id);
    }
}
