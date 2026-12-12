// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.lwjgl2.Lwjgl2Input;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;

/**
 * Mouse and key input made up by the controller, in GUI coordinates, sent through LWJGL's queues (see
 * {@link Lwjgl2Input}) so screens get them exactly like real input on their next tick.
 */
final class Synthetic {
    private static float gx, gy;
    /** Shift is held while the game handles the next tick's input, for quick moves (shift-click). */
    private static int shiftTicks;

    private Synthetic() {}

    private static int px(float x) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc);
        float scale = (float) mc.displayWidth / sr.getScaledWidth();
        return Math.max(0, Math.min(mc.displayWidth - 1, (int) (x * scale + scale / 2f)));
    }

    private static int py(float y) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc);
        float scale = (float) mc.displayHeight / sr.getScaledHeight();
        // GUI y grows down; LWJGL's grows up from the bottom of the window.
        int row = sr.getScaledHeight() - 1 - (int) Math.floor(y);
        return Math.max(0, Math.min(mc.displayHeight - 1, (int) (row * scale + scale / 2f)));
    }

    /** Where the controller's pointer is, in GUI coordinates. */
    static float x() {
        return gx;
    }

    static float y() {
        return gy;
    }

    /** Moves the pointer (hover, tooltips and drags see it) to a GUI point. */
    static void moveTo(float x, float y) {
        gx = x;
        gy = y;
        Lwjgl2Input.mouse(-1, false, px(x), py(y), 0);
        point();
    }

    /** Puts the pointer back where the controller left it; the device poll each frame moves it to the real mouse. */
    static void point() {
        Lwjgl2Input.pointer(px(gx), py(gy));
    }

    /** Button 0 left, 1 right. */
    static void mouse(int button, boolean down) {
        Lwjgl2Input.mouse(button, down, px(gx), py(gy), 0);
    }

    static void click(int button) {
        mouse(button, true);
        mouse(button, false);
    }

    /** Wheel steps: positive scrolls up. */
    static void scroll(double steps) {
        Lwjgl2Input.mouse(-1, false, px(gx), py(gy), (int) Math.round(steps * 120));
    }

    static void key(int key) {
        Lwjgl2Input.key(key, (char) 0);
    }

    static void key(int key, char c) {
        Lwjgl2Input.key(key, c);
    }

    static void type(String text) {
        Lwjgl2Input.type(text);
    }

    /** A left click with shift held: the quick move. */
    static void shiftClick() {
        shiftTicks = 2;
        click(0);
    }

    /** At the start of a client tick, before the screen reads its input. */
    static void tickStart() {
        if (shiftTicks > 0) Lwjgl2Input.hold(Keyboard.KEY_LSHIFT, true);
    }

    /** At the end of a client tick. */
    static void tickEnd() {
        if (shiftTicks > 0 && --shiftTicks == 0) Lwjgl2Input.hold(Keyboard.KEY_LSHIFT, false);
    }
}
