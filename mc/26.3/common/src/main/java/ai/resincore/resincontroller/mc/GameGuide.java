// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GuideLayout;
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
 * The in-game controller guide: what the buttons do right now, following what the player looks at and holds (Break or
 * Attack, Place, Eat, Swim up...). The rows are split over two panels like the controller's two hands: left trigger,
 * bumper, stick and D-pad on the left, the rest on the right. Size, background, names, auto-hide and where each panel
 * sits are settings ({@link GuideScreen} moves them).
 */
final class GameGuide {
    static final int GLYPH = 11, ROW = 14, PAD = 4, MARGIN = 4;
    /** With auto-hide, how long the guide stays after what it says changed. */
    private static final long SHOW_NANOS = 6_000_000_000L;

    /** One row: the button(s) and what they do. */
    static final class Entry {
        final Button[] buttons;
        final String label;

        Entry(Button[] buttons, String label) {
            this.buttons = buttons;
            this.label = label;
        }
    }

    private final ResinControllerClient client;
    private String shown = "";
    private long changedAt;

    GameGuide(ResinControllerClient client) {
        this.client = client;
    }

    void render(GuiGraphicsExtractor g) {
        LocalPlayer p = client.mc.player;
        if (p == null || client.mc.gui.screen() != null || client.mc.gui.hud.isHidden() || client.mc.debugEntries.isOverlayVisible()) return;
        List<Entry> entries = entries(p);
        if (client.config.guideAutoHide) {
            StringBuilder key = new StringBuilder();
            for (Entry e : entries) key.append(e.label).append('|');
            long now = System.nanoTime();
            if (!key.toString().equals(shown)) {
                shown = key.toString();
                changedAt = now;
            }
            if (now - changedAt > SHOW_NANOS) return;
        }
        draw(g, entries, -1);
    }

    /** What the guide says for this player now. */
    List<Entry> entries(LocalPlayer p) {
        List<Entry> out = new ArrayList<Entry>();
        HitResult hit = client.mc.hitResult;
        HitResult.Type looking = hit == null ? HitResult.Type.MISS : hit.getType();
        if (looking == HitResult.Type.ENTITY) add(out, "attack", Action.ATTACK);
        else if (looking == HitResult.Type.BLOCK) add(out, "break", Action.ATTACK);

        String use = use(p.getMainHandItem(), looking);
        if (use != null) add(out, use, Action.USE);

        boolean flying = p.getAbilities().flying;
        add(out, p.isInWater() ? "swim_up" : flying ? "fly_up" : "jump", Action.JUMP);
        add(out, p.isPassenger() ? "dismount" : flying ? "fly_down" : client.game.latched(Action.SNEAK) ? "stand_up" : "sneak", Action.SNEAK);
        if (client.game.latched(Action.SPRINT)) add(out, "walk", Action.SPRINT);
        else if (!p.isSprinting() && !flying && p.onGround()) add(out, "sprint", Action.SPRINT);
        add(out, "inventory", Action.INVENTORY);
        if (!p.getMainHandItem().isEmpty()) add(out, "drop", Action.DROP);
        hotbar(out);
        return out;
    }

    /** A typical guide, for the editor when there is no world to read it from. */
    List<Entry> sample() {
        List<Entry> out = new ArrayList<Entry>();
        add(out, "break", Action.ATTACK);
        add(out, "place", Action.USE);
        add(out, "jump", Action.JUMP);
        add(out, "sneak", Action.SNEAK);
        add(out, "sprint", Action.SPRINT);
        add(out, "inventory", Action.INVENTORY);
        hotbar(out);
        return out;
    }

    /**
     * Draws the panels where the settings put them and returns their places on screen, {@code {x, y, w, h}} for the
     * left and the right panel, null for one with nothing in it. {@code selected} (0 or 1, -1 for none) gets a frame,
     * for the editor.
     */
    int[][] draw(GuiGraphicsExtractor g, List<Entry> entries, int selected) {
        Config c = client.config;
        Font font = client.mc.font;
        List<List<Entry>> sides = new ArrayList<List<Entry>>();
        sides.add(new ArrayList<Entry>());
        sides.add(new ArrayList<Entry>());
        for (Entry e : entries) sides.get(c.guideLayout.side(e.buttons[0])).add(e);

        int sw = g.guiWidth(), sh = g.guiHeight();
        float scale = c.guideScale;
        int[][] places = new int[2][];
        for (int side = 0; side < 2; side++) {
            List<Entry> rows = sides.get(side);
            if (rows.isEmpty()) continue;
            int w = 0;
            for (Entry e : rows) w = Math.max(w, rowWidth(font, e, c.guideLabels));
            w += PAD * 2;
            int h = rows.size() * ROW + PAD;
            int pw = Math.round(w * scale), ph = Math.round(h * scale);
            int x = GuideLayout.place(side == 0 ? c.guideLeftX : c.guideRightX, sw, pw, MARGIN);
            int y = GuideLayout.place(side == 0 ? c.guideLeftY : c.guideRightY, sh, ph, MARGIN);
            places[side] = new int[]{x, y, pw, ph};

            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(scale, scale);
            if (c.guideOpacity > 0.01f) Ui.round(g, 0, 0, w, h, Theme.fade(Theme.PANEL, c.guideOpacity));
            int ry = PAD;
            for (Entry e : rows) {
                drawRow(g, font, e, side, w, ry, c.guideLabels);
                ry += ROW;
            }
            g.pose().popMatrix();
            if (side == selected) Ui.roundOutline(g, x - 2, y - 2, pw + 4, ph + 4, Theme.ACCENT);
        }
        return places;
    }

    private static int rowWidth(Font font, Entry e, boolean labels) {
        int glyphs = e.buttons.length * (GLYPH + 1) - 1;
        return labels ? glyphs + 4 + font.width(e.label) : glyphs;
    }

    /** Left panel: icons then name. Right panel: the mirror, so the icons line up on the outer edge. */
    private void drawRow(GuiGraphicsExtractor g, Font font, Entry e, int side, int w, int y, boolean labels) {
        int glyphs = e.buttons.length * (GLYPH + 1) - 1;
        int gx = side == 0 ? PAD : w - PAD - glyphs;
        for (Button b : e.buttons) {
            client.glyphs.draw(g, b, gx, y, GLYPH);
            gx += GLYPH + 1;
        }
        if (!labels) return;
        int tx = side == 0 ? PAD + glyphs + 4 : w - PAD - glyphs - 4 - font.width(e.label);
        g.text(font, e.label, tx, y + (GLYPH - 8) / 2 + 1, Theme.TEXT, true);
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

    private void hotbar(List<Entry> out) {
        Button prev = client.config.bindings.get(Action.HOTBAR_PREVIOUS), next = client.config.bindings.get(Action.HOTBAR_NEXT);
        if (prev != null && next != null) out.add(new Entry(new Button[]{prev, next}, Text.tr("resincontroller.guide.hotbar").getString()));
    }

    private void add(List<Entry> out, String key, Action action) {
        Button b = client.config.bindings.get(action);
        if (b == null) return;
        out.add(new Entry(new Button[]{b}, Text.tr("resincontroller.guide." + key).getString()));
    }
}
