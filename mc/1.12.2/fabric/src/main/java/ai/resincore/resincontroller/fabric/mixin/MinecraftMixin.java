// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client ticks, and each frame around the world and screen rendering. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void resincontroller$tickStart(CallbackInfo ci) {
        ResinControllerClient.get().tickStart();
    }

    @Inject(method = "runTick", at = @At("TAIL"))
    private void resincontroller$tickEnd(CallbackInfo ci) {
        ResinControllerClient.get().tickEnd();
    }

    @Inject(method = "runGameLoop", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;updateCameraAndRender(FJ)V"))
    private void resincontroller$frame(CallbackInfo ci) {
        ResinControllerClient.get().frame();
    }

    @Inject(method = "runGameLoop", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;updateCameraAndRender(FJ)V", shift = At.Shift.AFTER))
    private void resincontroller$afterFrame(CallbackInfo ci) {
        ResinControllerClient.get().afterFrame();
    }
}
