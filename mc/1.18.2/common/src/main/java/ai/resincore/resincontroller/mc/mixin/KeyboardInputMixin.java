// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the movement stick after the keyboard has set the player's input for this tick. Before 1.19 the tick takes no
 * sneak factor: moving slowly (sneaking, crawling) always scales the input by 0.3.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
    private static final float SLOW_FACTOR = 0.3f;

    @Inject(method = "tick", at = @At("TAIL"))
    private void resincontroller$stick(boolean slow, CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null) c.applyMovement((Input) (Object) this, slow, SLOW_FACTOR);
    }
}
