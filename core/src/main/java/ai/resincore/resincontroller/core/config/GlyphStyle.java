// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.config;

import ai.resincore.resincontroller.core.input.PadType;

/** Which button pictures to show. */
public enum GlyphStyle {
    AUTO,
    XBOX,
    PLAYSTATION,
    NINTENDO,
    GENERIC;

    public PadType resolve(PadType detected) {
        switch (this) {
            case XBOX:
                return PadType.XBOX;
            case PLAYSTATION:
                return PadType.PLAYSTATION;
            case NINTENDO:
                return PadType.NINTENDO;
            case GENERIC:
                return PadType.GENERIC;
            default:
                return detected == null ? PadType.XBOX : detected;
        }
    }
}
