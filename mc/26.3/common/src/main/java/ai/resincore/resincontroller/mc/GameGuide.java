// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * The in-game controller guide: a short list in the top-left corner of what the buttons do right now. It follows what
 * the player looks at and holds (Break or Attack, Place, Eat, Swim up...), and can be turned off in the settings.
 */
final class GameGuide {
    private static final int GLYPH = 11, ROW = 15, PAD = 4, MARGIN = 4;

    private final ResinControllerClient client;

    GameGuide(ResinControllerClient client) {
        this.client = client;
    }

    void render(GuiGraphicsExtractor g) {
        LocalPlayer p = client.mc.player;
        if (p == null || client.mc.gui.screen() != null || client.mc.gui.hud.isHidden() || client.mc.debugEntries.isOverlayVisible()) return;
        List<Button[]> glyphs = new ArrayList<Button[]>();
        List<String> labels = new ArrayList<String>();

        HitResult hit = client.mc.hitResult;
        HitResult.Type looking = hit == null ? HitResult.Type.MISS : hit.getType();
        if (looking == HitResult.Type.ENTITY) add(glyphs, labels, "attack", Action.ATTACK);
        else if (looking == HitResult.Type.BLOCK) add(glyphs, labels, "break", Action.ATTACK);

        String use = use(p.getMainHandItem(), looking);
        if (use != null) add(glyphs, labels, use, Action.USE);

        boolean flying = p.getAbilities().flying;
        add(glyphs, labels, p.isInWater() ? "swim_up" : flying ? "fly_up" : "jump", Action.JUMP);
        add(glyphs, labels, p.isPassenger() ? "dismount" : flying ? "fly_down" : "sneak", Action.SNEAK);
        if (!p.isSprinting() && !flying && p.onGround()) add(glyphs, labels, "sprint", Action.SPRINT);
        add(glyphs, labels, "inventory", Action.INVENTORY);
        if (!p.getMainHandItem().isEmpty()) add(glyphs, labels, "drop", Action.DROP);
        Button prev = client.config.bindings.get(Action.HOTBAR_PREVIOUS), next = client.config.bindings.get(Action.HOTBAR_NEXT);
        if (prev != null && next != null) {
            glyphs.add(new Button[]{prev, next});
            labels.add(Text.tr("resincontroller.guide.hotbar").getString());
        }

        Font font = client.mc.font;
        int y = MARGIN;
        for (int i = 0; i < labels.size(); i++) {
            Button[] bs = glyphs.get(i);
            int glyphsW = bs.length * (GLYPH + 1) - 1;
            int w = PAD + glyphsW + 4 + font.width(labels.get(i)) + PAD;
            Ui.round(g, MARGIN, y, w, ROW - 2, Theme.fade(Theme.PANEL, 0.7f));
            int x = MARGIN + PAD;
            for (Button b : bs) {
                client.glyphs.draw(g, b, x, y + (ROW - 2 - GLYPH) / 2f, GLYPH);
                x += GLYPH + 1;
            }
            g.text(font, labels.get(i), x + 3, y + (ROW - 2 - 8) / 2 + 1, Theme.TEXT, false);
            y += ROW;
        }
    }

    /** What the use button does with this item, or null when it does nothing worth saying. */
    private static String use(ItemStack held, HitResult.Type looking) {
        if (!held.isEmpty()) {
            ItemUseAnimation anim = held.getUseAnimation();
            if (anim == ItemUseAnimation.EAT) return "eat";
            if (anim == ItemUseAnimation.DRINK) return "drink";
            if (anim == ItemUseAnimation.BOW || anim == ItemUseAnimation.CROSSBOW) return "aim";
            if (anim == ItemUseAnimation.BLOCK) return "block";
            if (held.getItem() instanceof BlockItem && looking == HitResult.Type.BLOCK) return "place";
        }
        if (looking == HitResult.Type.ENTITY) return "interact";
        if (looking == HitResult.Type.BLOCK) return "use";
        return null;
    }

    private void add(List<Button[]> glyphs, List<String> labels, String key, Action action) {
        Button b = client.config.bindings.get(action);
        if (b == null) return;
        glyphs.add(new Button[]{b});
        labels.add(Text.tr("resincontroller.guide." + key).getString());
    }
}
