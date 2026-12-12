// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import java.io.File;

/** Test helpers whose game calls differ between versions. */
final class Worlds {
    /** Hurts the player a little (there is no /damage before 1.19.4). */
    static final String HURT_COMMAND = "/effect @p minecraft:instant_damage 1 0";

    private Worlds() {}

    /** A fresh creative superflat world with cheats, named so the next test run finds and removes it. */
    static void createTestWorld(Minecraft mc) {
        File saves = new File(mc.gameDir, "saves");
        File[] old = saves.listFiles();
        if (old != null) for (File f : old) if (f.getName().startsWith("rctest-")) delete(f);
        String folder = "rctest-" + System.currentTimeMillis();
        WorldSettings ws = new WorldSettings(1234L, GameType.CREATIVE, false, false, WorldType.FLAT);
        ws.enableCommands();
        Log.info("Test: creating world " + folder);
        mc.launchIntegratedServer(folder, "Resin Controller Test", ws);
    }

    private static void delete(File f) {
        File[] inner = f.listFiles();
        if (inner != null) for (File i : inner) delete(i);
        if (!f.delete()) Log.warn("Test: could not delete " + f);
    }

    static boolean isEmpty(ItemStack s) {
        return s.isEmpty();
    }

    static Item stone() {
        return Item.getItemFromBlock(Blocks.STONE);
    }

    static int count(EntityPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) if (!s.isEmpty() && s.getItem() == item) n += s.getCount();
        return n;
    }

    static String screenshot(Minecraft mc, String name) {
        return ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer()).getUnformattedText();
    }
}
