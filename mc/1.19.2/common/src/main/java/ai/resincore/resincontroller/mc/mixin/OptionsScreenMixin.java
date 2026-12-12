// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.Text;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A "Controller..." button in the game's Options, centred in a row of its own under the grid of option screens. Before
 * 1.19.3 the screen places its buttons by hand, with an empty row's worth of room between the last row
 * (height / 6 + 114) and Done (height / 6 + 168): the button goes there.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void resincontroller$controllerButton(CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        addRenderableWidget(new Button(width / 2 - 75, height / 6 + 144, 150, 20, Text.tr("resincontroller.options.button"),
                b -> minecraft.setScreen(new ControllerSettingsScreen(self))));
    }
}
