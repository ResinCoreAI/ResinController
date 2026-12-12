// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The input languages the player has set up in Windows, read from user32 ({@code GetKeyboardLayout},
 * {@code GetKeyboardLayoutList}) through the game's JNA: the LWJGL 2 twin of the core's SystemKeyboard. Elsewhere, or
 * if anything fails, there are none and the caller falls back to the game's language.
 */
public final class WindowsKeyboard {
    private static boolean tried;
    private static Function getLayout, getLayoutList;

    private WindowsKeyboard() {}

    private static boolean load() {
        if (tried) return getLayout != null;
        tried = true;
        try {
            if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) return false;
            getLayout = Function.getFunction("user32", "GetKeyboardLayout");
            getLayoutList = Function.getFunction("user32", "GetKeyboardLayoutList");
        } catch (Throwable t) {
            Log.warn("Could not read the Windows input languages", t);
            getLayout = getLayoutList = null;
        }
        return getLayout != null;
    }

    /** The low word of an HKL is its language id. JNA 3 and 4 both print a pointer as "native@0x...". */
    private static int language(Pointer hkl) {
        if (hkl == null) return 0;
        String s = hkl.toString();
        int at = s.indexOf("0x");
        if (at < 0) return 0;
        return (int) (Long.parseLong(s.substring(at + 2), 16) & 0xFFFF);
    }

    /** The input language in use on the calling thread (the game's main thread), or null. */
    public static KeyboardLayout current() {
        if (!load()) return null;
        try {
            return KeyboardLayout.forWindowsLanguage(language(getLayout.invokePointer(new Object[]{0})));
        } catch (Throwable t) {
            return null;
        }
    }

    /** Every installed input language that has an on-screen layout, in Windows' order, without repeats. */
    public static List<KeyboardLayout> installed() {
        List<KeyboardLayout> out = new ArrayList<KeyboardLayout>();
        if (!load() || getLayoutList == null) return out;
        try {
            int max = 32;
            Memory list = new Memory((long) max * Pointer.SIZE);
            int n = getLayoutList.invokeInt(new Object[]{max, list});
            for (int i = 0; i < n && i < max; i++) {
                KeyboardLayout l = KeyboardLayout.forWindowsLanguage(language(list.getPointer((long) i * Pointer.SIZE)));
                if (l != null && !out.contains(l)) out.add(l);
            }
        } catch (Throwable t) {
            Log.warn("Could not list the Windows input languages", t);
        }
        return out;
    }
}
