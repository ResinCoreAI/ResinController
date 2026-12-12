// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.WString;

/**
 * For hands-free test runs only: keeps the LWJGL 2 game window out of sight. LWJGL 2 can't create a hidden window, so
 * a watcher finds this process's LWJGL window the moment it exists (user32 {@code FindWindowExW} over windows of the
 * class "LWJGL", matched by process id) and hides it with {@code ShowWindowAsync(hwnd, SW_HIDE)}. It touches no game
 * or LWJGL class, so it can run from a Java agent before the game starts. Windows only; elsewhere it does nothing.
 */
public final class TestWindow {
    private static final int SW_HIDE = 0;
    private static volatile boolean started;
    private static volatile long hiddenAt;

    private TestWindow() {}

    private static boolean windows() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).startsWith("windows");
    }

    /** Starts the watcher (once per class loader) that hides the window as soon as it appears, and again whenever shown. */
    public static synchronized void hideSoon() {
        if (started || !windows()) return;
        started = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                long start = System.nanoTime();
                boolean announced = false;
                while (true) {
                    Pointer hwnd = find();
                    if (hwnd != null && visible(hwnd)) {
                        Function.getFunction("user32", "ShowWindowAsync").invokeInt(new Object[]{hwnd, SW_HIDE});
                        if (!announced) {
                            announced = true;
                            hiddenAt = System.nanoTime();
                            System.out.println("[Resin Controller test] game window hidden " + (hiddenAt - start) / 1_000_000L
                                    + " ms after the watcher started");
                        }
                    }
                    try {
                        Thread.sleep(announced ? 100 : 2);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "Resin Controller test window");
        t.setDaemon(true);
        t.start();
    }

    /** Whether the game window is on the screen now. */
    public static boolean visible() {
        if (!windows()) return false;
        Pointer hwnd = find();
        return hwnd != null && visible(hwnd);
    }

    private static boolean visible(Pointer hwnd) {
        return Function.getFunction("user32", "IsWindowVisible").invokeInt(new Object[]{hwnd}) != 0;
    }

    /** This process's top-level window of the LWJGL class, or null. */
    private static Pointer find() {
        try {
            int self = Function.getFunction("kernel32", "GetCurrentProcessId").invokeInt(new Object[0]);
            Function next = Function.getFunction("user32", "FindWindowExW");
            Function owner = Function.getFunction("user32", "GetWindowThreadProcessId");
            Pointer after = null;
            Memory pid = new Memory(4);
            for (int i = 0; i < 4096; i++) {
                Pointer hwnd = (Pointer) next.invoke(Pointer.class, new Object[]{null, after, new WString("LWJGL"), null});
                if (hwnd == null) return null;
                pid.setInt(0, 0);
                owner.invokeInt(new Object[]{hwnd, pid});
                if (pid.getInt(0) == self) return hwnd;
                after = hwnd;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
