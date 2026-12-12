// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import ai.resincore.resincontroller.mc.Synthetic;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A real mouse being used switches controller mode off. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    private double xpos;
    @Shadow
    private double ypos;

    @Inject(method = "onMove", at = @At("HEAD"))
    private void resincontroller$move(long window, double x, double y, double dx, double dy, CallbackInfo ci) {
        if (Synthetic.active() || (Math.abs(x - xpos) < 3 && Math.abs(y - ypos) < 3)) return;
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null && c.controllerMode()) c.onMouseOrKeyboard();
    }

    @Inject(method = "onButton", at = @At("HEAD"))
    private void resincontroller$press(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (Synthetic.active() || action != InputConstants.PRESS) return;
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null && c.controllerMode()) c.onMouseOrKeyboard();
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void resincontroller$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (Synthetic.active()) return;
        ResinControllerClient c = ResinControllerClient.getIfReady();
        if (c != null && c.controllerMode()) c.onMouseOrKeyboard();
    }
}
