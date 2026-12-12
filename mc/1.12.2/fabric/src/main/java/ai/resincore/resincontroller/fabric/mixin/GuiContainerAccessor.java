// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(net.minecraft.client.gui.inventory.GuiContainer.class)
public interface GuiContainerAccessor {
    @Accessor("guiLeft") int resincontroller$guiLeft();
    @Accessor("guiTop") int resincontroller$guiTop();
    @Accessor("hoveredSlot") net.minecraft.inventory.Slot resincontroller$hoveredSlot();
}
