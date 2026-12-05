// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Overlapping rumble effects; the motors run at the strongest one still playing. */
public final class Rumble {
    private static final class Effect {
        final float low, high;
        final long end;

        Effect(float low, float high, long end) {
            this.low = low;
            this.high = high;
            this.end = end;
        }
    }

    private final List<Effect> effects = new ArrayList<Effect>();
    private float low, high;

    public void play(float low, float high, int millis, long nowMs) {
        effects.add(new Effect(clamp(low), clamp(high), nowMs + millis));
    }

    public void clear() {
        effects.clear();
        low = high = 0f;
    }

    /** Drops finished effects and returns the strongest motor level now (0 when silent). */
    public float level(long nowMs) {
        low = 0f;
        high = 0f;
        for (Iterator<Effect> it = effects.iterator(); it.hasNext(); ) {
            Effect e = it.next();
            if (nowMs >= e.end) {
                it.remove();
                continue;
            }
            low = Math.max(low, e.low);
            high = Math.max(high, e.high);
        }
        return Math.max(low, high);
    }

    public float low() {
        return low;
    }

    public float high() {
        return high;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
