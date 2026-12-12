// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(net.minecraft.client.gui.GuiSlot.class)
public interface GuiSlotAccessor {
    @Invoker("getSize") int resincontroller$size();
    @Accessor("headerPadding") int resincontroller$headerPadding();
    @Accessor("left") int resincontroller$left();
    @Accessor("width") int resincontroller$width();
    @Accessor("top") int resincontroller$top();
    @Accessor("bottom") int resincontroller$bottom();
    @Accessor("slotHeight") int resincontroller$slotHeight();
}
