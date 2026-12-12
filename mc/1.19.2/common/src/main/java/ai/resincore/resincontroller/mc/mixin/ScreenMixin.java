// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.Synthetic;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The overlay over screens is drawn from {@link GameRendererMixin}. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    /** Quick move is a shift-click; screens ask the keyboard whether shift is held. */
    @Inject(method = "hasShiftDown", at = @At("HEAD"), cancellable = true)
    private static void resincontroller$shift(CallbackInfoReturnable<Boolean> cir) {
        if (Synthetic.shift()) cir.setReturnValue(true);
    }
}
