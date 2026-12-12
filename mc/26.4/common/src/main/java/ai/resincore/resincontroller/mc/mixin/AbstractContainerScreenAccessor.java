// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Where a container screen's slots are, for snapping. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int resincontroller$getLeftPos();

    @Accessor("topPos")
    int resincontroller$getTopPos();

    /** Since 26.4 slots are widgets and the hovered one is found on demand. */
    @Invoker("getHoveredSlot")
    SlotWidget resincontroller$getHoveredSlot();
}
