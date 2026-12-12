// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Tab bars (world creation and others) on the bumpers. */
@Mixin(TabNavigationBar.class)
public interface TabNavigationBarAccessor {
    @Invoker("currentTabIndex")
    int resincontroller$currentTabIndex();
}
