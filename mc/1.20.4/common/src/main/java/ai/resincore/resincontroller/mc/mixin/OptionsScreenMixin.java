// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.Text;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A "Controller..." button in the game's Options, centred in a row of its own. Before 1.20.5 the screen is one grid
 * (no header and footer layout): FOV and Online, a 26-high spacer row, the option screens, Done. The button takes the
 * place of the spacer, in a frame of the spacer's height, so it sits between FOV and the option screens and nothing
 * else moves.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;I)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement resincontroller$controllerButton(LayoutElement spacer) {
        Screen self = (Screen) (Object) this;
        FrameLayout row = new FrameLayout(0, spacer.getHeight());
        row.addChild(Button.builder(Text.tr("resincontroller.options.button"),
                b -> minecraft.setScreen(new ControllerSettingsScreen(self))).width(150).build(),
                row.newChildLayoutSettings().alignHorizontallyCenter().alignVerticallyMiddle());
        return row;
    }
}
