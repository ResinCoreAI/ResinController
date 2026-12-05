// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The layout and state of the on-screen keyboard: keys in rows, which one is selected, shift and symbol layers.
 * Knows nothing about drawing; the Minecraft layer draws {@link #rows()} and sends {@link #press()} results to the
 * focused text field.
 */
public final class OnScreenKeyboard {
    public enum Kind { CHAR, SHIFT, SYMBOLS, SPACE, BACKSPACE, ENTER, CLOSE }

    public static final class Key {
        public final Kind kind;
        /** Lower-case (or base layer) character for CHAR keys. */
        public final String base;
        /** Character with shift held. */
        public final String shifted;
        /** Character on the symbol layer. */
        public final String symbol;
        /** Position and width in key units (a letter key is 1 wide). */
        public final float x, width;
        public final int row;

        Key(Kind kind, String base, String shifted, String symbol, float x, float width, int row) {
            this.kind = kind;
            this.base = base;
            this.shifted = shifted;
            this.symbol = symbol;
            this.x = x;
            this.width = width;
            this.row = row;
        }

        public float centre() {
            return x + width / 2f;
        }
    }

    /** What a key press means for the text field. */
    public static final class Event {
        public static final Event NONE = new Event(null, null);
        public final Kind kind;
        public final String text;

        Event(Kind kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private static final String[] BASE = {"1234567890", "qwertyuiop", "asdfghjkl'", "zxcvbnm,.?"};
    private static final String[] SHIFT = {"!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL\"", "ZXCVBNM;:/"};
    private static final String[] SYMBOLS = {"1234567890", "-_=+[]{}\\|", "~`<>;:'\"/", "!?@#$%^&*,"};

    private final List<List<Key>> rows = new ArrayList<List<Key>>();
    private int row = 1, col = 0;
    private boolean shift, capsLock, symbols;

    public OnScreenKeyboard() {
        for (int r = 0; r < BASE.length; r++) {
            List<Key> keys = new ArrayList<Key>();
            float indent = r * 0.25f;
            for (int i = 0; i < BASE[r].length(); i++) {
                String sym = i < SYMBOLS[r].length() ? String.valueOf(SYMBOLS[r].charAt(i)) : String.valueOf(BASE[r].charAt(i));
                keys.add(new Key(Kind.CHAR, String.valueOf(BASE[r].charAt(i)), String.valueOf(SHIFT[r].charAt(i)), sym,
                        indent + i, 1f, r));
            }
            if (r == 3) keys.add(new Key(Kind.BACKSPACE, null, null, null, indent + BASE[r].length(), 1.5f, r));
            rows.add(Collections.unmodifiableList(keys));
        }
        List<Key> bottom = new ArrayList<Key>();
        bottom.add(new Key(Kind.SHIFT, null, null, null, 0f, 1.5f, 4));
        bottom.add(new Key(Kind.SYMBOLS, null, null, null, 1.5f, 1.5f, 4));
        bottom.add(new Key(Kind.SPACE, " ", " ", " ", 3f, 4.5f, 4));
        bottom.add(new Key(Kind.ENTER, null, null, null, 7.5f, 1.5f, 4));
        bottom.add(new Key(Kind.CLOSE, null, null, null, 9f, 1.5f, 4));
        rows.add(Collections.unmodifiableList(bottom));
    }

    public List<List<Key>> rows() {
        return Collections.unmodifiableList(rows);
    }

    /** Widest row, in key units. */
    public float width() {
        float w = 0f;
        for (List<Key> r : rows) {
            Key last = r.get(r.size() - 1);
            w = Math.max(w, last.x + last.width);
        }
        return w;
    }

    public Key selected() {
        return rows.get(row).get(col);
    }

    public boolean isSelected(Key k) {
        return selected() == k;
    }

    public void select(int r, int c) {
        row = Math.max(0, Math.min(rows.size() - 1, r));
        col = Math.max(0, Math.min(rows.get(row).size() - 1, c));
    }

    /** Selects the key showing this character on the current layer, for tests and scripted typing. */
    public boolean selectChar(String s) {
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < rows.get(r).size(); c++) {
                Key k = rows.get(r).get(c);
                if (k.kind == Kind.CHAR && s.equals(label(k))) {
                    select(r, c);
                    return true;
                }
            }
        }
        return false;
    }

    /** Moves the selection; left and right wrap around a row, up and down pick the key closest in x. */
    public void move(Direction d) {
        List<Key> current = rows.get(row);
        if (d == Direction.LEFT) col = (col - 1 + current.size()) % current.size();
        else if (d == Direction.RIGHT) col = (col + 1) % current.size();
        else {
            float cx = current.get(col).centre();
            row = (row + (d == Direction.DOWN ? 1 : -1) + rows.size()) % rows.size();
            col = closest(rows.get(row), cx);
        }
    }

    private static int closest(List<Key> keys, float cx) {
        int best = 0;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < keys.size(); i++) {
            Key k = keys.get(i);
            if (cx >= k.x && cx < k.x + k.width) return i;
            float d = Math.abs(k.centre() - cx);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    /** The text a key shows on the current layer. */
    public String label(Key k) {
        switch (k.kind) {
            case CHAR:
                return symbols ? k.symbol : (shift || capsLock) ? k.shifted : k.base;
            case SPACE:
                return "space";
            case SHIFT:
                return capsLock ? "CAPS" : "shift";
            case SYMBOLS:
                return symbols ? "abc" : "#+=";
            case BACKSPACE:
                return "←";
            case ENTER:
                return "enter";
            case CLOSE:
                return "done";
            default:
                return "";
        }
    }

    public Event press() {
        return press(selected());
    }

    public Event press(Key k) {
        switch (k.kind) {
            case CHAR: {
                String text = label(k);
                if (shift && !capsLock) shift = false;
                return new Event(Kind.CHAR, text);
            }
            case SPACE:
                return new Event(Kind.SPACE, " ");
            case SHIFT:
                toggleShift();
                return Event.NONE;
            case SYMBOLS:
                symbols = !symbols;
                return Event.NONE;
            default:
                return new Event(k.kind, null);
        }
    }

    /** Shift once for one capital, twice for caps lock, a third time to turn it off. */
    public void toggleShift() {
        if (capsLock) {
            capsLock = false;
            shift = false;
        } else if (shift) {
            capsLock = true;
        } else {
            shift = true;
        }
    }

    public void toggleSymbols() {
        symbols = !symbols;
    }

    public boolean shift() {
        return shift || capsLock;
    }

    public boolean symbols() {
        return symbols;
    }

    public void reset() {
        row = 1;
        col = 0;
        shift = capsLock = symbols = false;
    }
}
