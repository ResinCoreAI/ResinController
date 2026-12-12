// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

/** Forge entrypoint: the mods list's Config button opens the controller settings. The rest runs through mixins. */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerForge {
    public ResinControllerForge() {
        // Early Forge 50 builds and older call a no-argument constructor; the loading context comes from ModLoadingContext.
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ControllerSettingsScreen(parent)));
    }
}
