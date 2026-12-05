// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives the mod: once at the start and end of every frame, and every client tick. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void resincontroller$frame(boolean renderLevel, CallbackInfo ci) {
        ResinControllerClient.get().frame();
    }

    @Inject(method = "runTick", at = @At("TAIL"))
    private void resincontroller$afterFrame(boolean renderLevel, CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null) c.afterFrame();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void resincontroller$tick(CallbackInfo ci) {
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null) c.tick();
    }
}
