// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.Log;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;

/**
 * Mouse and keyboard input made up by the controller, put into LWJGL 2's own input queues. LWJGL 2 has no API for this,
 * so the queues are reached through reflection (LWJGL's classes are never renamed, so this works with every loader):
 * {@code Mouse.readBuffer} holds events of {@code byte button, byte state, int x, int y, int wheel, long nanos}
 * (x and y in window pixels from the bottom left, button -1 for moves and wheel turns) and {@code Keyboard.readBuffer}
 * events of {@code int key, byte state, int character, long nanos, byte repeat}. The game reads them like real input,
 * so every screen, modded ones included, gets normal clicks, wheel turns and key presses.
 * Must run on the game's main thread, between two polls of the devices.
 */
public final class Lwjgl2Input {
    private static boolean ready, failed;
    private static Field mouseBuffer, keyboardBuffer, keyDown, mouseX, mouseY, mouseDx, mouseDy;
    private static final byte[] heldByUs = new byte[256];

    private Lwjgl2Input() {}

    private static boolean ready() {
        if (ready) return true;
        if (failed) return false;
        try {
            mouseBuffer = field(Mouse.class, "readBuffer");
            mouseX = field(Mouse.class, "x");
            mouseY = field(Mouse.class, "y");
            mouseDx = field(Mouse.class, "dx");
            mouseDy = field(Mouse.class, "dy");
            keyboardBuffer = field(Keyboard.class, "readBuffer");
            keyDown = field(Keyboard.class, "keyDownBuffer");
            ready = true;
        } catch (Throwable t) {
            failed = true;
            Log.warn("Cannot send controller input to LWJGL 2; menus won't react to the controller", t);
        }
        return ready;
    }

    private static Field field(Class<?> c, String name) throws NoSuchFieldException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    /** Puts the pointer at (x, y) window pixels, bottom-up, for drawing (hover) until the next device poll. */
    public static void pointer(int x, int y) {
        if (!ready() || !Mouse.isCreated()) return;
        try {
            mouseX.setInt(null, x);
            mouseY.setInt(null, y);
        } catch (Throwable t) {
            // keep going without hover
        }
    }

    /** Queues a mouse event: button 0 left, 1 right, 2 middle, or -1 for a move or a wheel turn. */
    public static void mouse(int button, boolean down, int x, int y, int wheel) {
        if (!ready() || !Mouse.isCreated()) return;
        try {
            ByteBuffer b = (ByteBuffer) mouseBuffer.get(null);
            b.compact();
            if (b.remaining() >= Mouse.EVENT_SIZE) {
                b.put((byte) button).put((byte) (down ? 1 : 0)).putInt(x).putInt(y).putInt(wheel).putLong(System.nanoTime());
            }
            b.flip();
        } catch (Throwable t) {
            Log.warn("Could not queue a mouse event", t);
        }
    }

    /** Queues a key press and release with the character it types (0 for none). */
    public static void key(int key, char character) {
        keyEvent(key, true, character);
        keyEvent(key, false, (char) 0);
    }

    /** Queues characters with no key, the way typed text arrives (each one as a key-0 press). */
    public static void type(String text) {
        for (int i = 0; i < text.length(); i++) keyEvent(Keyboard.KEY_NONE, true, text.charAt(i));
    }

    public static void keyEvent(int key, boolean down, char character) {
        if (!ready() || !Keyboard.isCreated()) return;
        try {
            ByteBuffer b = (ByteBuffer) keyboardBuffer.get(null);
            b.compact();
            if (b.remaining() >= Keyboard.EVENT_SIZE) {
                b.putInt(key).put((byte) (down ? 1 : 0)).putInt(character).putLong(System.nanoTime()).put((byte) 0);
            }
            b.flip();
        } catch (Throwable t) {
            Log.warn("Could not queue a key event", t);
        }
    }

    /**
     * Holds a key down as far as {@link Keyboard#isKeyDown} can tell (shift for quick moves), until {@code false} or
     * the next device poll, which reads the real keyboard again.
     */
    public static void hold(int key, boolean down) {
        if (!ready() || !Keyboard.isCreated()) return;
        try {
            ByteBuffer b = (ByteBuffer) keyDown.get(null);
            if (down) {
                heldByUs[key] = 1;
                b.put(key, (byte) 1);
            } else if (heldByUs[key] != 0) {
                heldByUs[key] = 0;
                b.put(key, (byte) 0);
            }
        } catch (Throwable t) {
            // quick move falls back to a plain click
        }
    }

    /**
     * Whether the real mouse moved or a real mouse button is down since the last poll. Reads LWJGL's movement without
     * taking it ({@link Mouse#getDX} would, and the game's camera needs it).
     */
    public static boolean realMouseUsed() {
        if (!ready() || !Mouse.isCreated()) return false;
        try {
            if (mouseDx.getInt(null) != 0 || mouseDy.getInt(null) != 0) return true;
            for (int i = 0; i < Math.min(3, Mouse.getButtonCount()); i++) if (Mouse.isButtonDown(i)) return true;
        } catch (Throwable t) {
            return false;
        }
        return false;
    }

    /** Whether any key on the real keyboard is down (keys held by {@link #hold} don't count). */
    public static boolean anyRealKeyDown() {
        if (!ready() || !Keyboard.isCreated()) return false;
        try {
            ByteBuffer b = (ByteBuffer) keyDown.get(null);
            for (int i = 1; i < 256; i++) if (b.get(i) != 0 && heldByUs[i] == 0) return true;
        } catch (Throwable t) {
            return false;
        }
        return false;
    }
}
