// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.ui;

import java.util.List;

/**
 * Picks the target a D-pad press should jump to: the nearest one in that direction, preferring targets in line
 * with the cursor over ones that are closer but off to the side.
 */
public final class Snap {
    /** How much sideways distance costs compared with distance in the pressed direction. */
    private static final float SIDEWAYS = 2.5f;
    /** How far a target may reach back over the starting point and still count as lying in that direction. */
    private static final float EDGE = 2f;

    private Snap() {}

    /** Index of the best target, or -1 when nothing lies in that direction. */
    public static int pick(List<Rect> targets, float px, float py, Direction d) {
        int best = -1;
        float bestScore = Float.MAX_VALUE;
        for (int i = 0; i < targets.size(); i++) {
            Rect r = targets.get(i);
            if (r.contains(px, py)) continue;
            // Distance from the cursor to the rectangle's nearest edge along the pressed direction, so a wide
            // button right below counts as close even if its centre is far to the side.
            float along, side;
            if (d.dx != 0) {
                along = d.dx > 0 ? r.x - px : px - (r.x + r.w);
                // Only targets wholly past the point count: a wide button above that also reaches this far
                // sideways is "up", not "left".
                if (along < -EDGE) continue;
                along = Math.max(along, 0f) + 0.01f;
                side = distanceOutside(py, r.y, r.y + r.h);
            } else {
                along = d.dy > 0 ? r.y - py : py - (r.y + r.h);
                if (along < -EDGE) continue;
                along = Math.max(along, 0f) + 0.01f;
                side = distanceOutside(px, r.x, r.x + r.w);
            }
            float score = along + side * SIDEWAYS;
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /** Index of the target under the point, or nearest to it, or -1 if there are none. */
    public static int nearest(List<Rect> targets, float px, float py) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < targets.size(); i++) {
            Rect r = targets.get(i);
            if (r.contains(px, py)) return i;
            float dx = r.cx() - px, dy = r.cy() - py;
            float dist = dx * dx + dy * dy;
            // best < 0: a cursor that is not a number (a window with no size) still gets a target.
            if (best < 0 || dist < bestD) {
                bestD = dist;
                best = i;
            }
        }
        return best;
    }

    /**
     * Remembers the column (or row) a run of moves follows, so moving through a wide button keeps it: from the right
     * button of a pair, up to a wide button and down again comes back to the right one, not to whichever is first.
     */
    public static final class Lane {
        private float x = Float.NaN, y = Float.NaN;

        public void reset() {
            x = y = Float.NaN;
        }

        /** Where a move in {@code d} from {@code focus} starts: its centre, or the remembered lane through it. */
        public float[] origin(Rect focus, Direction d) {
            float px = focus.cx(), py = focus.cy();
            if (d.dy != 0 && !Float.isNaN(x) && x >= focus.x && x < focus.x + focus.w) px = x;
            if (d.dx != 0 && !Float.isNaN(y) && y >= focus.y && y < focus.y + focus.h) py = y;
            return new float[]{px, py};
        }

        /** Call after a move in {@code d} that started at {@code from} landed on {@code to}. */
        public void moved(float[] from, Rect to, Direction d) {
            if (d.dy != 0) {
                x = from[0] >= to.x && from[0] < to.x + to.w ? from[0] : to.cx();
                y = Float.NaN;
            } else {
                y = from[1] >= to.y && from[1] < to.y + to.h ? from[1] : to.cy();
                x = Float.NaN;
            }
        }
    }

    private static float distanceOutside(float v, float lo, float hi) {
        if (v < lo) return lo - v;
        if (v > hi) return v - hi;
        return 0f;
    }
}
