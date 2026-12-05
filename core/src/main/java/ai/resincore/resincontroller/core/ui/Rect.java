// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

/** An axis-aligned rectangle in screen units, with an optional tag the caller can use to find what it was. */
public final class Rect {
    public final float x, y, w, h;
    public final Object tag;

    public Rect(float x, float y, float w, float h, Object tag) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.tag = tag;
    }

    public Rect(float x, float y, float w, float h) {
        this(x, y, w, h, null);
    }

    public float cx() {
        return x + w / 2f;
    }

    public float cy() {
        return y + h / 2f;
    }

    public boolean contains(float px, float py) {
        return px >= x && py >= y && px < x + w && py < y + h;
    }

    @Override
    public String toString() {
        return "[" + x + "," + y + " " + w + "x" + h + (tag != null ? " " + tag : "") + "]";
    }
}
