// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.gui.GuiIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the HUD: the controller's notices. */
@Mixin(GuiIngame.class)
public abstract class GuiIngameMixin {
    @Inject(method = "renderGameOverlay", at = @At("TAIL"))
    private void resincontroller$hud(CallbackInfo ci) {
        ResinControllerClient.get().renderHud();
    }
}
