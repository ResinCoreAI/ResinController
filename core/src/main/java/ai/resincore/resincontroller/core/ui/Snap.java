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
                if (along < -r.w / 2f) continue;
                along = Math.max(along, 0f) + 0.01f;
                side = distanceOutside(py, r.y, r.y + r.h);
                if (d.dx > 0 ? r.cx() <= px : r.cx() >= px) continue;
            } else {
                along = d.dy > 0 ? r.y - py : py - (r.y + r.h);
                if (along < -r.h / 2f) continue;
                along = Math.max(along, 0f) + 0.01f;
                side = distanceOutside(px, r.x, r.x + r.w);
                if (d.dy > 0 ? r.cy() <= py : r.cy() >= py) continue;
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
            if (dist < bestD) {
                bestD = dist;
                best = i;
            }
        }
        return best;
    }

    private static float distanceOutside(float v, float lo, float hi) {
        if (v < lo) return lo - v;
        if (v > hi) return v - hi;
        return 0f;
    }
}
