// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.glyph;

/**
 * A small ARGB image with anti-aliased shape filling, enough to draw button glyphs in code. Shapes are tests on a
 * point; each pixel is sampled 4x4 times and blended over what is already there.
 */
public final class Canvas {
    public interface Shape {
        boolean in(float x, float y);
    }

    private static final int SAMPLES = 4;

    public final int width, height;
    /** Pixels, row by row, 0xAARRGGBB. */
    public final int[] argb;
    private float ox, oy;

    public Canvas(int width, int height) {
        this.width = width;
        this.height = height;
        this.argb = new int[width * height];
    }

    /** Shapes after this are drawn shifted by (x, y); used to draw each glyph into its atlas cell. */
    public void origin(float x, float y) {
        ox = x;
        oy = y;
    }

    public void fill(Shape s, int color) {
        fill(s, color, 0, 0, width, height);
    }

    /** Fills only inside the given pixel box (relative to the origin), which keeps atlas drawing fast. */
    public void fill(Shape s, int color, int bx, int by, int bw, int bh) {
        int x0 = Math.max(0, (int) ox + bx), y0 = Math.max(0, (int) oy + by);
        int x1 = Math.min(width, (int) ox + bx + bw), y1 = Math.min(height, (int) oy + by + bh);
        float step = 1f / SAMPLES;
        for (int py = y0; py < y1; py++) {
            for (int px = x0; px < x1; px++) {
                int hits = 0;
                for (int sy = 0; sy < SAMPLES; sy++) {
                    for (int sx = 0; sx < SAMPLES; sx++) {
                        if (s.in(px - ox + (sx + 0.5f) * step, py - oy + (sy + 0.5f) * step)) hits++;
                    }
                }
                if (hits > 0) blend(px, py, color, hits / (float) (SAMPLES * SAMPLES));
            }
        }
    }

    private void blend(int px, int py, int color, float coverage) {
        int i = py * width + px;
        float sa = ((color >>> 24) / 255f) * coverage;
        int dst = argb[i];
        float da = (dst >>> 24) / 255f;
        float oa = sa + da * (1f - sa);
        if (oa <= 0f) return;
        int r = mix((color >> 16) & 255, (dst >> 16) & 255, sa, da, oa);
        int g = mix((color >> 8) & 255, (dst >> 8) & 255, sa, da, oa);
        int b = mix(color & 255, dst & 255, sa, da, oa);
        argb[i] = (Math.round(oa * 255f) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mix(int s, int d, float sa, float da, float oa) {
        return Math.min(255, Math.round((s * sa + d * da * (1f - sa)) / oa));
    }

    // ---- shapes ----

    public static Shape circle(final float cx, final float cy, final float r) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                float dx = x - cx, dy = y - cy;
                return dx * dx + dy * dy <= r * r;
            }
        };
    }

    public static Shape ring(final float cx, final float cy, final float r, final float thickness) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                float dx = x - cx, dy = y - cy;
                float d = dx * dx + dy * dy;
                float ri = r - thickness;
                return d <= r * r && d >= ri * ri;
            }
        };
    }

    public static Shape roundRect(final float x0, final float y0, final float x1, final float y1, final float radius) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                if (x < x0 || x > x1 || y < y0 || y > y1) return false;
                float cx = Math.max(x0 + radius, Math.min(x1 - radius, x));
                float cy = Math.max(y0 + radius, Math.min(y1 - radius, y));
                float dx = x - cx, dy = y - cy;
                return dx * dx + dy * dy <= radius * radius;
            }
        };
    }

    public static Shape rect(float x0, float y0, float x1, float y1) {
        return roundRect(x0, y0, x1, y1, 0f);
    }

    /** A thick line with round ends. */
    public static Shape segment(final float ax, final float ay, final float bx, final float by, final float thickness) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                float vx = bx - ax, vy = by - ay;
                float len2 = vx * vx + vy * vy;
                float t = len2 == 0f ? 0f : Math.max(0f, Math.min(1f, ((x - ax) * vx + (y - ay) * vy) / len2));
                float dx = x - (ax + t * vx), dy = y - (ay + t * vy);
                return dx * dx + dy * dy <= thickness * thickness / 4f;
            }
        };
    }

    /** A filled polygon (even-odd rule), points as x0, y0, x1, y1, ... */
    public static Shape polygon(final float... pts) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                boolean inside = false;
                int n = pts.length / 2;
                for (int i = 0, j = n - 1; i < n; j = i++) {
                    float xi = pts[i * 2], yi = pts[i * 2 + 1], xj = pts[j * 2], yj = pts[j * 2 + 1];
                    if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside;
                }
                return inside;
            }
        };
    }

    public static Shape union(final Shape... shapes) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                for (Shape s : shapes) if (s.in(x, y)) return true;
                return false;
            }
        };
    }

    public static Shape minus(final Shape a, final Shape b) {
        return new Shape() {
            @Override
            public boolean in(float x, float y) {
                return a.in(x, y) && !b.in(x, y);
            }
        };
    }
}
