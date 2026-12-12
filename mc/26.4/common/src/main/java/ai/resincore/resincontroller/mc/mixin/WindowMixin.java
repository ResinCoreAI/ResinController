// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import com.mojang.blaze3d.platform.Window;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The automated test (-Dresincontroller.test=true) runs with the game window hidden: the SDL window is created with
 * SDL_WINDOW_HIDDEN added to its flags. NeoForge may create the window elsewhere, so this is optional and the test
 * driver hides the window too.
 */
@Mixin(Window.class)
public abstract class WindowMixin {
    @ModifyArg(method = "createWindow", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuBackend;createWindow(Ljava/lang/String;IIJ)J"), index = 3, require = 0)
    private long resincontroller$hiddenForTests(long flags) {
        return Boolean.getBoolean("resincontroller.test") ? flags | SDLVideo.SDL_WINDOW_HIDDEN : flags;
    }
}
