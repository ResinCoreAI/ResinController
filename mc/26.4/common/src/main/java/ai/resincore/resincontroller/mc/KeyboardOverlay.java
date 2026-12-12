// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import ai.resincore.resincontroller.core.ui.OnScreenKeyboard;
import ai.resincore.resincontroller.core.ui.SystemKeyboard;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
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
    /** The key that was last pressed and when, for a short flash. */
    private OnScreenKeyboard.Key flashKey;
    private long flashAt;
    /** A language picked with the language key, kept until the Windows input language changes. */
    private KeyboardLayout chosen;
    /** The Windows (or game) language when last looked at, and when that was. */
    private KeyboardLayout lastSystem;
    private long lastSystemCheck;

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
        layout.setLanguage(startLanguage());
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

    /** The language the player types in: the Windows input language in use, else the game's language. */
    private KeyboardLayout systemLanguage() {
        KeyboardLayout l = SystemKeyboard.current();
        return l != null ? l : KeyboardLayout.forLanguage(client.mc.options.languageCode);
    }

    private KeyboardLayout startLanguage() {
        KeyboardLayout system = systemLanguage();
        lastSystemCheck = System.nanoTime();
        if (system != lastSystem) {
            // The player switched language in Windows since last time: that wins over a pick on the keyboard.
            lastSystem = system;
            chosen = null;
        }
        if (chosen != null) return chosen;
        KeyboardLayout fixed = KeyboardLayout.byId(client.config.keyboardLanguage);
        if (fixed != null) return fixed;
        return system != null ? system : KeyboardLayout.ENGLISH;
    }

    /** The language key: the next of the player's own languages (Windows' list), or of every layout if they have one. */
    void nextLanguage() {
        List<KeyboardLayout> choices = new ArrayList<KeyboardLayout>(SystemKeyboard.installed());
        for (KeyboardLayout l : new KeyboardLayout[]{systemLanguage(), KeyboardLayout.forLanguage(client.mc.options.languageCode),
                KeyboardLayout.byId(client.config.keyboardLanguage), KeyboardLayout.ENGLISH}) {
            if (l != null && !choices.contains(l)) choices.add(l);
        }
        if (choices.size() < 2) choices = KeyboardLayout.ALL;
        int i = choices.indexOf(layout.language());
        chosen = choices.get((i + 1) % choices.size());
        layout.setLanguage(chosen);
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

        if (b.pressed(Action.KEY_PRESS, t)) {
            flash(layout.selected());
            apply(layout.press());
        }
        if (b.repeat(Action.KEY_BACKSPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) {
            flash(OnScreenKeyboard.Kind.BACKSPACE);
            Synthetic.key(InputConstants.KEY_BACKSPACE);
        }
        if (b.repeat(Action.KEY_SPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) {
            flash(OnScreenKeyboard.Kind.SPACE);
            Synthetic.type(" ");
        }
        if (b.pressed(Action.KEY_TAB, t)) {
            flash(OnScreenKeyboard.Kind.TAB);
            Synthetic.key(InputConstants.KEY_TAB);
        }
        if (b.pressed(Action.KEY_SHIFT, t)) {
            flash(OnScreenKeyboard.Kind.SHIFT);
            layout.toggleShift();
        }
        if (b.pressed(Action.KEY_SYMBOLS, t)) {
            flash(OnScreenKeyboard.Kind.SYMBOLS);
            layout.toggleSymbols();
        }
        if (b.pressed(Action.KEY_LANGUAGE, t)) {
            flash(OnScreenKeyboard.Kind.LANGUAGE);
            nextLanguage();
        }
        // Win+Space while the keyboard is up switches it too.
        long now = System.nanoTime();
        if (now - lastSystemCheck > 500_000_000L) {
            KeyboardLayout before = lastSystem;
            KeyboardLayout l = startLanguage();
            if (lastSystem != before && l != layout.language()) layout.setLanguage(l);
        }
        if (b.repeat(Action.KEY_CARET_LEFT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(InputConstants.KEY_LEFT);
        if (b.repeat(Action.KEY_CARET_RIGHT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(InputConstants.KEY_RIGHT);
        if (b.pressed(Action.KEY_ENTER, t)) {
            flash(OnScreenKeyboard.Kind.ENTER);
            enter();
        }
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
            case TAB:
                Synthetic.key(InputConstants.KEY_TAB);
                break;
            case LANGUAGE:
                nextLanguage();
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

    private void flash(OnScreenKeyboard.Key k) {
        flashKey = k;
        flashAt = System.nanoTime();
    }

    private void flash(OnScreenKeyboard.Kind kind) {
        for (List<OnScreenKeyboard.Key> row : layout.rows()) {
            for (OnScreenKeyboard.Key k : row) {
                if (k.kind == kind) {
                    flash(k);
                    return;
                }
            }
        }
    }

    /** The controller button that does what a special key does, shown on the key itself. */
    private static Action shortcut(OnScreenKeyboard.Kind kind) {
        switch (kind) {
            case SHIFT: return Action.KEY_SHIFT;
            case SYMBOLS: return Action.KEY_SYMBOLS;
            case TAB: return Action.KEY_TAB;
            case LANGUAGE: return Action.KEY_LANGUAGE;
            case SPACE: return Action.KEY_SPACE;
            case BACKSPACE: return Action.KEY_BACKSPACE;
            case ENTER: return Action.KEY_ENTER;
            case CLOSE: return Action.KEY_CLOSE;
            default: return null;
        }
    }

    void render(GuiGraphicsExtractor g, Screen screen) {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        Font font = client.mc.font;
        List<List<OnScreenKeyboard.Key>> rows = layout.rows();
        float units = layout.width();
        int unit = (int) Math.max(14, Math.min(26, (screen.width - 40) / units));
        int keyH = Math.max(15, Math.min(21, unit - 3));
        int gap = 3, pad = 8, headerH = 16, helpH = 13;
        EditBox field = ScreenInput.focusedEditBox(screen);
        int keysW = Math.round(units * unit) - gap;
        int panelW = keysW + pad * 2;
        int panelH = pad + headerH + 6 + rows.size() * (keyH + gap) - gap + 6 + helpH + pad - 4;
        int px = (screen.width - panelW) / 2;
        // Keep the text being typed in view: the panel goes to whichever half the text field isn't in.
        boolean bottomField = field != null ? field.getY() > screen.height / 2 : screen instanceof ChatScreen;
        int py = bottomField ? 8 : screen.height - panelH - 6;

        Ui.panel(g, px, py, panelW, panelH);
        int hx0 = px + pad, hy0 = py + pad;
        int chipW = language(g, font, hx0, hy0, headerH);
        if (field != null) preview(g, font, field, hx0 + chipW + 4, hy0, keysW - chipW - 4, headerH, now);
        int keysTop = hy0 + headerH + 6;

        // Keys, then the highlight sliding to the selected one, then a flash on the key just pressed, then labels.
        float tx = 0f, ty = 0f, tw = 0f;
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = keysTop + k.row * (keyH + gap);
                int kw = Math.round(k.width * unit) - gap;
                Ui.round(g, kx, ky + 1, kw, keyH, 0x50000000);
                Ui.round(g, kx, ky, kw, keyH, lit(k) ? Theme.KEY_ON : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.KEY : Theme.KEY_SPECIAL);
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
        Ui.round(g, Math.round(hx) - 1, Math.round(hy) - 1, Math.round(hw) + 2, keyH + 2, Theme.fade(Theme.ACCENT, 0.35f));
        Ui.round(g, Math.round(hx), Math.round(hy), Math.round(hw), keyH, Theme.ACCENT);
        float flash = flashKey == null ? 0f : 1f - (now - flashAt) / 1.8e8f;
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = keysTop + k.row * (keyH + gap);
                int kw = Math.round(k.width * unit) - gap;
                if (k == flashKey && flash > 0f) Ui.round(g, kx, ky, kw, keyH, Theme.fade(0xFFFFFFFF, 0.45f * flash));
                String label = layout.label(k);
                boolean selected = layout.isSelected(k);
                int color = selected ? Theme.ON_ACCENT : lit(k) ? Theme.ACCENT
                        : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.TEXT : Theme.MUTED;
                Action shortcut = shortcut(k.kind);
                Button b = shortcut != null ? client.config.bindings.get(shortcut) : null;
                int lx = kx, lw = kw;
                if (b != null && kw >= 30) {
                    // The button that does this key's job, on the key: no need to look anything up.
                    client.glyphs.draw(g, b, kx + 3, ky + (keyH - 9) / 2f, 9);
                    lx = kx + 12;
                    lw = kw - 12;
                }
                // Scripts the game draws small (Thai) get bigger key labels.
                float big = k.kind == OnScreenKeyboard.Kind.CHAR && small(label) ? 1.5f : 1f;
                String alt = layout.alternate(k);
                float altScale = alt != null && small(alt) ? 0.75f : 0.5f;
                float lx0 = lx + (lw - font.width(label) * big) / 2f + 0.5f, ly0 = ky + (keyH - 8 * big) / 2f + 1;
                if (alt != null && big > 1f) lx0 -= 2;
                text(g, font, label, lx0, ly0, big, color);
                if (alt != null) {
                    // The key's other character, small in the corner, like the print on a real keycap.
                    text(g, font, alt, kx + kw - 2 - font.width(alt) * altScale, ky + 2, altScale,
                            selected ? Theme.fade(Theme.ON_ACCENT, 0.65f) : Theme.FAINT);
                }
            }
        }

        // Under the keys: A types the selected key, LT changes language, the bumpers move the caret.
        int helpY = keysTop + rows.size() * (keyH + gap) - gap + 6;
        List<Object[]> help = new ArrayList<Object[]>();
        help.add(new Object[]{new Action[]{Action.KEY_PRESS}, "resincontroller.hint.key_press"});
        help.add(new Object[]{new Action[]{Action.KEY_LANGUAGE}, "resincontroller.hint.key_language"});
        if (field != null) help.add(new Object[]{new Action[]{Action.KEY_CARET_LEFT, Action.KEY_CARET_RIGHT}, "resincontroller.hint.key_caret"});
        int total = 0;
        for (Object[] h : help) total += ((Action[]) h[0]).length * 12 + font.width(Text.tr((String) h[1]).getString()) + 14;
        int x = px + (panelW - (total - 14)) / 2;
        for (Object[] h : help) {
            for (Action a : (Action[]) h[0]) {
                Button btn = client.config.bindings.get(a);
                if (btn != null) client.glyphs.draw(g, btn, x, helpY, 10);
                x += 12;
            }
            String text = Text.tr((String) h[1]).getString();
            g.text(font, text, x, helpY + 1, Theme.MUTED, false);
            x += font.width(text) + 14;
        }
    }

    private static void text(GuiGraphicsExtractor g, Font font, String text, float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    /** Thai: the game's font draws it at about half the height of Latin letters. */
    private static boolean small(String s) {
        if (s.isEmpty()) return false;
        int cp = s.codePointAt(0);
        return cp >= 0x0E00 && cp <= 0x0E7F;
    }

    /** The language chip at the top left: the language's own name and the button that changes it. Returns its width. */
    private int language(GuiGraphicsExtractor g, Font font, int x, int y, int h) {
        String name = layout.language().name;
        Button b = client.config.bindings.get(Action.KEY_LANGUAGE);
        int w = 6 + (b != null ? 12 : 0) + font.width(name) + 6;
        Ui.round(g, x, y, w, h, Theme.KEY_SPECIAL);
        int cx = x + 6;
        if (b != null) {
            client.glyphs.draw(g, b, cx, y + (h - 10) / 2f, 10);
            cx += 12;
        }
        g.text(font, name, cx, y + (h - 8) / 2 + 1, Theme.TEXT, false);
        return w;
    }

    /**
     * What is being typed, in a field at the top of the keyboard, with a blinking caret: the real text field can be at
     * the other end of the screen (chat), so this keeps eyes on the keys.
     */
    private void preview(GuiGraphicsExtractor g, Font font, EditBox field, int x, int y, int w, int h, long now) {
        Ui.round(g, x, y, w, h, Theme.KEY_SPECIAL);
        String value = field.getValue();
        int caret = Math.max(0, Math.min(value.length(), field.getCursorPosition()));
        int textX = x + 5, textY = y + (h - 8) / 2 + 1, avail = w - 10;
        if (value.isEmpty()) {
            g.text(font, Text.tr("resincontroller.keyboard.placeholder"), textX, textY, Theme.FAINT, false);
        } else {
            // Show the part around the caret when the text is longer than the field.
            int start = 0;
            while (start < caret && font.width(value.substring(start, caret)) > avail - 6) start++;
            String shown = font.plainSubstrByWidth(value.substring(start), avail);
            g.text(font, shown, textX, textY, Theme.TEXT, false);
            textX += font.width(value.substring(start, Math.min(caret, start + shown.length())));
        }
        if ((now / 530_000_000L) % 2 == 0) g.fill(textX, textY - 1, textX + 1, textY + 9, Theme.ACCENT);
    }

    private boolean lit(OnScreenKeyboard.Key k) {
        return (k.kind == OnScreenKeyboard.Kind.SHIFT && layout.shift())
                || (k.kind == OnScreenKeyboard.Kind.SYMBOLS && layout.symbols());
    }
}
