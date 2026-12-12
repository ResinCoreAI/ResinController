// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.forge;

import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Forge 1.12.2 entry: client only, never required on servers. Everything else happens in the shared client code. */
@Mod(modid = ModInfo.MOD_ID, name = ModInfo.NAME, useMetadata = true, clientSideOnly = true, acceptableRemoteVersions = "*",
        acceptedMinecraftVersions = "[1.12.2]", guiFactory = "ai.resincore.resincontroller.forge.ConfigGuiFactory")
public final class ResinControllerForge {
    static {
        // In test runs the window is hidden from here on; Forge loads mods after the window is already up.
        ResinControllerClient.early();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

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

    @SubscribeEvent
    public void drawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        ResinControllerClient.get().renderScreen(event.getGui());
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) ResinControllerClient.get().renderHud();
    }

    @SubscribeEvent
    public void initGui(GuiScreenEvent.InitGuiEvent.Post event) {
        ResinControllerClient.get().initGui(event.getGui(), event.getButtonList());
    }

    @SubscribeEvent
    public void action(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (ResinControllerClient.get().actionPerformed(event.getGui(), event.getButton())) event.setCanceled(true);
    }
}
