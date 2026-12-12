// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.Text;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A "Controller..." button in the game's Options, centred in a row of its own under the grid of option screens. 1.19.4
 * builds the screen as one grid with Done as its last row: the button goes in a row just before Done, and the empty
 * row under the FOV slider is made smaller so the screen is no taller than before at the smallest window.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/SpacerElement;height(I)Lnet/minecraft/client/gui/layouts/SpacerElement;"))
    private int resincontroller$smallerGap(int height) {
        return Math.min(height, 8);
    }

    /** Done is the only child added with a column span and its own cell settings. */
    @Redirect(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;ILnet/minecraft/client/gui/layouts/LayoutSettings;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement resincontroller$controllerRow(GridLayout.RowHelper rows, LayoutElement done, int span, LayoutSettings settings) {
        Screen self = (Screen) (Object) this;
        rows.addChild(Button.builder(Text.tr("resincontroller.options.button"),
                b -> minecraft.setScreen(new ControllerSettingsScreen(self))).width(150).build(), 2);
        return rows.addChild(done, span, settings);
    }
}
