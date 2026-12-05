// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.OnScreenKeyboard;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import com.mojang.blaze3d.platform.InputConstants;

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
    /** The sliding highlight: where it is now, eased towards the selected key every frame. */
    private float hx, hy, hw;
    private boolean snap = true;
    private long lastFrame;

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
        snap = true;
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
        if (b.repeat(Action.KEY_BACKSPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(InputConstants.KEY_BACKSPACE);
        if (b.repeat(Action.KEY_SPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.type(" ");
        if (b.pressed(Action.KEY_SHIFT, t)) layout.toggleShift();
        if (b.pressed(Action.KEY_SYMBOLS, t)) layout.toggleSymbols();
        if (b.repeat(Action.KEY_CARET_LEFT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(InputConstants.KEY_LEFT);
        if (b.repeat(Action.KEY_CARET_RIGHT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(InputConstants.KEY_RIGHT);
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
                Synthetic.key(InputConstants.KEY_BACKSPACE);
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
        Screen before = client.mc.gui.screen();
        Synthetic.key(InputConstants.KEY_RETURN);
        // Enter in a plain text field finishes typing; screens that close on enter (chat) close the keyboard anyway.
        if (client.mc.gui.screen() == before && !typingScreen(before)) close();
    }

    void render(GuiGraphicsExtractor g, Screen screen) {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        Font font = client.mc.font;
        List<List<OnScreenKeyboard.Key>> rows = layout.rows();
        float units = layout.width();
        int unit = (int) Math.max(12, Math.min(24, (screen.width - 32) / units));
        int keyH = Math.max(14, Math.min(20, unit - 2));
        int pad = 7, helpH = 16;
        int panelW = Math.round(units * unit) - 2 + pad * 2, panelH = rows.size() * (keyH + 2) - 2 + pad * 2 + helpH;
        int px = (screen.width - panelW) / 2;
        // Keep the text being typed in view: the panel goes to whichever half the text field isn't in.
        EditBox field = ScreenInput.focusedEditBox(screen);
        boolean bottomField = field != null ? field.getY() > screen.height / 2 : screen instanceof ChatScreen;
        int py = bottomField ? 8 : screen.height - panelH - 6;

        Ui.panel(g, px, py, panelW, panelH);

        // Keys, then the highlight sliding to the selected one, then the labels on top.
        float tx = 0f, ty = 0f, tw = 0f;
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = py + pad + k.row * (keyH + 2);
                int kw = Math.round(k.width * unit) - 2;
                boolean lit = lit(k);
                Ui.round(g, kx, ky, kw, keyH, lit ? Theme.KEY_ON : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.KEY : Theme.KEY_SPECIAL);
                if (layout.isSelected(k)) {
                    tx = kx;
                    ty = ky;
                    tw = kw;
                }
            }
        }
        if (snap) {
            hx = tx;
            hy = ty;
            hw = tw;
            snap = false;
        } else {
            hx = Theme.approach(hx, tx, dt, 28f);
            hy = Theme.approach(hy, ty, dt, 28f);
            hw = Theme.approach(hw, tw, dt, 28f);
        }
        Ui.round(g, Math.round(hx), Math.round(hy), Math.round(hw), keyH, Theme.ACCENT);
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = py + pad + k.row * (keyH + 2);
                int kw = Math.round(k.width * unit) - 2;
                String label = layout.label(k);
                int color = layout.isSelected(k) ? Theme.ON_ACCENT : lit(k) ? Theme.ACCENT
                        : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.TEXT : Theme.MUTED;
                g.text(font, label, kx + (kw - font.width(label) + 1) / 2, ky + (keyH - 8) / 2 + 1, color, false);
            }
        }

        // What the other buttons do, centred under the keys.
        Action[] help = {Action.KEY_BACKSPACE, Action.KEY_SPACE, Action.KEY_SHIFT, Action.KEY_SYMBOLS, Action.KEY_ENTER, Action.KEY_CLOSE};
        int total = 0;
        for (Action a : help) {
            if (client.config.bindings.get(a) == null) continue;
            total += 12 + font.width(Text.tr("resincontroller.hint." + a.id()).getString()) + 10;
        }
        int hx0 = px + (panelW - (total - 10)) / 2, hy0 = py + panelH - pad - 11;
        for (Action a : help) {
            Button b = client.config.bindings.get(a);
            if (b == null) continue;
            client.glyphs.draw(g, b, hx0, hy0, 10);
            String label = Text.tr("resincontroller.hint." + a.id()).getString();
            g.text(font, label, hx0 + 12, hy0 + 1, Theme.MUTED, false);
            hx0 += 12 + font.width(label) + 10;
        }
    }

    private boolean lit(OnScreenKeyboard.Key k) {
        return (k.kind == OnScreenKeyboard.Kind.SHIFT && layout.shift())
                || (k.kind == OnScreenKeyboard.Kind.SYMBOLS && layout.symbols());
    }
}
