// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ControllerSettingsScreen;
import ai.resincore.resincontroller.mc.Gfx;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge entrypoint: the mods list's Config button opens the controller settings. Forge draws the HUD with its own
 * ForgeIngameGui, which doesn't run Gui.render, so the in-game guide is drawn from the event that ends the HUD. The
 * rest runs through mixins (Forge 36 finds the mixin config through the jar manifest's MixinConfigs).
 */
@Mod(ModInfo.MOD_ID)
public final class ResinControllerForge {
    public ResinControllerForge() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
                () -> (mc, parent) -> new ControllerSettingsScreen(parent));
        // The HUD event is a client class: a server that loads the mod anyway skips it.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.addListener((RenderGameOverlayEvent.Post e) -> {
                if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
                ResinControllerClient c = ResinControllerClient.getIfReady();
                if (c != null) c.renderGuide(new Gfx(e.getMatrixStack()));
            });
        }
    }
}
