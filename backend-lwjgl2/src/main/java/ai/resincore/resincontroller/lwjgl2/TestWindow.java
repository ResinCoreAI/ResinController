// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.Log;
import com.sun.jna.Function;
import com.sun.jna.Pointer;
import org.lwjgl.opengl.Display;

import java.lang.reflect.Field;

/**
 * For hands-free test runs only: keeps the LWJGL 2 game window out of sight. LWJGL 2 can't create a hidden window, so
 * as soon as the window exists it is hidden through user32's {@code ShowWindowAsync(hwnd, SW_HIDE)} (the window handle
 * comes from LWJGL's Windows display), and moved off-screen as well for other systems.
 */
public final class TestWindow {
    private static final int SW_HIDE = 0;
    private static volatile boolean hidden;

    private TestWindow() {}

    /** Starts a watcher that hides the window the moment it appears (call as early as possible). */
    public static void hideSoon() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                long start = System.nanoTime();
                while (!hidden && System.nanoTime() - start < 300_000_000_000L) {
                    if (hide()) {
                        Log.info("Test: game window hidden " + (System.nanoTime() - start) / 1_000_000L + " ms after the watcher started");
                        return;
                    }
                    try {
                        Thread.sleep(5);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "Resin Controller test window");
        t.setDaemon(true);
        t.start();
    }

    /** Hides the window now if it exists and is visible; true once it is hidden. Safe from any thread. */
    public static boolean hide() {
        long hwnd = hwnd();
        if (hwnd == 0L) return false;
        try {
            Function isVisible = Function.getFunction("user32", "IsWindowVisible");
            if (isVisible.invokeInt(new Object[]{new Pointer(hwnd)}) == 0) {
                hidden = true;
                return true;
            }
            Function.getFunction("user32", "ShowWindowAsync").invokeInt(new Object[]{new Pointer(hwnd), SW_HIDE});
        } catch (Throwable t) {
            return false;
        }
        return false;
    }

    /** Whether the window is visible on the screen (for the log). */
    public static boolean visible() {
        long hwnd = hwnd();
        if (hwnd == 0L) return false;
        try {
            return Function.getFunction("user32", "IsWindowVisible").invokeInt(new Object[]{new Pointer(hwnd)}) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private static long hwnd() {
        try {
            if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).startsWith("windows")) return 0L;
            Field impl = Display.class.getDeclaredField("display_impl");
            impl.setAccessible(true);
            Object display = impl.get(null);
            if (display == null) return 0L;
            Field hwnd = display.getClass().getDeclaredField("hwnd");
            hwnd.setAccessible(true);
            return hwnd.getLong(display);
        } catch (Throwable t) {
            return 0L;
        }
    }
}
