// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Creative tabs on the bumpers. */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeModeInventoryScreenAccessor {
    /** Before 1.19.3 the selected tab is its index in CreativeModeTab.TABS. */
    @Accessor("selectedTab")
    static int resincontroller$getSelectedTab() {
        throw new AssertionError();
    }

    @Invoker("selectTab")
    void resincontroller$selectTab(net.minecraft.world.item.CreativeModeTab tab);
}
