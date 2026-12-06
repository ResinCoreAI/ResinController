// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.binding;

import ai.resincore.resincontroller.core.input.Button;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything a button can be bound to. Game actions that Minecraft already has a key mapping for name it
 * ({@link #keyMapping}); the Minecraft layer presses that mapping, so the game and other mods see a normal key press.
 */
public enum Action {
    // Playing
    JUMP(Context.GAME, Button.A, "key.jump"),
    SNEAK(Context.GAME, Button.B, "key.sneak"),
    SPRINT(Context.GAME, Button.LEFT_STICK, "key.sprint"),
    ATTACK(Context.GAME, Button.RIGHT_TRIGGER, "key.attack"),
    USE(Context.GAME, Button.LEFT_TRIGGER, "key.use"),
    HOTBAR_PREVIOUS(Context.GAME, Button.LEFT_BUMPER, null),
    HOTBAR_NEXT(Context.GAME, Button.RIGHT_BUMPER, null),
    INVENTORY(Context.GAME, Button.Y, "key.inventory"),
    SWAP_HANDS(Context.GAME, Button.X, "key.swapOffhand"),
    DROP(Context.GAME, Button.DPAD_DOWN, "key.drop"),
    PICK_BLOCK(Context.GAME, Button.RIGHT_STICK, "key.pickItem"),
    PERSPECTIVE(Context.GAME, Button.DPAD_UP, "key.togglePerspective"),
    CHAT(Context.GAME, Button.DPAD_RIGHT, "key.chat"),
    ADVANCEMENTS(Context.GAME, Button.DPAD_LEFT, "key.advancements"),
    PLAYER_LIST(Context.GAME, Button.BACK, "key.playerlist"),
    COMMAND(Context.GAME, null, "key.command"),
    SCREENSHOT(Context.GAME, null, "key.screenshot"),
    PAUSE(Context.GAME, Button.START, null),

    // Menus and containers
    CLICK(Context.SCREEN, Button.A, null),
    RIGHT_CLICK(Context.SCREEN, Button.X, null),
    QUICK_MOVE(Context.SCREEN, Button.Y, null),
    BACK(Context.SCREEN, Button.B, null),
    CLOSE(Context.SCREEN, Button.START, null),
    TAB_PREVIOUS(Context.SCREEN, Button.LEFT_BUMPER, null),
    TAB_NEXT(Context.SCREEN, Button.RIGHT_BUMPER, null),
    SNAP_UP(Context.SCREEN, Button.DPAD_UP, null),
    SNAP_DOWN(Context.SCREEN, Button.DPAD_DOWN, null),
    SNAP_LEFT(Context.SCREEN, Button.DPAD_LEFT, null),
    SNAP_RIGHT(Context.SCREEN, Button.DPAD_RIGHT, null),
    KEYBOARD(Context.SCREEN, Button.BACK, null),
    /** Opens the recipe book (craftable recipes only) in crafting screens: quick craft. */
    RECIPES(Context.SCREEN, Button.LEFT_TRIGGER, null),

    // On-screen keyboard
    KEY_PRESS(Context.KEYBOARD, Button.A, null),
    KEY_BACKSPACE(Context.KEYBOARD, Button.X, null),
    KEY_SPACE(Context.KEYBOARD, Button.Y, null),
    KEY_SHIFT(Context.KEYBOARD, Button.LEFT_STICK, null),
    KEY_SYMBOLS(Context.KEYBOARD, Button.RIGHT_STICK, null),
    KEY_ENTER(Context.KEYBOARD, Button.START, null),
    /** Tab: completes commands and player names in chat. */
    KEY_TAB(Context.KEYBOARD, Button.RIGHT_TRIGGER, null),
    KEY_LANGUAGE(Context.KEYBOARD, Button.LEFT_TRIGGER, null),
    KEY_CARET_LEFT(Context.KEYBOARD, Button.LEFT_BUMPER, null),
    KEY_CARET_RIGHT(Context.KEYBOARD, Button.RIGHT_BUMPER, null),
    KEY_CLOSE(Context.KEYBOARD, Button.B, null);

    public final Context context;
    public final Button defaultButton;
    /** Minecraft key mapping name this action presses, or null for actions the mod handles itself. */
    public final String keyMapping;

    Action(Context context, Button defaultButton, String keyMapping) {
        this.context = context;
        this.defaultButton = defaultButton;
        this.keyMapping = keyMapping;
    }

    /** Config and translation key part, e.g. "hotbar_next". */
    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Action byId(String id) {
        for (Action a : values()) if (a.id().equalsIgnoreCase(id)) return a;
        return null;
    }

    public static List<Action> in(Context c) {
        List<Action> out = new ArrayList<Action>();
        for (Action a : values()) if (a.context == c) out.add(a);
        return out;
    }
}
