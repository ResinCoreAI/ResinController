// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** After any screen builds its buttons (on opening and on resize): the Controller buttons. */
@Mixin(GuiScreen.class)
public abstract class GuiScreenMixin {
    @Shadow
    protected List<GuiButton> buttonList;

    @Inject(method = "setWorldAndResolution", at = @At("TAIL"))
    private void resincontroller$initGui(CallbackInfo ci) {
        ResinControllerClient.get().initGui((GuiScreen) (Object) this, buttonList);
    }
}
