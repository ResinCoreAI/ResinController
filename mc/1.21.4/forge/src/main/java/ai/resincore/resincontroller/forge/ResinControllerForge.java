// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Forge entrypoint: the mods list's Config button opens the controller settings. The rest runs through mixins. */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerForge {
    public ResinControllerForge(FMLJavaModLoadingContext context) {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ControllerSettingsScreen(parent)));
    }
}
