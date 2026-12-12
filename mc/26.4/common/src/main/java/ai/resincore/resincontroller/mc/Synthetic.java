// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.mc.mixin.KeyboardHandlerInvoker;
import ai.resincore.resincontroller.mc.mixin.MouseHandlerInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLKeyboard;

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
        return Minecraft.getInstance().getWindow().handle();
    }

    /** Moves the mouse to a point in GUI coordinates. */
    static void moveTo(double guiX, double guiY) {
        Minecraft mc = Minecraft.getInstance();
        double sx = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
        double sy = mc.getWindow().getScreenHeight() / (double) mc.getWindow().getGuiScaledHeight();
        active = true;
        try {
            double x = guiX * sx, y = guiY * sy;
            ((MouseHandlerInvoker) mc.mouseHandler).resincontroller$onMove(window(), x, y, x - ((MouseHandlerInvoker) mc.mouseHandler).resincontroller$xpos(), y - ((MouseHandlerInvoker) mc.mouseHandler).resincontroller$ypos());
        } finally {
            active = false;
        }
    }

    static void mouse(int button, boolean down) {
        active = true;
        try {
            // Since 1.21.9 screens read shift from the click's own modifiers.
            ((MouseHandlerInvoker) Minecraft.getInstance().mouseHandler).resincontroller$onButton(window(),
                    new MouseButtonInfo(button, shift ? InputConstants.MOD_SHIFT : 0), down ? InputConstants.PRESS : InputConstants.RELEASE);
        } finally {
            active = false;
        }
    }

    static void shiftClick() {
        shift = true;
        try {
            mouse(InputConstants.MOUSE_BUTTON_LEFT, true);
            mouse(InputConstants.MOUSE_BUTTON_LEFT, false);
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
    static void key(int scancode) {
        active = true;
        try {
            KeyboardHandlerInvoker kb = (KeyboardHandlerInvoker) Minecraft.getInstance().keyboardHandler;
            KeyEvent event = new KeyEvent(scancode, SDLKeyboard.SDL_GetKeyFromScancode(scancode, (short) 0, false), 0, false);
            kb.resincontroller$keyPress(window(), InputConstants.PRESS, event);
            kb.resincontroller$keyPress(window(), InputConstants.RELEASE, event);
        } finally {
            active = false;
        }
    }

    static void type(String text) {
        active = true;
        try {
            KeyboardHandlerInvoker kb = (KeyboardHandlerInvoker) Minecraft.getInstance().keyboardHandler;
            text.codePoints().forEach(cp -> kb.resincontroller$charTyped(window(), new CharacterEvent(cp)));
        } finally {
            active = false;
        }
    }
}
