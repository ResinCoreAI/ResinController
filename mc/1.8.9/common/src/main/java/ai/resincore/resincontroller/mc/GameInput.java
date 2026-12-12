// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovementInput;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Playing with no screen open: movement, camera, and actions pressed through Minecraft's own key bindings. */
final class GameInput {
    /** Degrees a second at full tilt and sensitivity 1. */
    private static final float TURN_SPEED = 300f;
    private static final List<Action> ACTIONS = Action.in(Context.GAME);

    private final ResinControllerClient client;
    private final Map<String, KeyBinding> bindings = new HashMap<String, KeyBinding>();
    private int bindingCount = -1;
    private final Set<Action> held = EnumSet.noneOf(Action.class);
    private final Set<Action> latched = EnumSet.noneOf(Action.class);
    private int lastHurtTime;
    private float lastHealth = -1f;

    GameInput(ResinControllerClient client) {
        this.client = client;
    }

    /** The game's key binding for an action's (modern) key mapping name; a few have other names in this version. */
    KeyBinding binding(String name) {
        KeyBinding[] all = client.mc.gameSettings.keyBindings;
        if (all.length != bindingCount) {
            bindings.clear();
            for (KeyBinding k : all) bindings.put(k.getKeyDescription(), k);
            bindingCount = all.length;
        }
        KeyBinding k = bindings.get(name);
        if (k == null && "key.pickItem".equals(name)) k = bindings.get("key.pickItem");
        if (k == null && "key.swapOffhand".equals(name)) k = bindings.get("key.swapHands");
        return k;
    }

    private static void press(KeyBinding k, boolean down) {
        Access.get().setPressed(k, down);
    }

    void frame(float dt) {
        EntityPlayerSP player = client.mc.thePlayer;
        if (player == null) return;
        if (!(player.movementInput instanceof PadMovementInput)) {
            player.movementInput = new PadMovementInput(client.mc.gameSettings, client);
        }
        Bindings b = client.config.bindings;
        ButtonTracker t = client.controllers.buttons();

        for (Action a : ACTIONS) {
            if (a.keyMapping == null) continue;
            KeyBinding km = binding(a.keyMapping);
            if (km == null) continue;
            if (toggles(a)) {
                if (b.pressed(a, t) && !latched.remove(a)) latched.add(a);
                boolean on = latched.contains(a);
                if (on && !km.isKeyDown()) press(km, true);
                else if (!on && held.contains(a)) press(km, false);
                if (on) held.add(a);
                else held.remove(a);
                continue;
            }
            if (b.pressed(a, t)) {
                press(km, true);
                Access.get().press(km);
                held.add(a);
            } else if (held.contains(a)) {
                if (!b.down(a, t)) {
                    press(km, false);
                    held.remove(a);
                } else if (!km.isKeyDown()) {
                    // The game resets key states when screens open and close; keep a held button held.
                    press(km, true);
                }
            }
        }

        if (b.pressed(Action.HOTBAR_NEXT, t)) scrollHotbar(player, 1);
        if (b.pressed(Action.HOTBAR_PREVIOUS, t)) scrollHotbar(player, -1);
        if (b.pressed(Action.PAUSE, t)) {
            client.mc.displayInGameMenu();
            return;
        }

        float lx = client.look[0], ly = client.look[1];
        if (lx != 0f || ly != 0f) {
            float speed = TURN_SPEED * client.config.lookSensitivity;
            float yaw = lx * speed * dt;
            float pitch = ly * speed * client.config.lookVerticalRatio * dt * (client.config.invertY ? -1f : 1f);
            // Entity.turn scales its arguments by 0.15 and turns pitch the other way, like mouse movement.
            Versioned.turn(player, yaw / 0.15f, -pitch / 0.15f);
        }
    }

    private boolean toggles(Action a) {
        return a == Action.SNEAK ? client.config.sneakToggle : a == Action.SPRINT && client.config.sprintToggle;
    }

    boolean latched(Action a) {
        return latched.contains(a);
    }

    private static void scrollHotbar(EntityPlayerSP player, int by) {
        player.inventory.currentItem = ((player.inventory.currentItem + by) % 9 + 9) % 9;
    }

    void releaseAll() {
        for (Action a : held) {
            KeyBinding km = binding(a.keyMapping);
            if (km != null) press(km, false);
        }
        held.clear();
    }

    void forgetToggles() {
        latched.clear();
    }

    /** Adds the movement stick to the keyboard's input, after the game read the keys. */
    void applyMovement(MovementInput input) {
        if (!client.controllerMode() || client.mc.currentScreen != null) return;
        float x = client.move[0], y = client.move[1];
        if (x == 0f && y == 0f) return;
        float factor = input.sneak ? 0.3f : 1f;
        input.moveForward = clamp(input.moveForward - y * factor);
        input.moveStrafe = clamp(input.moveStrafe - x * factor);
        Versioned.directions(input, y < -0.3f, y > 0.3f, x < -0.3f, x > 0.3f);
    }

    private static float clamp(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }

    /** Rumble when the player gets hurt, stronger for bigger hits. */
    void tick() {
        EntityPlayerSP player = client.mc.thePlayer;
        if (player == null) {
            lastHealth = -1f;
            return;
        }
        float health = player.getHealth();
        if (player.hurtTime > lastHurtTime && client.config.rumble) {
            float lost = lastHealth < 0f ? 1f : Math.max(0f, lastHealth - health);
            float strength = Math.min(1f, 0.35f + lost / 8f) * client.config.rumbleStrength;
            client.controllers.rumble(strength, strength * 0.6f, 160 + (int) (lost * 30f), System.nanoTime());
        }
        lastHurtTime = player.hurtTime;
        lastHealth = health;
    }
}
