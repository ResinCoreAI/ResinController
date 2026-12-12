// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.neoforge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.ConfigScreenHandler;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge entrypoint: the mods list's Config button opens the controller settings. The rest runs through mixins.
 * NeoForge 20.2-20.4 still has Forge's ConfigScreenHandler and no {@code dist} on {@code @Mod}. It also draws the HUD
 * with its own ExtendedGui, which doesn't run Gui.render, so the in-game guide is drawn from the event that follows
 * the HUD.
 */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerNeoForge {
    public ResinControllerNeoForge() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ControllerSettingsScreen(parent)));
        // The HUD event is a client class: a server that loads the mod anyway skips it.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
                ResinControllerClient c = ResinControllerClient.getIfReady();
                if (c != null) c.renderGuide(e.getGuiGraphics());
            });
        }
    }
}
