// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the in-game controller guide after the rest of the HUD (its own class since 26.2). */
@Mixin(Hud.class)
public abstract class GuiMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    private void resincontroller$guide(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null) c.renderGuide(g);
    }
}
