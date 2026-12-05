// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.input;

import java.util.Locale;

/**
 * The family a gamepad belongs to, which decides the glyphs shown for its buttons. Detected from the joystick GUID
 * (SDL's layout, which GLFW uses: bytes 4-5 are the USB vendor id, little-endian) and, failing that, from its name.
 */
public enum PadType {
    XBOX,
    PLAYSTATION,
    NINTENDO,
    GENERIC;

    private static final int VENDOR_MICROSOFT = 0x045e;
    private static final int VENDOR_SONY = 0x054c;
    private static final int VENDOR_NINTENDO = 0x057e;

    public static PadType detect(String guid, String name) {
        String g = guid == null ? "" : guid.toLowerCase(Locale.ROOT);
        // GLFW on Windows gives XInput devices a GUID starting with "xinput" in hex; XInput pads are Xbox style.
        if (g.startsWith("78696e707574")) return XBOX;
        int vendor = vendorId(g);
        if (vendor == VENDOR_MICROSOFT) return XBOX;
        if (vendor == VENDOR_SONY) return PLAYSTATION;
        if (vendor == VENDOR_NINTENDO) return NINTENDO;
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.contains("xbox") || n.contains("xinput") || n.contains("x-box")) return XBOX;
        if (n.contains("playstation") || n.contains("dualshock") || n.contains("dualsense") || n.contains("ps3")
                || n.contains("ps4") || n.contains("ps5") || n.contains("sony")) return PLAYSTATION;
        if (n.contains("nintendo") || n.contains("switch") || n.contains("joy-con") || n.contains("pro controller")) return NINTENDO;
        return GENERIC;
    }

    /** The USB vendor id inside an SDL-style GUID, or -1. */
    public static int vendorId(String guid) {
        return hex16le(guid, 8);
    }

    /** The USB product id inside an SDL-style GUID, or -1. */
    public static int productId(String guid) {
        return hex16le(guid, 16);
    }

    private static int hex16le(String guid, int at) {
        if (guid == null || guid.length() < at + 4) return -1;
        try {
            int lo = Integer.parseInt(guid.substring(at, at + 2), 16);
            int hi = Integer.parseInt(guid.substring(at + 2, at + 4), 16);
            return (hi << 8) | lo;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
