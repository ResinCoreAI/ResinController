// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.neoforge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** NeoForge entrypoint: the mods list's Config button opens the controller settings. The rest runs through mixins. */
@Mod(value = ModInfo.MOD_ID, dist = Dist.CLIENT)
public final class ResinControllerNeoForge {
    public ResinControllerNeoForge(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ControllerSettingsScreen(parent));
    }
}
