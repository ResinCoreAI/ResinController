// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.binding;

import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Which button each action is on. Unbound actions map to null. */
public final class Bindings {
    private static final String PREFIX = "bind.";
    private static final String NONE = "none";

    private final Map<Action, Button> map = new EnumMap<Action, Button>(Action.class);

    public Bindings() {
        reset();
    }

    public void reset() {
        for (Action a : Action.values()) map.put(a, a.defaultButton);
    }

    public Button get(Action a) {
        return map.get(a);
    }

    public void set(Action a, Button b) {
        map.put(a, b);
    }

    public boolean isDefault(Action a) {
        return map.get(a) == a.defaultButton;
    }

    /** Other actions of the same context on the same button. */
    public List<Action> conflicts(Action a) {
        List<Action> out = new ArrayList<Action>();
        Button b = map.get(a);
        if (b == null) return out;
        for (Action other : Action.values()) {
            if (other != a && other.context == a.context && map.get(other) == b) out.add(other);
        }
        return out;
    }

    public boolean pressed(Action a, ButtonTracker t) {
        Button b = map.get(a);
        return b != null && t.pressed(b);
    }

    public boolean released(Action a, ButtonTracker t) {
        Button b = map.get(a);
        return b != null && t.released(b);
    }

    public boolean down(Action a, ButtonTracker t) {
        Button b = map.get(a);
        return b != null && t.down(b);
    }

    public boolean repeat(Action a, ButtonTracker t, int delayMs, int intervalMs) {
        Button b = map.get(a);
        return b != null && t.repeat(b, delayMs, intervalMs);
    }

    /** Writes only the bindings that differ from the defaults, so new defaults reach existing configs. */
    public void save(Properties p) {
        for (Action a : Action.values()) {
            Button b = map.get(a);
            if (b == a.defaultButton) p.remove(PREFIX + a.id());
            else p.setProperty(PREFIX + a.id(), b == null ? NONE : b.id);
        }
    }

    public void load(Properties p) {
        reset();
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith(PREFIX)) continue;
            Action a = Action.byId(key.substring(PREFIX.length()));
            if (a == null) continue;
            String v = p.getProperty(key).trim();
            if (NONE.equalsIgnoreCase(v)) map.put(a, null);
            else {
                Button b = Button.byId(v);
                if (b != null) map.put(a, b);
            }
        }
    }
}
