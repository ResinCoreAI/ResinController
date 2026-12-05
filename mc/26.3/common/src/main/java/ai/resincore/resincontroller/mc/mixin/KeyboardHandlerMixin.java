// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import ai.resincore.resincontroller.mc.Synthetic;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A real key press switches controller mode off. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void resincontroller$key(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (Synthetic.active() || action != InputConstants.PRESS) return;
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null && c.controllerMode()) c.onMouseOrKeyboard();
    }
}
