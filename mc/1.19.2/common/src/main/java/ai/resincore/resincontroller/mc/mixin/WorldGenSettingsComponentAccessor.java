// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.worldselection.WorldGenSettingsComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The world type button, so the automated test can pick a superflat world. */
@Mixin(WorldGenSettingsComponent.class)
public interface WorldGenSettingsComponentAccessor {
    @Accessor("typeButton")
    CycleButton<?> resincontroller$getTypeButton();
}
