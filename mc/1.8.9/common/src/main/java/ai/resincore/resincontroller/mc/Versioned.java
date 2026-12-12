// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.inventory.Slot;
import net.minecraft.util.MovementInput;

/** The few names that differ between 1.8.9 and 1.12.2 (this is the 1.8.9 copy), kept in one place so the two layers stay alike. */
final class Versioned {
    private Versioned() {}

    /** The vanilla button sheet (sliders draw their handle from it). */
    static final net.minecraft.util.ResourceLocation BUTTON_TEXTURES = new net.minecraft.util.ResourceLocation("textures/gui/widgets.png");

    static void turn(EntityPlayerSP player, float yaw, float pitch) {
        player.setAngles(yaw, pitch);
    }

    /** 1.8.9 has no direction flags: everything (boats too) reads the analog values. */
    static void directions(MovementInput input, boolean forward, boolean back, boolean left, boolean right) {
    }

    static int x(GuiButton b) {
        return b.xPosition;
    }

    static int y(GuiButton b) {
        return b.yPosition;
    }

    static int w(GuiButton b) {
        return Access.get().width(b);
    }

    static int h(GuiButton b) {
        return Access.get().height(b);
    }

    static int w(GuiTextField f) {
        return Access.get().width(f);
    }

    static int h(GuiTextField f) {
        return Access.get().height(f);
    }

    static void place(GuiButton b, int x, int y) {
        b.xPosition = x;
        b.yPosition = y;
    }

    static int x(GuiTextField f) {
        return f.xPosition;
    }

    static int y(GuiTextField f) {
        return f.yPosition;
    }

    static int slotX(Slot s) {
        return s.xDisplayPosition;
    }

    static int slotY(Slot s) {
        return s.yDisplayPosition;
    }

    static boolean slotActive(Slot s) {
        return s.canBeHovered();
    }
}
