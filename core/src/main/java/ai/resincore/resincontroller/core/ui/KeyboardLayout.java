// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The characters of one keyboard language: four rows (number row, then the three letter rows), each key with its
 * plain and shifted character, in the order of that language's usual PC layout. Special keys are added by
 * {@link OnScreenKeyboard}.
 */
public final class KeyboardLayout {
    /** Short code, also used in the config file: en, th, ru, de, fr. */
    public final String id;
    /** The language's own name for itself, shown on the language key. */
    public final String name;
    final List<String[]> base, shifted;

    private KeyboardLayout(String id, String name, String[] base, String[] shifted) {
        this.id = id;
        this.name = name;
        this.base = split(base);
        this.shifted = split(shifted);
        for (int r = 0; r < base.length; r++) {
            if (this.base.get(r).length != this.shifted.get(r).length) {
                throw new IllegalStateException(id + " row " + r + " has a different number of shifted keys");
            }
        }
    }

    /** One string per row, one code point per key (Thai vowels and tone marks are single combining code points). */
    private static List<String[]> split(String[] rows) {
        List<String[]> out = new ArrayList<String[]>();
        for (String row : rows) {
            List<String> keys = new ArrayList<String>();
            for (int i = 0; i < row.length(); ) {
                int cp = row.codePointAt(i);
                keys.add(new String(Character.toChars(cp)));
                i += Character.charCount(cp);
            }
            out.add(keys.toArray(new String[0]));
        }
        return Collections.unmodifiableList(out);
    }

    public static final KeyboardLayout ENGLISH = new KeyboardLayout("en", "English",
            new String[]{"1234567890", "qwertyuiop", "asdfghjkl'", "zxcvbnm,.?"},
            new String[]{"!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL\"", "ZXCVBNM;:/"});

    /** Thai Kedmanee, the standard Thai PC layout. */
    public static final KeyboardLayout THAI = new KeyboardLayout("th", "ไทย",
            new String[]{"ๅ/-ภถุึคตจขช", "ๆไำพะัีรนยบลฃ", "ฟหกดเ้่าสวง", "ผปแอิืทมใฝ"},
            new String[]{"+๑๒๓๔ู฿๕๖๗๘๙", "๐\"ฎฑธํ๊ณฯญฐ,ฅ", "ฤฆฏโฌ็๋ษศซ.", "()ฉฮฺ์?ฒฬฦ"});

    public static final KeyboardLayout RUSSIAN = new KeyboardLayout("ru", "Русский",
            new String[]{"1234567890", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю."},
            new String[]{"!\"№;%:?*()", "ЙЦУКЕНГШЩЗХЪ", "ФЫВАПРОЛДЖЭ", "ЯЧСМИТЬБЮ,"});

    public static final KeyboardLayout GERMAN = new KeyboardLayout("de", "Deutsch",
            new String[]{"1234567890ß", "qwertzuiopü", "asdfghjklöä", "yxcvbnm,.-"},
            new String[]{"!\"§$%&/()=?", "QWERTZUIOPÜ", "ASDFGHJKLÖÄ", "YXCVBNM;:_"});

    public static final KeyboardLayout FRENCH = new KeyboardLayout("fr", "Français",
            new String[]{"&é\"'(-è_çà", "azertyuiop", "qsdfghjklmù", "wxcvbn,;:!"},
            new String[]{"1234567890", "AZERTYUIOP", "QSDFGHJKLM%", "WXCVBN?./§"});

    /** The symbol layer every language shares. */
    static final KeyboardLayout SYMBOLS = new KeyboardLayout("sym", "#+=",
            new String[]{"1234567890", "-_=+[]{}\\|", "~`<>;:'\"/", "!?@#$%^&*,"},
            new String[]{"1234567890", "-_=+[]{}\\|", "~`<>;:'\"/", "!?@#$%^&*,"});

    public static final List<KeyboardLayout> ALL = Collections.unmodifiableList(Arrays.asList(ENGLISH, THAI, RUSSIAN, GERMAN, FRENCH));

    /** A layout by its id, or null. */
    public static KeyboardLayout byId(String id) {
        if (id == null) return null;
        for (KeyboardLayout l : ALL) if (l.id.equalsIgnoreCase(id.trim())) return l;
        return null;
    }

    /**
     * The layout for a language tag such as {@code th_th}, {@code th-TH}, {@code fr_ca} or {@code de}, or null when
     * there is none (Canadian French and Swiss French type on other layouts, so they get none).
     */
    public static KeyboardLayout forLanguage(String tag) {
        if (tag == null || tag.isEmpty()) return null;
        String t = tag.toLowerCase(Locale.ROOT).replace('-', '_');
        if (t.equals("fr_ca") || t.equals("fr_ch")) return null;
        int cut = t.indexOf('_');
        return byId(cut < 0 ? t : t.substring(0, cut));
    }

    /** The layout for a Windows language id (the low word of a keyboard layout handle), or null. */
    public static KeyboardLayout forWindowsLanguage(int langId) {
        switch (langId & 0x3FF) {
            case 0x09: return ENGLISH;
            case 0x1E: return THAI;
            case 0x19: return RUSSIAN;
            case 0x07: return GERMAN;
            // French (France, Belgium, Luxembourg, Monaco) types on AZERTY; Canadian and Swiss French don't.
            case 0x0C: return (langId & 0xFFFF) == 0x0C0C || (langId & 0xFFFF) == 0x100C ? null : FRENCH;
            default: return null;
        }
    }

    @Override
    public String toString() {
        return id;
    }
}
