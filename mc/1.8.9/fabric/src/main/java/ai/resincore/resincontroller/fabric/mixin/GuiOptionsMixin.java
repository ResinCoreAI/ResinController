// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Options screen's Controller... button. */
@Mixin(GuiOptions.class)
public abstract class GuiOptionsMixin {
    @Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
    private void resincontroller$action(GuiButton button, CallbackInfo ci) {
        if (ResinControllerClient.get().actionPerformed((GuiOptions) (Object) this, button)) ci.cancel();
    }
}
