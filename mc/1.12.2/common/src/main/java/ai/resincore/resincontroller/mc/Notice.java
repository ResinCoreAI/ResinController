// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ui.Theme;

/** A small "controller connected" card in the top right corner for a few seconds, over the game and over screens. */
final class Notice {
    private static final long SHOW = 3_500_000_000L;

    private String title, detail;
    private long since;

    void show(String title, String detail) {
        this.title = title;
        this.detail = detail;
        since = System.nanoTime();
    }

    boolean visible() {
        return title != null && System.nanoTime() - since < SHOW;
    }

    void render(int screenWidth) {
        if (!visible()) return;
        long age = System.nanoTime() - since;
        // Slides in from the right edge and back out.
        float in = Math.min(1f, age / 2.5e8f), out = Math.min(1f, (SHOW - age) / 2.5e8f);
        float shown = Math.min(in, out);
        int w = Math.max(Ui.width(title), Ui.width(detail)) + 16, h = 30;
        int x = Math.round(screenWidth - (w + 6) * shown), y = 6;
        Ui.panel(x, y, w, h);
        Ui.fill(x + 1, y + 3, x + 3, y + h - 3, Theme.ACCENT);
        Ui.text(title, x + 8, y + 6, Theme.TEXT);
        Ui.text(detail, x + 8, y + 17, Theme.MUTED);
    }
}
