// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

import ai.resincore.resincontroller.core.Log;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.WindowsLibrary;

import java.util.ArrayList;
import java.util.List;

/**
 * The input languages the player has set up in Windows (Win+Space switches between them), read through user32 with
 * the LWJGL that Minecraft ships. Elsewhere, or if anything fails, there are none and the caller falls back to the
 * game's language.
 */
public final class SystemKeyboard {
    private static boolean tried;
    private static long getLayout, getLayoutList;

    private SystemKeyboard() {}

    private static boolean load() {
        if (tried) return getLayout != 0L;
        tried = true;
        try {
            if (Platform.get() != Platform.WINDOWS) return false;
            WindowsLibrary user32 = new WindowsLibrary("user32.dll");
            getLayout = user32.getFunctionAddress("GetKeyboardLayout");
            getLayoutList = user32.getFunctionAddress("GetKeyboardLayoutList");
        } catch (Throwable t) {
            Log.warn("Could not read the Windows input languages", t);
            getLayout = getLayoutList = 0L;
        }
        return getLayout != 0L;
    }

    /** The input language in use on the calling thread (call it on the game's main thread), or null. */
    public static KeyboardLayout current() {
        if (!load()) return null;
        try {
            return KeyboardLayout.forWindowsLanguage((int) (JNI.invokeP(0, getLayout) & 0xFFFF));
        } catch (Throwable t) {
            return null;
        }
    }

    /** Every installed input language that has an on-screen layout, in Windows' order, without repeats. */
    public static List<KeyboardLayout> installed() {
        List<KeyboardLayout> out = new ArrayList<KeyboardLayout>();
        if (!load() || getLayoutList == 0L) return out;
        MemoryStack stack = MemoryStack.stackPush();
        try {
            PointerBuffer list = stack.mallocPointer(32);
            int n = JNI.invokePI(list.capacity(), list.address(), getLayoutList);
            for (int i = 0; i < n && i < list.capacity(); i++) {
                KeyboardLayout l = KeyboardLayout.forWindowsLanguage((int) (list.get(i) & 0xFFFF));
                if (l != null && !out.contains(l)) out.add(l);
            }
        } catch (Throwable t) {
            Log.warn("Could not list the Windows input languages", t);
        } finally {
            stack.pop();
        }
        return out;
    }
}
