// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.sdl;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadBackend;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import org.lwjgl.sdl.SDLGUID;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLJoystick;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLStdinc;
import org.lwjgl.sdl.SDL_GUID;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.lwjgl.sdl.SDLGamepad.*;

/**
 * Gamepads through SDL3, for Minecraft versions that ship SDL instead of GLFW. SDL maps each pad to the standard
 * layout with its own controller database, and rumbles every pad it knows how to (not only XInput ones).
 * Pad ids are SDL joystick instance ids, which are never reused while the game runs.
 * Must be called on the thread that owns SDL (the game's main thread); Minecraft pumps SDL's events there.
 */
public final class SdlBackend implements GamepadBackend {
    /** SDL's longest rumble. The core always sends a stop when an effect ends, so this only needs to be long. */
    private static final int RUMBLE_MS = 0xFFFF;
    /** Our button order (see {@link Button#glfw}) as SDL gamepad buttons. */
    private static final int[] SDL_BUTTON = {
            SDL_GAMEPAD_BUTTON_SOUTH, SDL_GAMEPAD_BUTTON_EAST, SDL_GAMEPAD_BUTTON_WEST, SDL_GAMEPAD_BUTTON_NORTH,
            SDL_GAMEPAD_BUTTON_LEFT_SHOULDER, SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER,
            SDL_GAMEPAD_BUTTON_BACK, SDL_GAMEPAD_BUTTON_START, SDL_GAMEPAD_BUTTON_GUIDE,
            SDL_GAMEPAD_BUTTON_LEFT_STICK, SDL_GAMEPAD_BUTTON_RIGHT_STICK,
            SDL_GAMEPAD_BUTTON_DPAD_UP, SDL_GAMEPAD_BUTTON_DPAD_RIGHT, SDL_GAMEPAD_BUTTON_DPAD_DOWN, SDL_GAMEPAD_BUTTON_DPAD_LEFT,
    };

    private final boolean ready;
    private final Map<Integer, Long> open = new HashMap<Integer, Long>();
    private final Set<String> reportedUnmapped = new HashSet<String>();
    private List<PadInfo> pads = new ArrayList<PadInfo>();

    public SdlBackend() {
        boolean ok;
        try {
            ok = (SDLInit.SDL_WasInit(SDLInit.SDL_INIT_GAMEPAD) & SDLInit.SDL_INIT_GAMEPAD) != 0
                    || SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD);
            if (!ok) Log.warn("SDL could not start its gamepad subsystem; controllers are off");
        } catch (Throwable t) {
            Log.warn("SDL is not available; controllers are off", t);
            ok = false;
        }
        ready = ok;
    }

    @Override
    public String name() {
        return "SDL3";
    }

    /** Adds SDL_GameControllerDB-format mapping lines from a file, if it exists. */
    public void loadMappings(Path file) {
        if (!ready || !Files.isRegularFile(file)) return;
        try {
            int added = 0;
            for (String line : new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\r?\n")) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (SDL_AddGamepadMapping(line) >= 0) added++;
                else Log.warn("SDL rejected a gamepad mapping in " + file + ": " + line);
            }
            if (added > 0) Log.info("Loaded " + added + " extra gamepad mapping(s) from " + file);
        } catch (Exception e) {
            Log.warn("Could not load gamepad mappings from " + file, e);
        }
    }

    @Override
    public List<PadInfo> pads() {
        if (!ready) return pads;
        List<PadInfo> now = new ArrayList<PadInfo>(pads.size());
        Set<Integer> present = new HashSet<Integer>();
        IntBuffer ids = SDL_GetGamepads();
        if (ids != null) {
            try {
                for (int i = 0; i < ids.remaining(); i++) {
                    int id = ids.get(ids.position() + i);
                    long handle = handle(id);
                    if (handle == 0L) continue;
                    present.add(id);
                    PadInfo known = find(id);
                    now.add(known != null ? known : new PadInfo(id, SDL_GetGamepadName(handle), guid(id, true)));
                }
            } finally {
                SDLStdinc.SDL_free(ids);
            }
        }
        // Close pads that went away.
        for (Iterator<Map.Entry<Integer, Long>> it = open.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Long> e = it.next();
            if (!present.contains(e.getKey())) {
                SDL_CloseGamepad(e.getValue());
                it.remove();
            }
        }
        reportUnmapped();
        pads = now;
        return now;
    }

    private long handle(int id) {
        Long h = open.get(id);
        if (h != null) return h;
        long handle = SDL_OpenGamepad(id);
        if (handle == 0L) return 0L;
        open.put(id, handle);
        return handle;
    }

    private PadInfo find(int id) {
        for (PadInfo p : pads) if (p.id == id) return p;
        return null;
    }

    /** Joysticks SDL has no gamepad mapping for are logged once, with the GUID a mapping line needs. */
    private void reportUnmapped() {
        IntBuffer ids = SDLJoystick.SDL_GetJoysticks();
        if (ids == null) return;
        try {
            for (int i = 0; i < ids.remaining(); i++) {
                int id = ids.get(ids.position() + i);
                if (SDL_IsGamepad(id)) continue;
                String name = SDLJoystick.SDL_GetJoystickNameForID(id);
                String guid = guid(id, false);
                if (reportedUnmapped.add(guid + "/" + name)) {
                    Log.info("Joystick without a gamepad mapping: " + name + ", GUID " + guid
                            + ". Add a mapping line for it to config/resincontroller-mappings.txt");
                }
            }
        } finally {
            SDLStdinc.SDL_free(ids);
        }
    }

    private static String guid(int id, boolean gamepad) {
        MemoryStack stack = MemoryStack.stackPush();
        try {
            SDL_GUID guid = SDL_GUID.malloc(stack);
            if (gamepad) SDL_GetGamepadGUIDForID(id, guid);
            else SDLJoystick.SDL_GetJoystickGUIDForID(id, guid);
            ByteBuffer text = stack.malloc(33);
            SDLGUID.SDL_GUIDToString(guid, text);
            int end = 0;
            while (end < text.limit() && text.get(end) != 0) end++;
            byte[] b = new byte[end];
            text.get(b);
            return new String(b, StandardCharsets.US_ASCII);
        } finally {
            stack.pop();
        }
    }

    @Override
    public boolean read(int padId, GamepadState out) {
        Long handle = ready ? open.get(padId) : null;
        if (handle == null || !SDL_GamepadConnected(handle)) {
            out.clear();
            return false;
        }
        for (int i = 0; i < Button.DIGITAL; i++) out.buttons[i] = SDL_GetGamepadButton(handle, SDL_BUTTON[i]);
        // Sticks run -32768..32767; triggers 0..32767, stored as -1..1 like GLFW reports them.
        out.axes[0] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_LEFTX));
        out.axes[1] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_LEFTY));
        out.axes[2] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_RIGHTX));
        out.axes[3] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_RIGHTY));
        out.axes[4] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_LEFT_TRIGGER)) * 2f - 1f;
        out.axes[5] = stick(SDL_GetGamepadAxis(handle, SDL_GAMEPAD_AXIS_RIGHT_TRIGGER)) * 2f - 1f;
        return true;
    }

    private static float stick(short v) {
        return Math.max(-1f, v / 32767f);
    }

    @Override
    public void rumble(int padId, float lowFrequency, float highFrequency) {
        Long handle = ready ? open.get(padId) : null;
        if (handle == null) return;
        SDL_RumbleGamepad(handle, motor(lowFrequency), motor(highFrequency), lowFrequency <= 0f && highFrequency <= 0f ? 0 : RUMBLE_MS);
    }

    private static short motor(float v) {
        return (short) Math.round(Math.max(0f, Math.min(1f, v)) * 0xFFFF);
    }

    @Override
    public boolean canRumble(int padId) {
        Long handle = ready ? open.get(padId) : null;
        if (handle == null) return false;
        int props = SDL_GetGamepadProperties(handle);
        return props != 0 && SDLProperties.SDL_GetBooleanProperty(props, SDL_PROP_GAMEPAD_CAP_RUMBLE_BOOLEAN, false);
    }
}
