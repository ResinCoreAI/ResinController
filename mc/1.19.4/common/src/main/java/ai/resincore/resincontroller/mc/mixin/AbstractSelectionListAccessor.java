// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Where a list's rows are, for snapping. */
@Mixin(AbstractSelectionList.class)
public interface AbstractSelectionListAccessor {
    @Invoker("getRowTop")
    int resincontroller$getRowTop(int index);

    @Invoker("getItemCount")
    int resincontroller$getItemCount();

    @Accessor("itemHeight")
    int resincontroller$getItemHeight();

    /** Before 1.20.3 a list is not a widget: its top and bottom edges are these fields. */
    @Accessor("y0")
    int resincontroller$getTop();

    @Accessor("y1")
    int resincontroller$getBottom();
}
