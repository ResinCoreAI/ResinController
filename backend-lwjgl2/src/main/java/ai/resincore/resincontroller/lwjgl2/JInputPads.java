// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;
import org.lwjgl.input.Controller;
import org.lwjgl.input.Controllers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pads through LWJGL 2's own {@link Controllers} (JInput: DirectInput on Windows, evdev/joystick on Linux, HID on
 * macOS). JInput has no standard gamepad layout, so buttons and axes are placed by the usual layout of the pad's family:
 * Xbox-style pads (buttons A B X Y LB RB Back Start LS RS, triggers sharing the Z axis under DirectInput) and
 * PlayStation pads (Square Cross Circle Triangle L1 R1 L2 R2 Share Options L3 R3 PS, the right stick on Z/RZ, the
 * triggers on RX/RY). JInput finds pads only at start-up, so a pad plugged in later needs a restart unless it is an
 * XInput pad.
 */
final class JInputPads {
    /** The layout a pad's buttons and axes follow. */
    enum Layout { XBOX, PLAYSTATION }

    static final class Pad {
        final Controller controller;
        final String name;
        final Layout layout;
        final boolean xinput;
        // Axis indices by role, -1 when missing.
        int lx = -1, ly = -1, rx = -1, ry = -1, z = -1, lt = -1, rt = -1;

        Pad(Controller c) {
            controller = c;
            name = c.getName() == null ? "Gamepad" : c.getName().trim();
            String n = name.toLowerCase(Locale.ROOT);
            xinput = n.contains("xbox") || n.contains("xinput") || n.contains("x-box") || n.contains("for windows");
            boolean sony = n.equals("wireless controller") || n.contains("playstation") || n.contains("dualshock")
                    || n.contains("dualsense") || n.contains("ps4") || n.contains("ps5") || n.contains("ps3") || n.contains("sony");
            layout = sony ? Layout.PLAYSTATION : Layout.XBOX;
            for (int i = 0; i < c.getAxisCount(); i++) {
                String a = c.getAxisName(i) == null ? "" : c.getAxisName(i).toLowerCase(Locale.ROOT);
                // DirectInput and evdev names: "X Axis", "Y Axis", "Z Axis", "X Rotation", "Y Rotation", "Z Rotation"
                // (Linux: "x", "y", "z", "rx", "ry", "rz").
                boolean rot = a.contains("rotation") || a.startsWith("r");
                char axis = a.isEmpty() ? '?' : rot && a.startsWith("r") && a.length() <= 3 ? a.charAt(1) : a.charAt(0);
                if (!rot) {
                    if (axis == 'x') lx = i;
                    else if (axis == 'y') ly = i;
                    else if (axis == 'z') z = i;
                } else if (layout == Layout.PLAYSTATION) {
                    if (axis == 'x') lt = i;
                    else if (axis == 'y') rt = i;
                    else if (axis == 'z') ry = i;
                } else {
                    if (axis == 'x') rx = i;
                    else if (axis == 'y') ry = i;
                    else if (axis == 'z') rt = i;
                }
            }
            if (layout == Layout.PLAYSTATION) {
                // The right stick's X is the Z axis on PlayStation pads.
                rx = z;
                z = -1;
            }
            for (int i = 0; i < c.getAxisCount(); i++) c.setDeadZone(i, 0f);
        }

        boolean looksLikeGamepad() {
            return controller.getButtonCount() >= 6 && lx >= 0 && ly >= 0;
        }
    }

    private final List<Pad> pads = new ArrayList<Pad>();
    private boolean created;

    static JInputPads load() {
        JInputPads p = new JInputPads();
        try {
            if (!Controllers.isCreated()) Controllers.create();
            p.created = true;
            for (int i = 0; i < Controllers.getControllerCount(); i++) {
                Pad pad = new Pad(Controllers.getController(i));
                if (pad.looksLikeGamepad()) p.pads.add(pad);
            }
            Log.info("JInput found " + Controllers.getControllerCount() + " controller(s), " + p.pads.size() + " gamepad(s)");
        } catch (Throwable t) {
            Log.warn("LWJGL controllers (JInput) are not available", t);
        }
        return p;
    }

    List<Pad> pads() {
        return pads;
    }

    /** Called once a frame: LWJGL queues an event for every change and never drops them by itself. */
    void poll() {
        if (!created) return;
        try {
            Controllers.poll();
            Controllers.clearEvents();
        } catch (Throwable t) {
            // a pad went away mid-poll; the next poll tries again
        }
    }

    void read(Pad p, GamepadState out) {
        Controller c = p.controller;
        out.clear();
        int n = c.getButtonCount();
        if (p.layout == Layout.PLAYSTATION) {
            set(out, Button.X, c, 0, n);
            set(out, Button.A, c, 1, n);
            set(out, Button.B, c, 2, n);
            set(out, Button.Y, c, 3, n);
            set(out, Button.LEFT_BUMPER, c, 4, n);
            set(out, Button.RIGHT_BUMPER, c, 5, n);
            set(out, Button.BACK, c, 8, n);
            set(out, Button.START, c, 9, n);
            set(out, Button.LEFT_STICK, c, 10, n);
            set(out, Button.RIGHT_STICK, c, 11, n);
            set(out, Button.GUIDE, c, 12, n);
            out.setTrigger(Axis.LEFT_TRIGGER, p.lt >= 0 ? (axis(c, p.lt) + 1f) / 2f : pressed(c, 6, n) ? 1f : 0f);
            out.setTrigger(Axis.RIGHT_TRIGGER, p.rt >= 0 ? (axis(c, p.rt) + 1f) / 2f : pressed(c, 7, n) ? 1f : 0f);
        } else {
            set(out, Button.A, c, 0, n);
            set(out, Button.B, c, 1, n);
            set(out, Button.X, c, 2, n);
            set(out, Button.Y, c, 3, n);
            set(out, Button.LEFT_BUMPER, c, 4, n);
            set(out, Button.RIGHT_BUMPER, c, 5, n);
            set(out, Button.BACK, c, 6, n);
            set(out, Button.START, c, 7, n);
            set(out, Button.LEFT_STICK, c, 8, n);
            set(out, Button.RIGHT_STICK, c, 9, n);
            if (p.z >= 0) {
                // DirectInput puts both triggers on one axis: left pulls it one way, right the other.
                float zv = axis(c, p.z);
                out.setTrigger(Axis.LEFT_TRIGGER, Math.max(0f, zv));
                out.setTrigger(Axis.RIGHT_TRIGGER, Math.max(0f, -zv));
            } else if (p.rt >= 0) {
                out.setTrigger(Axis.RIGHT_TRIGGER, (axis(c, p.rt) + 1f) / 2f);
            }
        }
        out.setAxis(Axis.LEFT_X, axis(c, p.lx));
        out.setAxis(Axis.LEFT_Y, axis(c, p.ly));
        out.setAxis(Axis.RIGHT_X, axis(c, p.rx));
        out.setAxis(Axis.RIGHT_Y, axis(c, p.ry));
        float px = c.getPovX(), py = c.getPovY();
        out.buttons[Button.DPAD_LEFT.glfw] = px < -0.5f;
        out.buttons[Button.DPAD_RIGHT.glfw] = px > 0.5f;
        out.buttons[Button.DPAD_UP.glfw] = py < -0.5f;
        out.buttons[Button.DPAD_DOWN.glfw] = py > 0.5f;
    }

    void rumble(Pad p, float low, float high) {
        Controller c = p.controller;
        int n = c.getRumblerCount();
        for (int i = 0; i < n; i++) c.setRumblerStrength(i, i == 0 ? low : high);
    }

    private static void set(GamepadState out, Button b, Controller c, int index, int count) {
        out.buttons[b.glfw] = pressed(c, index, count);
    }

    private static boolean pressed(Controller c, int index, int count) {
        return index < count && c.isButtonPressed(index);
    }

    private static float axis(Controller c, int index) {
        if (index < 0) return 0f;
        float v = c.getAxisValue(index);
        return Float.isNaN(v) ? 0f : Math.max(-1f, Math.min(1f, v));
    }
}
