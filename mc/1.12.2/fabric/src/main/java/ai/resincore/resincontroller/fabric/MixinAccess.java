// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric;

import ai.resincore.resincontroller.fabric.mixin.GuiButtonAccessor;
import ai.resincore.resincontroller.fabric.mixin.GuiContainerAccessor;
import ai.resincore.resincontroller.fabric.mixin.GuiContainerCreativeAccessor;
import ai.resincore.resincontroller.fabric.mixin.GuiScreenAccessor;
import ai.resincore.resincontroller.fabric.mixin.GuiSlotAccessor;
import ai.resincore.resincontroller.fabric.mixin.GuiTextFieldAccessor;
import ai.resincore.resincontroller.fabric.mixin.KeyBindingAccessor;
import ai.resincore.resincontroller.mc.Access;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.Slot;

import java.util.List;

/** The game's hidden members through accessor mixins (remapped with the jar, so no names at runtime). */
final class MixinAccess extends Access {
    @Override
    public void setPressed(KeyBinding k, boolean down) {
        ((KeyBindingAccessor) k).resincontroller$setPressed(down);
    }

    @Override
    public void press(KeyBinding k) {
        KeyBindingAccessor a = (KeyBindingAccessor) k;
        a.resincontroller$setPressTime(a.resincontroller$pressTime() + 1);
    }

    @Override
    public List<GuiButton> buttons(GuiScreen s) {
        return ((GuiScreenAccessor) s).resincontroller$buttons();
    }

    @Override
    public int guiLeft(GuiContainer s) {
        return ((GuiContainerAccessor) s).resincontroller$guiLeft();
    }

    @Override
    public int guiTop(GuiContainer s) {
        return ((GuiContainerAccessor) s).resincontroller$guiTop();
    }

    @Override
    public void setCreativeTab(GuiContainerCreative s, CreativeTabs tab) {
        ((GuiContainerCreativeAccessor) s).resincontroller$setTab(tab);
    }

    @Override
    public int size(GuiSlot list) {
        return ((GuiSlotAccessor) list).resincontroller$size();
    }

    @Override
    public int[] bounds(GuiSlot list) {
        GuiSlotAccessor a = (GuiSlotAccessor) list;
        return new int[]{a.resincontroller$left(), a.resincontroller$width(), a.resincontroller$top(), a.resincontroller$bottom(),
                a.resincontroller$slotHeight(), a.resincontroller$headerPadding()};
    }

    @Override
    public int width(GuiButton b) {
        return ((GuiButtonAccessor) b).resincontroller$width();
    }

    @Override
    public int height(GuiButton b) {
        return ((GuiButtonAccessor) b).resincontroller$height();
    }

    @Override
    public int width(GuiTextField f) {
        return ((GuiTextFieldAccessor) f).resincontroller$width();
    }

    @Override
    public int height(GuiTextField f) {
        return ((GuiTextFieldAccessor) f).resincontroller$height();
    }

    @Override
    public Slot hoveredSlot(GuiContainer s) {
        return ((GuiContainerAccessor) s).resincontroller$hoveredSlot();
    }
}
