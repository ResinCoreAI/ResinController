// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.neoforge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.ConfigScreenHandler;

/**
 * NeoForge entrypoint: the mods list's Config button opens the controller settings. The rest runs through mixins.
 * NeoForge 20.2-20.4 still has Forge's ConfigScreenHandler and no {@code dist} on {@code @Mod}.
 */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerNeoForge {
    public ResinControllerNeoForge() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ControllerSettingsScreen(parent)));
    }
}
