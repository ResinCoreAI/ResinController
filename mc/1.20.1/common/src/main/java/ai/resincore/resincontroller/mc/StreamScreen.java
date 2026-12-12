// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GuideLayout;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.stream.StreamParts;
import ai.resincore.resincontroller.core.stream.StreamSkins;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The stream overlay's settings, with the overlay shown where it will be: drag it with the mouse and scroll over it
 * to resize, or move it with the right stick. Skins are read again each time this screen opens.
 */
public final class StreamScreen extends Screen {
    private static final int ROW = 22, W = 150, H = 20;
    /** Share of the free room a full right-stick push moves the overlay each tick. */
    private static final float STICK_SPEED = 0.025f;

    private final Screen parent;
    private boolean dragging;
    private double dragDx, dragDy;
    private int[] place;

    public StreamScreen(Screen parent) {
        super(Text.tr("resincontroller.stream_screen.title"));
        this.parent = parent;
        ResinControllerClient.get().stream.skins.reload();
    }

    private static Config config() {
        return ResinControllerClient.get().config;
    }

    @Override
    protected void init() {
        final Config c = config();
        final StreamHud hud = ResinControllerClient.get().stream;
        int left = width / 2 - W - 5, right = width / 2 + 5;
        int y = Math.max(36, (height - 8 * ROW) / 2 + 8);
        addRenderableWidget(CycleButton.onOffBuilder(c.streamOverlay).create(left, y, W, H,
                Text.tr("resincontroller.option.stream"), (b, v) -> c.streamOverlay = v));
        List<String> looks = new ArrayList<String>();
        looks.add(StreamParts.AUTO);
        looks.addAll(Arrays.asList(StreamParts.FAMILIES));
        if (!looks.contains(c.streamLook)) c.streamLook = StreamParts.AUTO;
        addRenderableWidget(CycleButton.<String>builder(v -> skinName("look", v))
                .withValues(looks).withInitialValue(c.streamLook)
                .create(right, y, W, H, Text.tr("resincontroller.option.stream_look"), (b, v) -> c.streamLook = v));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.streamMenus).create(left, y, W, H,
                Text.tr("resincontroller.option.stream_menus"), (b, v) -> c.streamMenus = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.streamPressFx).create(right, y, W, H,
                Text.tr("resincontroller.option.stream_fx"), (b, v) -> c.streamPressFx = v));
        y += ROW;
        List<String> bodies = hud.skins.bodyNames();
        if (!bodies.contains(c.streamSkin)) c.streamSkin = StreamSkins.DARK;
        addRenderableWidget(CycleButton.<String>builder(v -> skinName("controller", v))
                .withValues(bodies).withInitialValue(c.streamSkin)
                .create(left, y, W, H, Text.tr("resincontroller.option.stream_skin"), (b, v) -> c.streamSkin = v));
        List<String> buttons = hud.skins.buttonNames();
        if (!buttons.contains(c.streamButtons)) c.streamButtons = StreamSkins.AUTO;
        addRenderableWidget(CycleButton.<String>builder(v -> skinName("buttons", v))
                .withValues(buttons).withInitialValue(c.streamButtons)
                .create(right, y, W, H, Text.tr("resincontroller.option.stream_buttons"), (b, v) -> c.streamButtons = v));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.streamSticks).create(left, y, W, H,
                Text.tr("resincontroller.option.stream_sticks"), (b, v) -> c.streamSticks = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.streamTriggers).create(right, y, W, H,
                Text.tr("resincontroller.option.stream_triggers"), (b, v) -> c.streamTriggers = v));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.streamCounter).create(left, y, W, H,
                Text.tr("resincontroller.option.stream_counter"), (b, v) -> c.streamCounter = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.streamCounterEach).create(right, y, W, H,
                Text.tr("resincontroller.option.stream_counter_each"), (b, v) -> c.streamCounterEach = v));
        y += ROW;
        addRenderableWidget(new ControllerSettingsScreen.Slider(left, y, W, H, "stream_size", 0.5f, 4f, c.streamScale, v -> c.streamScale = v, true));
        addRenderableWidget(new ControllerSettingsScreen.Slider(right, y, W, H, "stream_opacity", 0f, 1f, c.streamOpacity, v -> c.streamOpacity = v, true));
        y += ROW;
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Text.tr("resincontroller.stream_screen.reset_count"),
                b -> hud.counter.reset()).bounds(left, y, W, H).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Text.tr("resincontroller.stream_screen.skins_folder"), b -> {
            hud.skins.writeExamples();
            StreamSkins.open(hud.skins.dir());
        }).bounds(right, y, W, H).build());
        y += ROW;
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Text.tr("resincontroller.stream_screen.reset_place"), b -> {
            c.resetStreamPlace();
            rebuildWidgets();
        }).bounds(left, y, W, H).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(right, y, W, H).build());
    }

    /** A skin's or look's name: built-in ones translated, folders as they are named. */
    private static Component skinName(String kind, String v) {
        boolean builtIn = kind.equals("look") || (kind.equals("controller") ? StreamSkins.builtInBody(v) : StreamSkins.builtInButtons(v));
        return builtIn ? Text.tr("resincontroller.stream." + kind + "." + v) : Component.literal(v);
    }

    /** Over a world, no blur or dimming: the overlay is seen as it will be. */
    @Override
    public void renderBackground(GuiGraphics g) {
        if (minecraft.level == null) super.renderBackground(g);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ResinControllerClient client = ResinControllerClient.get();
        // Before 1.20.2 screens draw their own background.
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 10, Theme.TEXT);
        help(g, client);
        // The overlay over the settings, so it can always be seen and grabbed.
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 300f);
        place = client.stream.drawPlaced(g, width, height);
        Ui.roundOutline(g, place[0] - 2, place[1] - 2, place[2] + 4, place[3] + 4, Theme.ACCENT);
        g.flush();
        g.pose().popPose();
    }

    /** What moves the overlay, under the title. */
    private void help(GuiGraphics g, ResinControllerClient client) {
        if (!client.controllerMode()) {
            g.drawCenteredString(font, Text.tr("resincontroller.stream_screen.mouse"), width / 2, 22, Theme.MUTED);
            return;
        }
        String move = Text.tr("resincontroller.guide_screen.move").getString();
        int total = 12 + font.width(move);
        int x = width / 2 - total / 2, y = 21;
        client.glyphs.draw(g, Button.RIGHT_STICK, x, y, 10);
        g.drawString(font, move, x + 12, y + 1, Theme.MUTED, false);
    }

    @Override
    public void tick() {
        ResinControllerClient client = ResinControllerClient.get();
        if (!client.controllerMode()) return;
        float sx = client.look[0], sy = client.look[1];
        if (sx == 0f && sy == 0f) return;
        Config c = config();
        c.streamX = clamp(c.streamX + sx * STICK_SPEED);
        c.streamY = clamp(c.streamY + sy * STICK_SPEED);
    }

    private boolean over(double mx, double my) {
        return place != null && mx >= place[0] && mx < place[0] + place[2] && my >= place[1] && my < place[1] + place[3];
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // The overlay is drawn on top, so it takes the click first.
        if (!over(mouseX, mouseY)) return super.mouseClicked(mouseX, mouseY, button);
        dragging = true;
        dragDx = mouseX - place[0];
        dragDy = mouseY - place[1];
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (!dragging || place == null) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        Config c = config();
        c.streamX = GuideLayout.frac((float) (mouseX - dragDx), width, place[2], StreamHud.MARGIN);
        c.streamY = GuideLayout.frac((float) (mouseY - dragDy), height, place[3], StreamHud.MARGIN);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** The mouse wheel over the overlay changes its size (the right stick scrolls too, so only for the mouse). */
    @Override
    public boolean mouseScrolled(double mx, double my, double sy) {
        // Before 1.20.2 the wheel reports only its vertical amount.
        if (!ResinControllerClient.get().controllerMode() && over(mx, my) && sy != 0) {
            Config c = config();
            c.streamScale = Math.max(0.5f, Math.min(4f, Math.round((c.streamScale + (sy > 0 ? 0.1f : -0.1f)) * 10f) / 10f));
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
        ResinControllerClient client = ResinControllerClient.get();
        client.saveConfig();
        minecraft.setScreen(parent);
    }
}
