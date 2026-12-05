// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

/** The overlay's colours (ARGB): flat, neutral and dark, with one soft accent. */
public final class Theme {
    private Theme() {}

    /** Panels behind hints, the keyboard and the controller card. */
    public static final int PANEL = 0xF20F1114;
    public static final int PANEL_BORDER = 0xFF2B2F37;
    /** A faint shadow under panels, so they lift off busy backgrounds. */
    public static final int SHADOW = 0x55000000;

    public static final int KEY = 0xFF282C34;
    public static final int KEY_SPECIAL = 0xFF1D2026;
    public static final int KEY_ON = 0xFF2E3D57;

    public static final int ACCENT = 0xFF8AB4F8;
    public static final int ON_ACCENT = 0xFF0D1117;

    public static final int TEXT = 0xFFE8EAED;
    public static final int MUTED = 0xFF9AA0A6;
    public static final int FAINT = 0xFF5F6368;
    public static final int GOOD = 0xFF81C995;
    public static final int BAD = 0xFFF28B82;

    /** Section rule lines. */
    public static final int RULE = 0x40FFFFFF;

    /** {@code argb} with its alpha multiplied by {@code a} (0..1). */
    public static int fade(int argb, float a) {
        int alpha = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, a)));
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    /** Moves {@code from} towards {@code to}, quickly at first: frame-rate independent easing. */
    public static float approach(float from, float to, float seconds, float speed) {
        return to + (from - to) * (float) Math.exp(-speed * seconds);
    }
}
