// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.glfw;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadBackend;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Gamepads through GLFW 3.3's gamepad API: GLFW maps each joystick to the standard layout with its built-in
 * SDL_GameControllerDB mappings, so every supported pad reports the same 15 buttons and 6 axes. Joysticks without a
 * mapping are logged once with their GUID, so a mapping line can be added to the extra mappings file.
 * Must be called on the thread that owns GLFW (the game's main thread).
 */
public final class GlfwBackend implements GamepadBackend {
    private final GLFWGamepadState buffer = GLFWGamepadState.calloc();
    private final XInputRumble xinput = XInputRumble.load();
    private final Set<String> reportedUnmapped = new HashSet<String>();
    private List<PadInfo> pads = new ArrayList<PadInfo>();

    @Override
    public String name() {
        return "GLFW" + (xinput != null ? " + XInput rumble" : "");
    }

    /** Adds SDL_GameControllerDB-format mapping lines from a file, if it exists. */
    public void loadMappings(Path file) {
        if (!Files.isRegularFile(file)) return;
        try {
            byte[] text = Files.readAllBytes(file);
            ByteBuffer buf = MemoryUtil.memAlloc(text.length + 1);
            try {
                buf.put(text).put((byte) 0).flip();
                if (GLFW.glfwUpdateGamepadMappings(buf)) Log.info("Loaded extra gamepad mappings from " + file);
                else Log.warn("GLFW rejected the gamepad mappings in " + file);
            } finally {
                MemoryUtil.memFree(buf);
            }
        } catch (Exception e) {
            Log.warn("Could not load gamepad mappings from " + file, e);
        }
    }

    @Override
    public List<PadInfo> pads() {
        List<PadInfo> now = new ArrayList<PadInfo>(pads.size());
        for (int jid = GLFW.GLFW_JOYSTICK_1; jid <= GLFW.GLFW_JOYSTICK_LAST; jid++) {
            if (!GLFW.glfwJoystickPresent(jid)) continue;
            String guid = GLFW.glfwGetJoystickGUID(jid);
            if (!GLFW.glfwJoystickIsGamepad(jid)) {
                String key = guid + "/" + GLFW.glfwGetJoystickName(jid);
                if (reportedUnmapped.add(key)) {
                    Log.info("Joystick without a gamepad mapping: " + GLFW.glfwGetJoystickName(jid) + ", GUID " + guid
                            + ". Add a mapping line for it to config/" + "resincontroller-mappings.txt");
                }
                continue;
            }
            String name = GLFW.glfwGetGamepadName(jid);
            PadInfo known = find(jid, guid, name);
            now.add(known != null ? known : new PadInfo(jid, name, guid));
        }
        pads = now;
        return now;
    }

    private PadInfo find(int jid, String guid, String name) {
        for (PadInfo p : pads) {
            if (p.id == jid && p.guid.equals(guid == null ? "" : guid) && p.name.equals(name == null || name.isEmpty() ? "Gamepad" : name)) return p;
        }
        return null;
    }

    @Override
    public boolean read(int padId, GamepadState out) {
        if (!GLFW.glfwGetGamepadState(padId, buffer)) {
            out.clear();
            return false;
        }
        for (int i = 0; i < Button.DIGITAL; i++) out.buttons[i] = buffer.buttons(i) == GLFW.GLFW_PRESS;
        for (int i = 0; i < out.axes.length; i++) out.axes[i] = buffer.axes(i);
        return true;
    }

    @Override
    public void rumble(int padId, float lowFrequency, float highFrequency) {
        if (xinput == null) return;
        int index = xinputIndex(padId);
        if (index >= 0) xinput.set(index, lowFrequency, highFrequency);
    }

    @Override
    public boolean canRumble(int padId) {
        return xinput != null && xinputIndex(padId) >= 0;
    }

    /**
     * GLFW doesn't say which XInput slot a joystick is. It lists XInput pads with a GUID starting "xinput", in slot
     * order, so the n-th such joystick is taken to be the n-th connected slot.
     */
    private int xinputIndex(int padId) {
        int n = 0;
        for (PadInfo p : pads) {
            if (!p.guid.startsWith("78696e707574")) continue;
            if (p.id == padId) return xinput.connectedSlot(n);
            n++;
        }
        return -1;
    }

    static String utf8(byte[] b) {
        return new String(b, StandardCharsets.UTF_8);
    }
}
