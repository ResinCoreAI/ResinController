// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.glfw;

import ai.resincore.resincontroller.core.Log;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.WindowsLibrary;

import java.nio.ByteBuffer;

/**
 * Rumble for XInput pads on Windows, which GLFW doesn't offer. Calls the documented XInput functions directly:
 * {@code DWORD XInputSetState(DWORD dwUserIndex, XINPUT_VIBRATION* pVibration)}, where XINPUT_VIBRATION is two WORD
 * motor speeds (left = low frequency, right = high frequency), and {@code XInputGetState} to see which slots are in use.
 */
final class XInputRumble {
    private static final int ERROR_SUCCESS = 0;
    /** sizeof(XINPUT_STATE): DWORD packet number + XINPUT_GAMEPAD (12 bytes). */
    private static final int STATE_SIZE = 16;

    private final WindowsLibrary library;
    private final long setState, getState;

    private XInputRumble(WindowsLibrary library, long setState, long getState) {
        this.library = library;
        this.setState = setState;
        this.getState = getState;
    }

    static XInputRumble load() {
        if (Platform.get() != Platform.WINDOWS) return null;
        for (String dll : new String[] {"xinput1_4.dll", "xinput9_1_0.dll", "xinput1_3.dll"}) {
            try {
                WindowsLibrary lib = new WindowsLibrary(dll);
                long set = lib.getFunctionAddress("XInputSetState");
                long get = lib.getFunctionAddress("XInputGetState");
                if (set != 0L && get != 0L) {
                    Log.info("Rumble through " + dll);
                    return new XInputRumble(lib, set, get);
                }
                lib.free();
            } catch (Throwable t) {
                // try the next one
            }
        }
        Log.info("No XInput library found; rumble is off");
        return null;
    }

    void set(int slot, float low, float high) {
        MemoryStack stack = MemoryStack.stackPush();
        try {
            ByteBuffer vibration = stack.calloc(4);
            vibration.putShort(0, (short) Math.round(clamp(low) * 65535f));
            vibration.putShort(2, (short) Math.round(clamp(high) * 65535f));
            JNI.invokePI(slot, org.lwjgl.system.MemoryUtil.memAddress(vibration), setState);
        } finally {
            stack.pop();
        }
    }

    boolean connected(int slot) {
        MemoryStack stack = MemoryStack.stackPush();
        try {
            ByteBuffer state = stack.calloc(STATE_SIZE);
            return JNI.invokePI(slot, org.lwjgl.system.MemoryUtil.memAddress(state), getState) == ERROR_SUCCESS;
        } finally {
            stack.pop();
        }
    }

    /** The n-th connected slot (0-3), or -1. */
    int connectedSlot(int n) {
        for (int slot = 0; slot < 4; slot++) {
            if (connected(slot) && n-- == 0) return slot;
        }
        return -1;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
