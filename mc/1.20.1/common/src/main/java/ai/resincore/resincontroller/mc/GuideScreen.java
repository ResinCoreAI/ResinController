// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GuideLayout;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;

import java.util.List;
import java.util.Locale;

/**
 * The in-game guide's own settings, with the guide shown where it will be: drag a panel with the mouse and scroll over
 * it to resize, or pick a side with LB/RB and move it with the right stick.
 */
public final class GuideScreen extends Screen {
    private static final int ROW = 22, W = 150, H = 20;
    /** Share of the free room a full right-stick push moves a panel each tick. */
    private static final float STICK_SPEED = 0.025f;

    private final Screen parent;
    /** The panel LB/RB picked and the right stick moves: 0 left, 1 right. */
    private int selected;
    private int dragging = -1;
    private double dragDx, dragDy;
    private int[][] places = new int[2][];

    public GuideScreen(Screen parent) {
        super(Text.tr("resincontroller.guide_screen.title"));
        this.parent = parent;
    }

    private static Config config() {
        return ResinControllerClient.get().config;
    }

    @Override
    protected void init() {
        final Config c = config();
        int x = width / 2 - W / 2;
        int y = Math.max(38, (height - 7 * ROW) / 2 + 8);
        addRenderableWidget(CycleButton.onOffBuilder(c.guide).create(x, y, W, H,
                Text.tr("resincontroller.option.guide"), (b, v) -> c.guide = v));
        y += ROW;
        addRenderableWidget(CycleButton.<GuideLayout>builder(v -> Text.tr("resincontroller.guide_layout." + v.name().toLowerCase(Locale.ROOT)))
                .withValues(GuideLayout.values()).withInitialValue(c.guideLayout)
                .create(x, y, W, H, Text.tr("resincontroller.option.guide_layout"), (b, v) -> {
                    c.guideLayout = v;
                    if (v == GuideLayout.LEFT) selected = 0;
                    if (v == GuideLayout.RIGHT) selected = 1;
                }));
        y += ROW;
        addRenderableWidget(new ControllerSettingsScreen.Slider(x, y, W, H, "guide_size", 0.5f, 2f, c.guideScale, v -> c.guideScale = v, true));
        y += ROW;
        addRenderableWidget(new ControllerSettingsScreen.Slider(x, y, W, H, "guide_opacity", 0f, 1f, c.guideOpacity, v -> c.guideOpacity = v, true));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.guideLabels).create(x, y, W, H,
                Text.tr("resincontroller.option.guide_labels"), (b, v) -> c.guideLabels = v));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.guideAutoHide).create(x, y, W, H,
                Text.tr("resincontroller.option.guide_autohide"), (b, v) -> c.guideAutoHide = v));
        y += ROW;
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Text.tr("resincontroller.guide_screen.reset"), b -> {
            c.resetGuidePlace();
            rebuildWidgets();
        }).bounds(x, y, W / 2 - 2, H).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(x + W / 2 + 2, y, W / 2 - 2, H).build());
    }

    /** Over a world, no blur or dimming: the guide is seen as it will be. */
    @Override
    public void renderBackground(GuiGraphics g) {
        if (minecraft.level == null) super.renderBackground(g);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ResinControllerClient client = ResinControllerClient.get();
        // Before 1.20.2 screens draw their own background.
        renderBackground(g);
        // The guide first, so the settings stay readable when a panel is moved under them.
        List<GameGuide.Entry> entries = minecraft.player != null ? client.guide().entries(minecraft.player) : client.guide().sample();
        int shown = config().guideLayout == GuideLayout.SPLIT ? selected : config().guideLayout == GuideLayout.LEFT ? 0 : 1;
        // Before 1.21.6 depth decides what is in front, and text sits a little forward: push the guide back.
        g.pose().pushPose();
        g.pose().translate(0f, 0f, -100f);
        places = client.guide().draw(g, entries, shown);
        g.flush();
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 10, Theme.TEXT);
        help(g, client);
    }

    /** What moves the panels, under the title (the hotbar is at the bottom). */
    private void help(GuiGraphics g, ResinControllerClient client) {
        String mouse = Text.tr("resincontroller.guide_screen.mouse").getString();
        if (!client.controllerMode()) {
            g.drawCenteredString(font, mouse, width / 2, 23, Theme.MUTED);
            return;
        }
        Button prev = client.config.bindings.get(Action.TAB_PREVIOUS), next = client.config.bindings.get(Action.TAB_NEXT);
        String side = Text.tr("resincontroller.guide_screen.side").getString();
        String move = Text.tr("resincontroller.guide_screen.move").getString();
        int total = (prev != null && next != null ? 24 + font.width(side) + 14 : 0) + 12 + font.width(move);
        int x = width / 2 - total / 2, y = 22;
        if (prev != null && next != null) {
            client.glyphs.draw(g, prev, x, y, 10);
            client.glyphs.draw(g, next, x + 12, y, 10);
            g.drawString(font, side, x + 24, y + 1, Theme.MUTED, false);
            x += 24 + font.width(side) + 14;
        }
        client.glyphs.draw(g, Button.RIGHT_STICK, x, y, 10);
        g.drawString(font, move, x + 12, y + 1, Theme.MUTED, false);
    }

    /** LB and RB pick the panel the right stick moves. */
    void switchSide(int by) {
        if (config().guideLayout != GuideLayout.SPLIT) return;
        selected = Math.floorMod(selected + by, 2);
    }

    @Override
    public void tick() {
        ResinControllerClient client = ResinControllerClient.get();
        if (!client.controllerMode()) return;
        float sx = client.look[0], sy = client.look[1];
        if (sx == 0f && sy == 0f) return;
        Config c = config();
        int side = c.guideLayout == GuideLayout.SPLIT ? selected : c.guideLayout == GuideLayout.LEFT ? 0 : 1;
        if (side == 0) {
            c.guideLeftX = clamp(c.guideLeftX + sx * STICK_SPEED);
            c.guideLeftY = clamp(c.guideLeftY + sy * STICK_SPEED);
        } else {
            c.guideRightX = clamp(c.guideRightX + sx * STICK_SPEED);
            c.guideRightY = clamp(c.guideRightY + sy * STICK_SPEED);
        }
    }

    private int panelAt(double mx, double my) {
        for (int i = 0; i < 2; i++) {
            int[] p = places[i];
            if (p != null && mx >= p[0] && mx < p[0] + p[2] && my >= p[1] && my < p[1] + p[3]) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        int i = panelAt(mouseX, mouseY);
        if (i < 0) return false;
        dragging = selected = i;
        dragDx = mouseX - places[i][0];
        dragDy = mouseY - places[i][1];
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging < 0 || places[dragging] == null) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        int[] p = places[dragging];
        float fx = GuideLayout.frac((float) (mouseX - dragDx), width, p[2], GameGuide.MARGIN);
        float fy = GuideLayout.frac((float) (mouseY - dragDy), height, p[3], GameGuide.MARGIN);
        Config c = config();
        if (dragging == 0) {
            c.guideLeftX = fx;
            c.guideLeftY = fy;
        } else {
            c.guideRightX = fx;
            c.guideRightY = fy;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** The mouse wheel over a panel changes the guide's size (the right stick scrolls too, so only for the mouse). */
    @Override
    public boolean mouseScrolled(double mx, double my, double sy) {
        // Before 1.20.2 the wheel reports only its vertical amount.
        if (!ResinControllerClient.get().controllerMode() && panelAt(mx, my) >= 0 && sy != 0) {
            Config c = config();
            c.guideScale = Math.max(0.5f, Math.min(2f, Math.round((c.guideScale + (sy > 0 ? 0.1f : -0.1f)) * 10f) / 10f));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, sy);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    public void onClose() {
        ResinControllerClient.get().saveConfig();
        minecraft.setScreen(parent);
    }
}
