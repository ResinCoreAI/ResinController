// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

/** A connected gamepad as the backend sees it. */
public final class PadInfo {
    public final int id;
    public final String name;
    public final String guid;
    public final PadType type;

    public PadInfo(int id, String name, String guid) {
        this.id = id;
        this.name = name == null || name.isEmpty() ? "Gamepad" : name;
        this.guid = guid == null ? "" : guid;
        this.type = PadType.detect(this.guid, this.name);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof PadInfo)) return false;
        PadInfo p = (PadInfo) o;
        return p.id == id && p.guid.equals(guid) && p.name.equals(name);
    }

    @Override
    public int hashCode() {
        return id * 31 + guid.hashCode();
    }

    @Override
    public String toString() {
        return name + " (#" + id + ", " + type + ", " + guid + ")";
    }
}
