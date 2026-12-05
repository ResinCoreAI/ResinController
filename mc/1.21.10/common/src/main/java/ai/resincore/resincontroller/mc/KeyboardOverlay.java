// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.OnScreenKeyboard;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The on-screen keyboard drawn over a screen; typed text goes to the screen as normal key and character events. */
final class KeyboardOverlay {
    private static final int REPEAT_DELAY = 320, REPEAT_INTERVAL = 90;
    private static final float STICK_FIRST = 0.28f, STICK_NEXT = 0.11f;

    private final ResinControllerClient client;
    final OnScreenKeyboard layout = new OnScreenKeyboard();
    private boolean open;
    private Direction stickDirection;
    private float stickTimer;

    KeyboardOverlay(ResinControllerClient client) {
        this.client = client;
    }

    boolean isOpen() {
        return open;
    }

    void open() {
        if (open) return;
        open = true;
        layout.reset();
        client.controllers.buttons().blockHeld();
    }

    void close() {
        open = false;
    }

    void toggle(Screen screen) {
        if (open) close();
        else if (wantsText(screen)) open();
    }

    /** Screens that are all about typing open the keyboard by themselves. */
    void onScreenChanged(Screen screen) {
        close();
        if (screen != null && client.controllerMode() && client.config.keyboardAuto && typingScreen(screen)) open();
    }

    static boolean typingScreen(Screen s) {
        return s instanceof ChatScreen || s instanceof AbstractSignEditScreen || s instanceof BookEditScreen;
    }

    static boolean wantsText(Screen s) {
        return s != null && (typingScreen(s) || ScreenInput.focusedEditBox(s) != null);
    }

    void frame(Screen screen, float dt) {
        Bindings b = client.config.bindings;
        ButtonTracker t = client.controllers.buttons();

        if (t.repeat(Button.DPAD_UP, REPEAT_DELAY, REPEAT_INTERVAL)) layout.move(Direction.UP);
        if (t.repeat(Button.DPAD_DOWN, REPEAT_DELAY, REPEAT_INTERVAL)) layout.move(Direction.DOWN);
        if (t.repeat(Button.DPAD_LEFT, REPEAT_DELAY, REPEAT_INTERVAL)) layout.move(Direction.LEFT);
        if (t.repeat(Button.DPAD_RIGHT, REPEAT_DELAY, REPEAT_INTERVAL)) layout.move(Direction.RIGHT);
        Direction d = Direction.of(client.move[0], client.move[1], 0.5f);
        if (d == null) {
            stickDirection = null;
        } else if (d != stickDirection) {
            stickDirection = d;
            stickTimer = STICK_FIRST;
            layout.move(d);
        } else if ((stickTimer -= dt) <= 0f) {
            stickTimer = STICK_NEXT;
            layout.move(d);
        }

        if (b.pressed(Action.KEY_PRESS, t)) apply(layout.press());
        if (b.repeat(Action.KEY_BACKSPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(GLFW.GLFW_KEY_BACKSPACE);
        if (b.repeat(Action.KEY_SPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.type(" ");
        if (b.pressed(Action.KEY_SHIFT, t)) layout.toggleShift();
        if (b.pressed(Action.KEY_SYMBOLS, t)) layout.toggleSymbols();
        if (b.repeat(Action.KEY_CARET_LEFT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(GLFW.GLFW_KEY_LEFT);
        if (b.repeat(Action.KEY_CARET_RIGHT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(GLFW.GLFW_KEY_RIGHT);
        if (b.pressed(Action.KEY_ENTER, t)) enter();
        if (b.pressed(Action.KEY_CLOSE, t)) close();
    }

    private void apply(OnScreenKeyboard.Event e) {
        if (e.kind == null) return;
        switch (e.kind) {
            case CHAR:
            case SPACE:
                Synthetic.type(e.text);
                break;
            case BACKSPACE:
                Synthetic.key(GLFW.GLFW_KEY_BACKSPACE);
                break;
            case ENTER:
                enter();
                break;
            case CLOSE:
                close();
                break;
            default:
                break;
        }
    }

    private void enter() {
        Screen before = client.mc.screen;
        Synthetic.key(GLFW.GLFW_KEY_ENTER);
        // Enter in a plain text field finishes typing; screens that close on enter (chat) close the keyboard anyway.
        if (client.mc.screen == before && !typingScreen(before)) close();
    }

    void render(GuiGraphics g, Screen screen) {
        Font font = client.mc.font;
        List<List<OnScreenKeyboard.Key>> rows = layout.rows();
        float units = layout.width();
        int unit = (int) Math.max(12, Math.min(24, (screen.width - 24) / units));
        int keyH = Math.max(14, Math.min(20, unit - 2));
        int panelW = (int) (units * unit) + 12, panelH = rows.size() * (keyH + 2) + 12 + 14;
        int px = (screen.width - panelW) / 2;
        // Keep the text being typed in view: the panel goes to whichever half the text field isn't in.
        EditBox field = ScreenInput.focusedEditBox(screen);
        boolean bottomField = field != null ? field.getY() > screen.height / 2 : screen instanceof ChatScreen;
        int py = bottomField ? 8 : screen.height - panelH - 4;

        g.fill(px, py, px + panelW, py + panelH, 0xE0101114);
        g.submitOutline(px, py, panelW, panelH, 0xFF3A3E46);
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + 6 + Math.round(k.x * unit), ky = py + 6 + k.row * (keyH + 2);
                int kw = Math.round(k.width * unit) - 2;
                boolean sel = layout.isSelected(k);
                boolean lit = (k.kind == OnScreenKeyboard.Kind.SHIFT && layout.shift())
                        || (k.kind == OnScreenKeyboard.Kind.SYMBOLS && layout.symbols());
                g.fill(kx, ky, kx + kw, ky + keyH, sel ? 0xFFE8E8E8 : lit ? 0xFF4A5A78 : 0xFF2A2D33);
                String label = layout.label(k);
                g.drawString(font, label, kx + (kw - font.width(label)) / 2, ky + (keyH - 8) / 2, sel ? 0xFF101114 : 0xFFE8E8E8, false);
            }
        }
        // What the other buttons do, under the keys.
        int hy = py + panelH - 14, hx = px + 6;
        Action[] help = {Action.KEY_BACKSPACE, Action.KEY_SPACE, Action.KEY_SHIFT, Action.KEY_SYMBOLS, Action.KEY_ENTER, Action.KEY_CLOSE};
        for (Action a : help) {
            Button b = client.config.bindings.get(a);
            if (b == null) continue;
            client.glyphs.draw(g, b, hx, hy, 10);
            String label = Text.tr("resincontroller.hint." + a.id()).getString();
            g.drawString(font, label, hx + 12, hy + 1, 0xFFB0B4BC, false);
            hx += 12 + font.width(label) + 8;
        }
    }
}
