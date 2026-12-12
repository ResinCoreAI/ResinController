// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.Gfx;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cursor, hints and keyboard go on top of every screen. 1.16.5 has no Screen.renderWithTooltip to hook, and screens
 * draw themselves without calling up; the screen is the last thing GameRenderer.render draws (in the game and in
 * Forge, which draws it through its own hook), so this runs at the end. The screen is drawn with a fresh pose stack,
 * so this one starts fresh too.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void resincontroller$overlay(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        Minecraft mc = Minecraft.getInstance();
        if (c != null && mc.screen != null) c.render(new Gfx(new PoseStack()), mc.screen);
    }
}
