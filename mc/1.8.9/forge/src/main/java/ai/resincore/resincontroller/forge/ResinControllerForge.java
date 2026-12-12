// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Forge 1.8.9 entry: client only, never required on servers. Everything else happens in the shared client code. */
@Mod(modid = ModInfo.MOD_ID, name = ModInfo.NAME, useMetadata = true, clientSideOnly = true, acceptableRemoteVersions = "*",
        acceptedMinecraftVersions = "[1.8.9]", guiFactory = "ai.resincore.resincontroller.forge.ConfigGuiFactory")
public final class ResinControllerForge {
    static {
        // In test runs the window is hidden from here on; Forge loads mods after the window is already up.
        ResinControllerClient.early();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
        // In 1.8.9 the tick events are posted on FML's own bus.
        FMLCommonHandler.instance().bus().register(new Ticks());
    }

    public static final class Ticks {
        @SubscribeEvent
        public void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.START) ResinControllerClient.get().tickStart();
            else ResinControllerClient.get().tickEnd();
        }

        @SubscribeEvent
        public void frame(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) ResinControllerClient.get().frame();
            else ResinControllerClient.get().afterFrame();
        }
    }

    @SubscribeEvent
    public void drawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        ResinControllerClient.get().renderScreen(event.gui);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.type == RenderGameOverlayEvent.ElementType.ALL) ResinControllerClient.get().renderHud();
    }

    @SubscribeEvent
    public void initGui(GuiScreenEvent.InitGuiEvent.Post event) {
        ResinControllerClient.get().initGui(event.gui, event.buttonList);
    }

    @SubscribeEvent
    public void action(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (ResinControllerClient.get().actionPerformed(event.gui, event.button)) event.setCanceled(true);
    }
}
