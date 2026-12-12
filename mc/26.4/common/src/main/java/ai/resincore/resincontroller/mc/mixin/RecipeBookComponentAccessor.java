// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The recipe book's page, tabs and "craftable only" switch, so the D-pad can reach them. */
@Mixin(RecipeBookComponent.class)
public interface RecipeBookComponentAccessor {
    @Accessor("recipeBookPage")
    RecipeBookPage resincontroller$getPage();

    /** Since 26.4 the category tabs are a tab bar of item tab buttons. */
    @Accessor("tabBar")
    TabNavigationBar resincontroller$getTabBar();

    @Accessor("filterButton")
    CycleButton<Boolean> resincontroller$getFilter();
}
