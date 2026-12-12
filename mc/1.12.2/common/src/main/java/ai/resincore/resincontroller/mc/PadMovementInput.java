// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MovementInputFromOptions;

/**
 * The player's movement input with the left stick added to the keyboard's: put on the player in place of the game's own
 * {@link MovementInputFromOptions}, so no game code has to be changed for analog walking.
 */
final class PadMovementInput extends MovementInputFromOptions {
    private final ResinControllerClient client;

    PadMovementInput(GameSettings settings, ResinControllerClient client) {
        super(settings);
        this.client = client;
    }

    @Override
    public void updatePlayerMoveState() {
        super.updatePlayerMoveState();
        client.game.applyMovement(this);
    }
}
