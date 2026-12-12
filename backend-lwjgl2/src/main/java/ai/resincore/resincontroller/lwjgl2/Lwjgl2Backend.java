// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.lwjgl2;

import ai.resincore.resincontroller.core.input.GamepadBackend;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Gamepads in LWJGL 2 games (Minecraft 1.7.10 - 1.12.2), which have no GLFW: XInput pads on Windows straight through
 * XInput (full layout, separate triggers, plugging in at any time, rumble), every other pad through LWJGL's JInput
 * controllers. XInput pads also show up in JInput; those copies are left out while XInput works.
 * Pad ids: 0-3 are XInput slots, 100 and up JInput controllers.
 */
public final class Lwjgl2Backend implements GamepadBackend {
    private static final int JINPUT = 100;
    /** Empty XInput slots are slow to ask about; look at them about once a second. */
    private static final long EMPTY_SLOT_RECHECK = 1_000_000_000L;
    /** GLFW's GUID for XInput pads ("xinput" in hex), so the core sees them as Xbox pads. */
    private static final String XINPUT_GUID = "78696e70757401000000000000000000";
    /** A made-up SDL-style GUID with Sony's vendor id, for PlayStation pads that JInput only knows by name. */
    private static final String SONY_GUID = "030000004c0500000000000000000000";

    private final XInput xinput = XInput.load();
    private JInputPads jinput;
    private final boolean[] slotConnected = new boolean[XInput.SLOTS];
    private final long[] slotChecked = new long[XInput.SLOTS];
    private final PadInfo[] slotInfo = new PadInfo[XInput.SLOTS];
    private List<PadInfo> jinputInfo = new ArrayList<PadInfo>();
    private final List<PadInfo> pads = new ArrayList<PadInfo>();

    @Override
    public String name() {
        return xinput != null ? "XInput (" + xinput.dll + ") + LWJGL controllers" : "LWJGL controllers";
    }

    private JInputPads jinput() {
        if (jinput == null) {
            jinput = JInputPads.load();
            List<PadInfo> info = new ArrayList<PadInfo>();
            for (int i = 0; i < jinput.pads().size(); i++) {
                JInputPads.Pad p = jinput.pads().get(i);
                info.add(new PadInfo(JINPUT + i, p.name, p.layout == JInputPads.Layout.PLAYSTATION ? SONY_GUID : ""));
            }
            jinputInfo = info;
        }
        return jinput;
    }

    @Override
    public List<PadInfo> pads() {
        pads.clear();
        if (xinput != null) {
            long now = System.nanoTime();
            for (int slot = 0; slot < XInput.SLOTS; slot++) {
                if (!slotConnected[slot] && now - slotChecked[slot] < EMPTY_SLOT_RECHECK && slotChecked[slot] != 0L) continue;
                slotChecked[slot] = now;
                slotConnected[slot] = xinput.connected(slot);
            }
            for (int slot = 0; slot < XInput.SLOTS; slot++) {
                if (!slotConnected[slot]) continue;
                if (slotInfo[slot] == null) slotInfo[slot] = new PadInfo(slot, "Xbox Controller (XInput " + (slot + 1) + ")", XINPUT_GUID);
                pads.add(slotInfo[slot]);
            }
        }
        JInputPads j = jinput();
        j.poll();
        for (int i = 0; i < j.pads().size(); i++) {
            if (xinput != null && j.pads().get(i).xinput) continue;
            pads.add(jinputInfo.get(i));
        }
        return pads;
    }

    @Override
    public boolean read(int padId, GamepadState out) {
        if (padId >= 0 && padId < XInput.SLOTS) {
            if (xinput == null || !slotConnected[padId]) {
                out.clear();
                return false;
            }
            slotConnected[padId] = xinput.read(padId, out);
            return slotConnected[padId];
        }
        int i = padId - JINPUT;
        if (jinput == null || i < 0 || i >= jinput.pads().size()) {
            out.clear();
            return false;
        }
        jinput.read(jinput.pads().get(i), out);
        return true;
    }

    @Override
    public void rumble(int padId, float lowFrequency, float highFrequency) {
        try {
            if (padId >= 0 && padId < XInput.SLOTS) {
                if (xinput != null) xinput.rumble(padId, lowFrequency, highFrequency);
                return;
            }
            int i = padId - JINPUT;
            if (jinput != null && i >= 0 && i < jinput.pads().size()) jinput.rumble(jinput.pads().get(i), lowFrequency, highFrequency);
        } catch (Throwable t) {
            // rumble is a nicety; never let it break input
        }
    }

    @Override
    public boolean canRumble(int padId) {
        if (padId >= 0 && padId < XInput.SLOTS) return xinput != null;
        int i = padId - JINPUT;
        return jinput != null && i >= 0 && i < jinput.pads().size() && jinput.pads().get(i).controller.getRumblerCount() > 0;
    }
}
