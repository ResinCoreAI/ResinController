// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.mc.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.ClientInput;
import ai.resincore.resincontroller.mc.mixin.ClientInputAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.entity.player.Input;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Playing with no screen open: movement, camera, and actions pressed through Minecraft's own key mappings. */
final class GameInput {
    /** Degrees a second at full tilt and sensitivity 1. */
    private static final float TURN_SPEED = 300f;
    private static final List<Action> ACTIONS = Action.in(Context.GAME);

    private final ResinControllerClient client;
    private final Map<String, KeyMapping> mappings = new HashMap<String, KeyMapping>();
    private int mappingCount = -1;
    private final Set<Action> held = EnumSet.noneOf(Action.class);
    /** Sneak and sprint switched on with one press, when they are set to toggle. */
    private final Set<Action> latched = EnumSet.noneOf(Action.class);
    private int lastHurtTime;
    private float lastHealth = -1f;

    GameInput(ResinControllerClient client) {
        this.client = client;
    }

    private KeyMapping mapping(String name) {
        KeyMapping[] all = client.mc.options.keyMappings;
        if (all.length != mappingCount) {
            mappings.clear();
            for (KeyMapping k : all) mappings.put(k.getName(), k);
            mappingCount = all.length;
        }
        return mappings.get(name);
    }

    void frame(float dt) {
        LocalPlayer player = client.mc.player;
        if (player == null) return;
        Bindings b = client.config.bindings;
        ButtonTracker t = client.controllers.buttons();

        for (Action a : ACTIONS) {
            if (a.keyMapping == null) continue;
            KeyMapping km = mapping(a.keyMapping);
            if (km == null) continue;
            if (toggles(a)) {
                // One press on, the next one off; the key stays held in between.
                if (b.pressed(a, t) && !latched.remove(a)) latched.add(a);
                boolean on = latched.contains(a);
                if (on && !km.isDown()) km.setDown(true);
                else if (!on && held.contains(a)) km.setDown(false);
                if (on) held.add(a);
                else held.remove(a);
                continue;
            }
            if (b.pressed(a, t)) {
                km.setDown(true);
                KeyMappingAccessor acc = (KeyMappingAccessor) km;
                acc.resincontroller$setClickCount(acc.resincontroller$getClickCount() + 1);
                held.add(a);
            } else if (held.contains(a)) {
                if (!b.down(a, t)) {
                    km.setDown(false);
                    held.remove(a);
                } else if (!km.isDown()) {
                    // The game resets key states when screens open and close; keep a held button held.
                    km.setDown(true);
                }
            }
        }

        if (b.pressed(Action.HOTBAR_NEXT, t)) scrollHotbar(player, 1);
        if (b.pressed(Action.HOTBAR_PREVIOUS, t)) scrollHotbar(player, -1);
        if (b.pressed(Action.PAUSE, t)) {
            client.mc.pauseGame(false);
            return;
        }

        float lx = client.look[0], ly = client.look[1];
        if (lx != 0f || ly != 0f) {
            float speed = TURN_SPEED * client.config.lookSensitivity;
            if (player.isScoping()) speed *= 0.3f;
            float yaw = lx * speed * dt;
            float pitch = ly * speed * client.config.lookVerticalRatio * dt * (client.config.invertY ? -1f : 1f);
            // Entity.turn scales its arguments by 0.15, like mouse movement.
            player.turn(yaw / 0.15f, pitch / 0.15f);
        }
    }

    private boolean toggles(Action a) {
        return a == Action.SNEAK ? client.config.sneakToggle : a == Action.SPRINT && client.config.sprintToggle;
    }

    /** True while sneak or sprint is switched on by a toggle press. */
    boolean latched(Action a) {
        return latched.contains(a);
    }

    private static void scrollHotbar(LocalPlayer player, int by) {
        player.getInventory().setSelectedSlot(Math.floorMod(player.getInventory().getSelectedSlot() + by, 9));
    }

    /** Lets go of every key mapping the controller is holding. */
    void releaseAll() {
        for (Action a : held) {
            KeyMapping km = mapping(a.keyMapping);
            if (km != null) km.setDown(false);
        }
        held.clear();
    }

    /** Switches toggled sneak and sprint off (the mouse and keyboard took over); a screen opening keeps them. */
    void forgetToggles() {
        latched.clear();
    }

    /** Adds the movement stick to the keyboard's input, from the end of KeyboardInput.tick. */
    /** The player scales the movement for sneaking and item use itself, after the input's tick. */
    void applyMovement(ClientInput input) {
        if (!client.controllerMode() || client.mc.gui.screen() != null) return;
        float x = client.move[0], y = client.move[1];
        if (x == 0f && y == 0f) return;
        // Since 1.21.5 the input is one vector (x = left, y = forward); the stick keeps its analog length.
        Vec2 v = input.getMoveVector();
        float left = clamp(v.x - x), forward = clamp(v.y - y);
        float len = (float) Math.sqrt(left * left + forward * forward);
        if (len > 1f) { left /= len; forward /= len; }
        ((ClientInputAccessor) input).resincontroller$setMoveVector(new Vec2(left, forward));
        // Boats and other vehicles (and the server) read the key flags, not the impulses.
        Input k = input.keyPresses;
        input.keyPresses = new Input(k.forward() || y < -0.3f, k.backward() || y > 0.3f,
                k.left() || x < -0.3f, k.right() || x > 0.3f, k.jump(), k.shift(), k.sprint());
    }

    private static float clamp(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }

    /** Rumble when the player gets hurt, stronger for bigger hits. */
    void tick() {
        LocalPlayer player = client.mc.player;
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
