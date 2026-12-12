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
import ai.resincore.resincontroller.core.ui.Theme;
import ai.resincore.resincontroller.lwjgl2.WindowsKeyboard;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiEditSign;
import org.lwjgl.input.Keyboard;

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
    private float hx, hy, hw;
    private boolean snap = true;
    private long lastFrame;
    private OnScreenKeyboard.Key flashKey;
    private long flashAt;
    private KeyboardLayout chosen;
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

    /** After clicking a text field: the click reaches it on the next tick, the keyboard opens now. */
    void openSoon() {
        open();
    }

    void close() {
        open = false;
    }

    void toggle(GuiScreen screen) {
        if (open) close();
        else if (wantsText(screen)) open();
    }

    void onScreenChanged(GuiScreen screen) {
        close();
        if (screen != null && client.controllerMode() && client.config.keyboardAuto && typingScreen(screen)) open();
    }

    static boolean typingScreen(GuiScreen s) {
        return s instanceof GuiChat || s instanceof GuiEditSign || s instanceof GuiScreenBook;
    }

    static boolean wantsText(GuiScreen s) {
        return s != null && (typingScreen(s) || ScreenInput.focusedField(s) != null);
    }

    private KeyboardLayout systemLanguage() {
        KeyboardLayout l = WindowsKeyboard.current();
        return l != null ? l : KeyboardLayout.forLanguage(client.mc.gameSettings.language);
    }

    private KeyboardLayout startLanguage() {
        KeyboardLayout system = systemLanguage();
        lastSystemCheck = System.nanoTime();
        if (system != lastSystem) {
            lastSystem = system;
            chosen = null;
        }
        if (chosen != null) return chosen;
        KeyboardLayout fixed = KeyboardLayout.byId(client.config.keyboardLanguage);
        if (fixed != null) return fixed;
        return system != null ? system : KeyboardLayout.ENGLISH;
    }

    void nextLanguage() {
        List<KeyboardLayout> choices = new ArrayList<KeyboardLayout>(WindowsKeyboard.installed());
        for (KeyboardLayout l : new KeyboardLayout[]{systemLanguage(), KeyboardLayout.forLanguage(client.mc.gameSettings.language),
                KeyboardLayout.byId(client.config.keyboardLanguage), KeyboardLayout.ENGLISH}) {
            if (l != null && !choices.contains(l)) choices.add(l);
        }
        if (choices.size() < 2) choices = KeyboardLayout.ALL;
        int i = choices.indexOf(layout.language());
        chosen = choices.get((i + 1) % choices.size());
        layout.setLanguage(chosen);
    }

    void frame(GuiScreen screen, float dt) {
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
            Synthetic.key(Keyboard.KEY_BACK);
        }
        if (b.repeat(Action.KEY_SPACE, t, REPEAT_DELAY, REPEAT_INTERVAL)) {
            flash(OnScreenKeyboard.Kind.SPACE);
            Synthetic.type(" ");
        }
        if (b.pressed(Action.KEY_TAB, t)) {
            flash(OnScreenKeyboard.Kind.TAB);
            Synthetic.key(Keyboard.KEY_TAB);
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
        long now = System.nanoTime();
        if (now - lastSystemCheck > 500_000_000L) {
            KeyboardLayout before = lastSystem;
            KeyboardLayout l = startLanguage();
            if (lastSystem != before && l != layout.language()) layout.setLanguage(l);
        }
        if (b.repeat(Action.KEY_CARET_LEFT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(Keyboard.KEY_LEFT);
        if (b.repeat(Action.KEY_CARET_RIGHT, t, REPEAT_DELAY, REPEAT_INTERVAL)) Synthetic.key(Keyboard.KEY_RIGHT);
        if (b.pressed(Action.KEY_ENTER, t)) {
            flash(OnScreenKeyboard.Kind.ENTER);
            enter(screen);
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
                Synthetic.key(Keyboard.KEY_BACK);
                break;
            case TAB:
                Synthetic.key(Keyboard.KEY_TAB);
                break;
            case LANGUAGE:
                nextLanguage();
                break;
            case ENTER:
                enter(client.mc.currentScreen);
                break;
            case CLOSE:
                close();
                break;
            default:
                break;
        }
    }

    private void enter(GuiScreen screen) {
        Synthetic.key(Keyboard.KEY_RETURN, '\r');
        // Enter in a plain text field finishes typing; screens that close on enter (chat) close the keyboard anyway.
        if (!typingScreen(screen)) close();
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

    void render(GuiScreen screen) {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        List<List<OnScreenKeyboard.Key>> rows = layout.rows();
        float units = layout.width();
        int unit = (int) Math.max(14, Math.min(26, (screen.width - 40) / units));
        int keyH = Math.max(15, Math.min(21, unit - 3));
        int gap = 3, pad = 8, headerH = 16, helpH = 13;
        GuiTextField field = ScreenInput.focusedField(screen);
        int keysW = Math.round(units * unit) - gap;
        int panelW = keysW + pad * 2;
        int panelH = pad + headerH + 6 + rows.size() * (keyH + gap) - gap + 6 + helpH + pad - 4;
        int px = (screen.width - panelW) / 2;
        boolean bottomField = field != null ? Versioned.y(field) > screen.height / 2 : screen instanceof GuiChat;
        int py = bottomField ? 8 : screen.height - panelH - 6;

        Ui.panel(px, py, panelW, panelH);
        int hx0 = px + pad, hy0 = py + pad;
        int chipW = language(hx0, hy0, headerH);
        if (field != null) preview(field, hx0 + chipW + 4, hy0, keysW - chipW - 4, headerH, now);
        int keysTop = hy0 + headerH + 6;

        float tx = 0f, ty = 0f, tw = 0f;
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = keysTop + k.row * (keyH + gap);
                int kw = Math.round(k.width * unit) - gap;
                Ui.round(kx, ky + 1, kw, keyH, 0x50000000);
                Ui.round(kx, ky, kw, keyH, lit(k) ? Theme.KEY_ON : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.KEY : Theme.KEY_SPECIAL);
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
        Ui.round(Math.round(hx) - 1, Math.round(hy) - 1, Math.round(hw) + 2, keyH + 2, Theme.fade(Theme.ACCENT, 0.35f));
        Ui.round(Math.round(hx), Math.round(hy), Math.round(hw), keyH, Theme.ACCENT);
        float flash = flashKey == null ? 0f : 1f - (now - flashAt) / 1.8e8f;
        for (List<OnScreenKeyboard.Key> row : rows) {
            for (OnScreenKeyboard.Key k : row) {
                int kx = px + pad + Math.round(k.x * unit), ky = keysTop + k.row * (keyH + gap);
                int kw = Math.round(k.width * unit) - gap;
                if (k == flashKey && flash > 0f) Ui.round(kx, ky, kw, keyH, Theme.fade(0xFFFFFFFF, 0.45f * flash));
                String label = layout.label(k);
                boolean selected = layout.isSelected(k);
                int color = selected ? Theme.ON_ACCENT : lit(k) ? Theme.ACCENT
                        : k.kind == OnScreenKeyboard.Kind.CHAR ? Theme.TEXT : Theme.MUTED;
                Action shortcut = shortcut(k.kind);
                Button b = shortcut != null ? client.config.bindings.get(shortcut) : null;
                int lx = kx, lw = kw;
                if (b != null && kw >= 30) {
                    client.glyphs.draw(b, kx + 3, ky + (keyH - 9) / 2f, 9);
                    lx = kx + 12;
                    lw = kw - 12;
                }
                float big = k.kind == OnScreenKeyboard.Kind.CHAR && small(label) ? 1.5f : 1f;
                String alt = layout.alternate(k);
                float altScale = alt != null && small(alt) ? 0.75f : 0.5f;
                float lx0 = lx + (lw - Ui.width(label) * big) / 2f + 0.5f, ly0 = ky + (keyH - 8 * big) / 2f + 1;
                if (alt != null && big > 1f) lx0 -= 2;
                Ui.text(label, lx0, ly0, big, color);
                if (alt != null) {
                    Ui.text(alt, kx + kw - 2 - Ui.width(alt) * altScale, ky + 2, altScale,
                            selected ? Theme.fade(Theme.ON_ACCENT, 0.65f) : Theme.FAINT);
                }
            }
        }

        int helpY = keysTop + rows.size() * (keyH + gap) - gap + 6;
        List<Object[]> help = new ArrayList<Object[]>();
        help.add(new Object[]{new Action[]{Action.KEY_PRESS}, "resincontroller.hint.key_press"});
        help.add(new Object[]{new Action[]{Action.KEY_LANGUAGE}, "resincontroller.hint.key_language"});
        if (field != null) help.add(new Object[]{new Action[]{Action.KEY_CARET_LEFT, Action.KEY_CARET_RIGHT}, "resincontroller.hint.key_caret"});
        int total = 0;
        for (Object[] h : help) total += ((Action[]) h[0]).length * 12 + Ui.width(Text.tr((String) h[1])) + 14;
        int x = px + (panelW - (total - 14)) / 2;
        for (Object[] h : help) {
            for (Action a : (Action[]) h[0]) {
                Button btn = client.config.bindings.get(a);
                if (btn != null) client.glyphs.draw(btn, x, helpY, 10);
                x += 12;
            }
            String text = Text.tr((String) h[1]);
            Ui.text(text, x, helpY + 1, Theme.MUTED);
            x += Ui.width(text) + 14;
        }
    }

    /** Thai: the game's font draws it at about half the height of Latin letters. */
    private static boolean small(String s) {
        if (s.isEmpty()) return false;
        int cp = s.codePointAt(0);
        return cp >= 0x0E00 && cp <= 0x0E7F;
    }

    private int language(int x, int y, int h) {
        String name = layout.language().name;
        Button b = client.config.bindings.get(Action.KEY_LANGUAGE);
        int w = 6 + (b != null ? 12 : 0) + Ui.width(name) + 6;
        Ui.round(x, y, w, h, Theme.KEY_SPECIAL);
        int cx = x + 6;
        if (b != null) {
            client.glyphs.draw(b, cx, y + (h - 10) / 2f, 10);
            cx += 12;
        }
        Ui.text(name, cx, y + (h - 8) / 2 + 1, Theme.TEXT);
        return w;
    }

    private void preview(GuiTextField field, int x, int y, int w, int h, long now) {
        Ui.round(x, y, w, h, Theme.KEY_SPECIAL);
        String value = field.getText();
        int caret = Math.max(0, Math.min(value.length(), field.getCursorPosition()));
        int textX = x + 5, textY = y + (h - 8) / 2 + 1, avail = w - 10;
        if (value.isEmpty()) {
            Ui.text(Text.tr("resincontroller.keyboard.placeholder"), textX, textY, Theme.FAINT);
        } else {
            int start = 0;
            while (start < caret && Ui.width(value.substring(start, caret)) > avail - 6) start++;
            String shown = Ui.font().trimStringToWidth(value.substring(start), avail);
            Ui.text(shown, textX, textY, Theme.TEXT);
            textX += Ui.width(value.substring(start, Math.min(caret, start + shown.length())));
        }
        if ((now / 530_000_000L) % 2 == 0) Ui.fill(textX, textY - 1, textX + 1, textY + 9, Theme.ACCENT);
    }

    private boolean lit(OnScreenKeyboard.Key k) {
        return (k.kind == OnScreenKeyboard.Kind.SHIFT && layout.shift())
                || (k.kind == OnScreenKeyboard.Kind.SYMBOLS && layout.symbols());
    }
}
