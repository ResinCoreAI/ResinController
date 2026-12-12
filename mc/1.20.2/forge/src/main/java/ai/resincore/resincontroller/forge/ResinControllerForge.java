// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge entrypoint: the mods list's Config button opens the controller settings. Before 1.20.5 Forge draws the HUD
 * with its own ForgeGui, which doesn't run Gui.render, so the in-game guide is drawn from the event that follows the
 * HUD. The rest runs through mixins.
 */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerForge {
    public ResinControllerForge() {
        // Early Forge 50 builds and older call a no-argument constructor; the loading context comes from ModLoadingContext.
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ControllerSettingsScreen(parent)));
        // The HUD event is a client class: a server that loads the mod anyway skips it.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
                ResinControllerClient c = ResinControllerClient.getIfReady();
                if (c != null) c.renderGuide(e.getGuiGraphics());
            });
        }
    }
}
