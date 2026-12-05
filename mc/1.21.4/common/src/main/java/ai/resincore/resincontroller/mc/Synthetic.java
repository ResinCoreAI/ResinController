// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.mc.mixin.KeyboardHandlerInvoker;
import ai.resincore.resincontroller.mc.mixin.MouseHandlerInvoker;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Mouse and keyboard events made by the controller, sent through Minecraft's own input handlers so every screen
 * (other mods' too) reacts as if a real mouse or keyboard was used. While one is being sent, {@link #active} tells the
 * input mixins not to take it as the player switching back to mouse and keyboard.
 */
public final class Synthetic {
    private static boolean active;
    /** Set while a quick-move click is sent, so Screen.hasShiftDown() says yes. */
    private static boolean shift;

    private Synthetic() {}

    public static boolean active() {
        return active;
    }

    public static boolean shift() {
        return shift;
    }

    private static long window() {
        return Minecraft.getInstance().getWindow().getWindow();
    }

    /** Moves the mouse to a point in GUI coordinates. */
    static void moveTo(double guiX, double guiY) {
        Minecraft mc = Minecraft.getInstance();
        double sx = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
        double sy = mc.getWindow().getScreenHeight() / (double) mc.getWindow().getGuiScaledHeight();
        active = true;
        try {
            ((MouseHandlerInvoker) mc.mouseHandler).resincontroller$onMove(window(), guiX * sx, guiY * sy);
        } finally {
            active = false;
        }
    }

    static void mouse(int button, boolean down) {
        active = true;
        try {
            ((MouseHandlerInvoker) Minecraft.getInstance().mouseHandler).resincontroller$onPress(window(), button,
                    down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
        } finally {
            active = false;
        }
    }

    static void shiftClick() {
        shift = true;
        try {
            mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT, true);
            mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT, false);
        } finally {
            shift = false;
        }
    }

    static void scroll(double amount) {
        active = true;
        try {
            ((MouseHandlerInvoker) Minecraft.getInstance().mouseHandler).resincontroller$onScroll(window(), 0, amount);
        } finally {
            active = false;
        }
    }

    /** Presses and releases a key. */
    static void key(int glfwKey) {
        active = true;
        try {
            Minecraft mc = Minecraft.getInstance();
            int scancode = GLFW.glfwGetKeyScancode(glfwKey);
            mc.keyboardHandler.keyPress(window(), glfwKey, scancode, GLFW.GLFW_PRESS, 0);
            mc.keyboardHandler.keyPress(window(), glfwKey, scancode, GLFW.GLFW_RELEASE, 0);
        } finally {
            active = false;
        }
    }

    static void type(String text) {
        active = true;
        try {
            KeyboardHandlerInvoker kb = (KeyboardHandlerInvoker) Minecraft.getInstance().keyboardHandler;
            text.codePoints().forEach(cp -> kb.resincontroller$charTyped(window(), cp, 0));
        } finally {
            active = false;
        }
    }
}
