// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.gui.Gui;
import ai.resincore.resincontroller.mc.Gfx;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the in-game controller guide after the rest of the HUD. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void resincontroller$guide(PoseStack pose, float partialTick, CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null) c.renderGuide(new Gfx(pose));
    }
}
