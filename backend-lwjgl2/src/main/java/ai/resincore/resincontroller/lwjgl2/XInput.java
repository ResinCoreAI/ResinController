// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;
import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.NativeLibrary;

/**
 * XInput pads on Windows through the JNA that Minecraft ships, using only the documented API:
 * {@code DWORD XInputGetState(DWORD dwUserIndex, XINPUT_STATE* pState)} and
 * {@code DWORD XInputSetState(DWORD dwUserIndex, XINPUT_VIBRATION* pVibration)}.
 * XINPUT_STATE is a DWORD packet number followed by XINPUT_GAMEPAD: WORD wButtons, BYTE bLeftTrigger,
 * BYTE bRightTrigger, then four SHORT thumbstick axes (LX, LY, RX, RY, up is positive). XINPUT_VIBRATION is two
 * WORD motor speeds, left (low frequency) then right (high frequency).
 */
final class XInput {
    static final int SLOTS = 4;
    private static final int ERROR_SUCCESS = 0;
    private static final int STATE_SIZE = 16;

    // wButtons bits.
    private static final int DPAD_UP = 0x0001, DPAD_DOWN = 0x0002, DPAD_LEFT = 0x0004, DPAD_RIGHT = 0x0008;
    private static final int START = 0x0010, BACK = 0x0020, LEFT_THUMB = 0x0040, RIGHT_THUMB = 0x0080;
    private static final int LEFT_SHOULDER = 0x0100, RIGHT_SHOULDER = 0x0200;
    private static final int A = 0x1000, B = 0x2000, X = 0x4000, Y = 0x8000;

    private final Function getState, setState;
    private final Memory state = new Memory(STATE_SIZE);
    private final Memory vibration = new Memory(4);
    final String dll;

    private XInput(String dll, Function getState, Function setState) {
        this.dll = dll;
        this.getState = getState;
        this.setState = setState;
    }

    /** XInput through JNA, or null off Windows or without JNA. */
    static XInput load() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (!os.startsWith("windows")) return null;
        try {
            Class.forName("com.sun.jna.NativeLibrary");
        } catch (Throwable t) {
            Log.info("No JNA in this game; XInput is off");
            return null;
        }
        for (String dll : new String[]{"xinput1_4", "xinput9_1_0", "xinput1_3"}) {
            try {
                NativeLibrary lib = NativeLibrary.getInstance(dll);
                Function get = lib.getFunction("XInputGetState");
                Function set = lib.getFunction("XInputSetState");
                Log.info("XInput through " + dll + ".dll");
                return new XInput(dll, get, set);
            } catch (Throwable t) {
                // try the next one
            }
        }
        Log.info("No XInput library found");
        return null;
    }

    /** Reads one slot; false if nothing is connected there. */
    boolean read(int slot, GamepadState out) {
        state.clear();
        int r = getState.invokeInt(new Object[]{slot, state});
        if (r != ERROR_SUCCESS) {
            out.clear();
            return false;
        }
        int buttons = state.getShort(4) & 0xFFFF;
        out.buttons[Button.A.glfw] = (buttons & A) != 0;
        out.buttons[Button.B.glfw] = (buttons & B) != 0;
        out.buttons[Button.X.glfw] = (buttons & X) != 0;
        out.buttons[Button.Y.glfw] = (buttons & Y) != 0;
        out.buttons[Button.LEFT_BUMPER.glfw] = (buttons & LEFT_SHOULDER) != 0;
        out.buttons[Button.RIGHT_BUMPER.glfw] = (buttons & RIGHT_SHOULDER) != 0;
        out.buttons[Button.BACK.glfw] = (buttons & BACK) != 0;
        out.buttons[Button.START.glfw] = (buttons & START) != 0;
        out.buttons[Button.GUIDE.glfw] = false;
        out.buttons[Button.LEFT_STICK.glfw] = (buttons & LEFT_THUMB) != 0;
        out.buttons[Button.RIGHT_STICK.glfw] = (buttons & RIGHT_THUMB) != 0;
        out.buttons[Button.DPAD_UP.glfw] = (buttons & DPAD_UP) != 0;
        out.buttons[Button.DPAD_RIGHT.glfw] = (buttons & DPAD_RIGHT) != 0;
        out.buttons[Button.DPAD_DOWN.glfw] = (buttons & DPAD_DOWN) != 0;
        out.buttons[Button.DPAD_LEFT.glfw] = (buttons & DPAD_LEFT) != 0;
        out.setTrigger(Axis.LEFT_TRIGGER, (state.getByte(6) & 0xFF) / 255f);
        out.setTrigger(Axis.RIGHT_TRIGGER, (state.getByte(7) & 0xFF) / 255f);
        // XInput's sticks are positive up; the core's (GLFW's) are positive down.
        out.setAxis(Axis.LEFT_X, stick(state.getShort(8)));
        out.setAxis(Axis.LEFT_Y, -stick(state.getShort(10)));
        out.setAxis(Axis.RIGHT_X, stick(state.getShort(12)));
        out.setAxis(Axis.RIGHT_Y, -stick(state.getShort(14)));
        return true;
    }

    boolean connected(int slot) {
        state.clear();
        return getState.invokeInt(new Object[]{slot, state}) == ERROR_SUCCESS;
    }

    void rumble(int slot, float low, float high) {
        vibration.setShort(0, (short) Math.round(clamp(low) * 65535f));
        vibration.setShort(2, (short) Math.round(clamp(high) * 65535f));
        setState.invokeInt(new Object[]{slot, vibration});
    }

    private static float stick(short v) {
        return Math.max(-1f, Math.min(1f, v / 32767f));
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
