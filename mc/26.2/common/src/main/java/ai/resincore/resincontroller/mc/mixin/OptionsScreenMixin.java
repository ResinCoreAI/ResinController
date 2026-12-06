// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.Text;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A "Controller..." button in the game's Options, centred in a row of its own under the grid of option screens (the
 * grid is wrapped together with it, so the layout still places and centres everything).
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement resincontroller$controllerButton(LayoutElement grid) {
        Screen self = (Screen) (Object) this;
        LinearLayout column = LinearLayout.vertical();
        column.addChild(grid);
        column.addChild(Button.builder(Text.tr("resincontroller.options.button"),
                b -> minecraft.gui.setScreen(new ControllerSettingsScreen(self))).width(150).build(), s -> s.alignHorizontallyCenter());
        return column;
    }
}
