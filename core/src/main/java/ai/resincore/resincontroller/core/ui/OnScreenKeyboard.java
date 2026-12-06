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
    public enum Kind { CHAR, SHIFT, SYMBOLS, LANGUAGE, TAB, SPACE, BACKSPACE, ENTER, CLOSE }

    public static final class Key {
        public final Kind kind;
        /** Plain character for CHAR keys. */
        public final String base;
        /** Character with shift held. */
        public final String shifted;
        /** Position and width in key units (a letter key is 1 wide). */
        public final float x, width;
        public final int row;

        Key(Kind kind, String base, String shifted, float x, float width, int row) {
            this.kind = kind;
            this.base = base;
            this.shifted = shifted;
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

    /** Shift and backspace on either side of the last letter row, phone style. */
    private static final float SHIFT_W = 1.5f, BACKSPACE_W = 1.5f;
    /** Every language's keyboard is this wide, so switching language never resizes it. */
    private static final float WIDTH;

    static {
        float w = 0f;
        List<KeyboardLayout> all = new ArrayList<KeyboardLayout>(KeyboardLayout.ALL);
        all.add(KeyboardLayout.SYMBOLS);
        for (KeyboardLayout l : all) {
            for (int r = 0; r < l.base.size(); r++) {
                w = Math.max(w, l.base.get(r).length + (r == l.base.size() - 1 ? SHIFT_W + BACKSPACE_W : 0f));
            }
        }
        WIDTH = w;
    }

    private final List<List<Key>> rows = new ArrayList<List<Key>>();
    private KeyboardLayout language = KeyboardLayout.ENGLISH;
    private int row = 1, col = 0;
    private boolean shift, capsLock, symbols;

    public OnScreenKeyboard() {
        build();
    }

    /** Lays out the keys of the current language (or the symbol layer), centring each row. */
    private void build() {
        rows.clear();
        KeyboardLayout l = symbols ? KeyboardLayout.SYMBOLS : language;
        int last = l.base.size() - 1;
        for (int r = 0; r <= last; r++) {
            String[] base = l.base.get(r), shifted = l.shifted.get(r);
            float w = base.length + (r == last ? SHIFT_W + BACKSPACE_W : 0f);
            float x = (WIDTH - w) / 2f;
            List<Key> keys = new ArrayList<Key>();
            if (r == last) {
                keys.add(new Key(Kind.SHIFT, null, null, x, SHIFT_W, r));
                x += SHIFT_W;
            }
            for (int i = 0; i < base.length; i++) keys.add(new Key(Kind.CHAR, base[i], shifted[i], x + i, 1f, r));
            if (r == last) keys.add(new Key(Kind.BACKSPACE, null, null, x + base.length, BACKSPACE_W, r));
            rows.add(Collections.unmodifiableList(keys));
        }
        // The bottom row spans the whole width; the space bar takes what the other keys leave.
        int r = rows.size();
        float[] widths = {1.5f, 1.5f, 1.5f, 0f, 1.75f, 1.75f};
        Kind[] kinds = {Kind.SYMBOLS, Kind.LANGUAGE, Kind.TAB, Kind.SPACE, Kind.ENTER, Kind.CLOSE};
        float fixed = 0f;
        for (float w : widths) fixed += w;
        List<Key> bottom = new ArrayList<Key>();
        float x = 0f;
        for (int i = 0; i < kinds.length; i++) {
            float w = kinds[i] == Kind.SPACE ? WIDTH - fixed : widths[i];
            String text = kinds[i] == Kind.SPACE ? " " : null;
            bottom.add(new Key(kinds[i], text, text, x, w, r));
            x += w;
        }
        rows.add(Collections.unmodifiableList(bottom));
    }

    /** Rebuilds the keys and keeps the selection on the same row, on the key closest to where it was. */
    private void rebuild() {
        float cx = selected().centre();
        int r = row;
        build();
        row = Math.min(r, rows.size() - 1);
        col = closest(rows.get(row), cx);
    }

    public List<List<Key>> rows() {
        return Collections.unmodifiableList(rows);
    }

    /** Widest row, in key units. */
    public float width() {
        return WIDTH;
    }

    public KeyboardLayout language() {
        return language;
    }

    public void setLanguage(KeyboardLayout l) {
        if (l == null || l == language) return;
        language = l;
        rebuild();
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

    /** Selects the first key of a kind (the space bar, the language key...). */
    public boolean selectKind(Kind kind) {
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < rows.get(r).size(); c++) {
                if (rows.get(r).get(c).kind == kind) {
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
                return shift() && !symbols ? k.shifted : k.base;
            case SPACE:
                return "space";
            case SHIFT:
                return capsLock ? "CAPS" : "shift";
            case SYMBOLS:
                return symbols ? "abc" : "#+=";
            case LANGUAGE:
                return language.id.toUpperCase(java.util.Locale.ROOT);
            case BACKSPACE:
                return "←";
            case TAB:
                return "tab";
            case ENTER:
                return "enter";
            case CLOSE:
                return "done";
            default:
                return "";
        }
    }

    /**
     * The other character of a letter key (the shifted one, or the plain one while shifted), when it is more than a
     * change of case: shown small in the key's corner, so a whole layer can be read without pressing shift.
     */
    public String alternate(Key k) {
        if (k.kind != Kind.CHAR || symbols) return null;
        String other = shift() ? k.base : k.shifted;
        String shown = label(k);
        if (other.equals(shown) || other.equalsIgnoreCase(shown)) return null;
        return other;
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
                toggleSymbols();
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
        rebuild();
    }

    public boolean shift() {
        return shift || capsLock;
    }

    public boolean symbols() {
        return symbols;
    }

    public void reset() {
        shift = capsLock = false;
        if (symbols) {
            symbols = false;
            build();
        }
        row = 1;
        col = 0;
    }
}
