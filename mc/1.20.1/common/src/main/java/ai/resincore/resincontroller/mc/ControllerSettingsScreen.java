// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GlyphStyle;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Controller settings: camera, cursor, deadzone, rumble, glyphs, keyboard, and the way to the button bindings. */
public final class ControllerSettingsScreen extends Screen {
    private final Screen parent;

    public ControllerSettingsScreen(Screen parent) {
        super(Text.tr("resincontroller.settings.title"));
        this.parent = parent;
    }

    /** Layout: title, controller card, page tabs, one page of options, with Buttons and Done at the bottom. */
    private static final int CARD_H = 38, ROW = 22, TABS_H = 16, TAB_W = 72, CONTENT_H = CARD_H + 8 + TABS_H + 8 + 5 * ROW + 6 + 20;
    /** 0: Playing, 1: Menus. Kept while the screen is rebuilt. */
    private int page;
    private int top, tabsY;
    private Button playingTab, menusTab;
    /** The tabs' names, drawn by {@link #tabs}; the buttons themselves carry none, so their own text can't show through. */
    private static final String[] TAB_KEYS = {"resincontroller.context.game", "resincontroller.context.screen"};

    @Override
    protected void init() {
        final Config c = ResinControllerClient.get().config;
        int left = width / 2 - 155, right = width / 2 + 5, w = 150, h = 20;
        top = Math.max(28, (height - CONTENT_H) / 2);

        tabsY = top + CARD_H + 8;
        playingTab = addRenderableWidget(Button.builder(Component.empty(), b -> setPage(0))
                .bounds(width / 2 - TAB_W, tabsY, TAB_W, TABS_H).build());
        menusTab = addRenderableWidget(Button.builder(Component.empty(), b -> setPage(1))
                .bounds(width / 2, tabsY, TAB_W, TABS_H).build());
        playingTab.active = page != 0;
        menusTab.active = page != 1;

        int y = tabsY + TABS_H + 8;
        // Buttons and Done follow the options, at the same place on both pages; low screens push them to the edge.
        int bottom = Math.min(height - 27, y + 5 * ROW + 6);
        if (page == 0) {
            addRenderableWidget(new Slider(left, y, w, h, "look_sensitivity", 0.1f, 3f, c.lookSensitivity, v -> c.lookSensitivity = v));
            addRenderableWidget(new Slider(right, y, w, h, "deadzone", 0f, 0.5f, c.deadzone, v -> c.deadzone = v));
            y += ROW;
            addRenderableWidget(CycleButton.onOffBuilder(c.invertY).create(left, y, w, h,
                    Text.tr("resincontroller.option.invert_y"), (b, v) -> c.invertY = v));
            addRenderableWidget(CycleButton.onOffBuilder(c.swapSticks).create(right, y, w, h,
                    Text.tr("resincontroller.option.swap_sticks"), (b, v) -> c.swapSticks = v));
            y += ROW;
            addRenderableWidget(CycleButton.onOffBuilder(c.rumble).create(left, y, w, h,
                    Text.tr("resincontroller.option.rumble"), (b, v) -> c.rumble = v));
            addRenderableWidget(new Slider(right, y, w, h, "rumble_strength", 0f, 1f, c.rumbleStrength, v -> c.rumbleStrength = v));
            y += ROW;
            addRenderableWidget(CycleButton.<Boolean>builder(v -> Text.tr(v ? "resincontroller.press.toggle" : "resincontroller.press.hold"))
                    .withValues(Boolean.FALSE, Boolean.TRUE).withInitialValue(c.sneakToggle)
                    .create(left, y, w, h, Text.tr("resincontroller.option.sneak_mode"), (b, v) -> c.sneakToggle = v));
            addRenderableWidget(CycleButton.<Boolean>builder(v -> Text.tr(v ? "resincontroller.press.toggle" : "resincontroller.press.hold"))
                    .withValues(Boolean.FALSE, Boolean.TRUE).withInitialValue(c.sprintToggle)
                    .create(right, y, w, h, Text.tr("resincontroller.option.sprint_mode"), (b, v) -> c.sprintToggle = v));
            y += ROW;
            addRenderableWidget(CycleButton.onOffBuilder(c.guide).create(left, y, w, h,
                    Text.tr("resincontroller.option.guide"), (b, v) -> c.guide = v));
            addRenderableWidget(Button.builder(Text.tr("resincontroller.option.guide_edit"),
                    b -> minecraft.setScreen(new GuideScreen(this))).bounds(right, y, w, h).build());
        } else {
            final Slider cursorSpeed = new Slider(right, y, w, h, "cursor_speed", 0.2f, 3f, c.cursorSpeed, v -> c.cursorSpeed = v);
            cursorSpeed.active = c.pointer;
            addRenderableWidget(CycleButton.<Boolean>builder(v -> Text.tr(v ? "resincontroller.menu_control.pointer" : "resincontroller.menu_control.focus"))
                    .withValues(Boolean.FALSE, Boolean.TRUE).withInitialValue(c.pointer)
                    .create(left, y, w, h, Text.tr("resincontroller.option.menu_control"), (b, v) -> {
                        c.pointer = v;
                        cursorSpeed.active = v;
                    }));
            addRenderableWidget(cursorSpeed);
            y += ROW;
            addRenderableWidget(CycleButton.<GlyphStyle>builder(v -> Text.tr("resincontroller.glyphs." + v.name().toLowerCase(Locale.ROOT)))
                    .withValues(GlyphStyle.values()).withInitialValue(c.glyphs)
                    .create(left, y, w, h, Text.tr("resincontroller.option.glyphs"), (b, v) -> c.glyphs = v));
            addRenderableWidget(CycleButton.onOffBuilder(c.hints).create(right, y, w, h,
                    Text.tr("resincontroller.option.hints"), (b, v) -> c.hints = v));
            y += ROW;
            addRenderableWidget(CycleButton.onOffBuilder(c.keyboardAuto).create(left, y, w, h,
                    Text.tr("resincontroller.option.keyboard_auto"), (b, v) -> c.keyboardAuto = v));
            List<String> languages = new ArrayList<String>();
            languages.add("auto");
            for (KeyboardLayout l : KeyboardLayout.ALL) languages.add(l.id);
            addRenderableWidget(CycleButton.<String>builder(v -> {
                        KeyboardLayout l = KeyboardLayout.byId(v);
                        return l != null ? Component.literal(l.name) : Text.tr("resincontroller.keyboard_language.auto");
                    })
                    .withValues(languages).withInitialValue(c.keyboardLanguage)
                    .create(right, y, w, h, Text.tr("resincontroller.option.keyboard_language"), (b, v) -> c.keyboardLanguage = v));
        }

        // Buttons, Stream and Done share the bottom row.
        int third = (310 - 10) / 3;
        addRenderableWidget(Button.builder(Text.tr("resincontroller.settings.buttons"),
                b -> minecraft.setScreen(new BindingsScreen(this))).bounds(left, bottom, third, h).build());
        addRenderableWidget(Button.builder(Text.tr("resincontroller.settings.stream"),
                b -> minecraft.setScreen(new StreamScreen(this))).bounds(left + third + 5, bottom, third, h).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(left + 2 * (third + 5), bottom, third, h).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Before 1.20.2 screens draw their own background.
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 10, Theme.TEXT);
        int x = width / 2 - 155;
        card(g, x, top, 310, CARD_H);
        // Over the two buttons, text included: draw what is queued, then lift the tabs above it.
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 300f);
        tabs(g);
        g.pose().popPose();
    }

    int page() {
        return page;
    }

    private void setPage(int p) {
        if (p == page) return;
        page = p;
        rebuildWidgets();
    }

    /** LB and RB, like the tabs of the world creation screen. */
    void switchPage(int by) {
        setPage(Math.floorMod(page + by, 2));
    }

    /**
     * The page tabs, drawn over their two buttons as one segmented control: the current page filled with the accent,
     * the other one lit when hovered or selected. The bumpers that switch pages sit at its ends.
     */
    private void tabs(GuiGraphics g) {
        ResinControllerClient client = ResinControllerClient.get();
        int x = width / 2 - TAB_W, y = tabsY;
        Ui.round(g, x - 2, y - 2, TAB_W * 2 + 4, TABS_H + 4, Theme.KEY_SPECIAL);
        Button[] tabs = {playingTab, menusTab};
        for (int i = 0; i < 2; i++) {
            Button tab = tabs[i];
            int tx = x + i * TAB_W, color;
            if (i == page) {
                Ui.round(g, tx, y, TAB_W, TABS_H, Theme.ACCENT);
                color = Theme.ON_ACCENT;
            } else if (tab.isHoveredOrFocused()) {
                Ui.round(g, tx, y, TAB_W, TABS_H, Theme.KEY);
                color = Theme.TEXT;
            } else {
                color = Theme.MUTED;
            }
            Component name = Text.tr(TAB_KEYS[i]);
            g.drawString(font, name, tx + (TAB_W - font.width(name)) / 2, y + (TABS_H - 8) / 2 + 1, color, false);
        }
        if (client.controllerMode()) {
            ai.resincore.resincontroller.core.input.Button lb = client.config.bindings.get(ai.resincore.resincontroller.core.binding.Action.TAB_PREVIOUS);
            ai.resincore.resincontroller.core.input.Button rb = client.config.bindings.get(ai.resincore.resincontroller.core.binding.Action.TAB_NEXT);
            if (lb != null) client.glyphs.draw(g, lb, x - 18, y + 2, 12);
            if (rb != null) client.glyphs.draw(g, rb, x + TAB_W * 2 + 6, y + 2, 12);
        }
    }

    /** The controller card: which pad is in use, and a live picture of its sticks, triggers and face buttons. */
    private void card(GuiGraphics g, int x, int y, int w, int h) {
        ResinControllerClient client = ResinControllerClient.get();
        Ui.panel(g, x, y, w, h);
        PadInfo pad = client.controllers.active();
        int previewW = 132, textW = w - previewW - 22;
        Ui.round(g, x + 9, y + 11, 5, 5, pad == null ? Theme.FAINT : Theme.GOOD);
        if (pad == null) {
            g.drawString(font, Text.tr("resincontroller.settings.no_pad"), x + 19, y + 10, Theme.TEXT, false);
            g.drawString(font, Text.tr("resincontroller.settings.no_pad_hint"), x + 19, y + 22, Theme.MUTED, false);
            return;
        }
        g.drawString(font, font.plainSubstrByWidth(pad.name, textW), x + 19, y + 10, Theme.TEXT, false);
        String type = Text.tr("resincontroller.glyphs." + client.padType().name().toLowerCase(Locale.ROOT)).getString();
        Component detail = Text.tr(client.controllers.canRumble() ? "resincontroller.settings.pad_rumble" : "resincontroller.settings.pad_detail", type);
        g.drawString(font, detail, x + 19, y + 22, Theme.MUTED, false);

        // Preview, right side: LT, left stick, face buttons, right stick, RT.
        GamepadState s = client.controllers.state();
        int px = x + w - previewW - 6, cy = y + h / 2;
        trigger(g, px, y + 7, h - 14, s.trigger(Axis.LEFT_TRIGGER));
        client.glyphs.drawStick(g, px + 22, cy, 24f, s.axis(Axis.LEFT_X), s.axis(Axis.LEFT_Y), s.buttons[ai.resincore.resincontroller.core.input.Button.LEFT_STICK.ordinal()]);
        int fx = px + 66, size = 10;
        face(g, client, s, ai.resincore.resincontroller.core.input.Button.Y, fx, cy - 12, size);
        face(g, client, s, ai.resincore.resincontroller.core.input.Button.X, fx - 11, cy - 5, size);
        face(g, client, s, ai.resincore.resincontroller.core.input.Button.B, fx + 11, cy - 5, size);
        face(g, client, s, ai.resincore.resincontroller.core.input.Button.A, fx, cy + 2, size);
        client.glyphs.drawStick(g, px + 104, cy, 24f, s.axis(Axis.RIGHT_X), s.axis(Axis.RIGHT_Y), s.buttons[ai.resincore.resincontroller.core.input.Button.RIGHT_STICK.ordinal()]);
        trigger(g, px + previewW - 4, y + 7, h - 14, s.trigger(Axis.RIGHT_TRIGGER));
    }

    private static void trigger(GuiGraphics g, int x, int y, int h, float pulled) {
        Ui.round(g, x, y, 4, h, Theme.KEY);
        int fill = Math.round(h * Math.max(0f, Math.min(1f, pulled)));
        if (fill > 0) g.fill(x, y + h - fill, x + 4, y + h, Theme.ACCENT);
    }

    private static void face(GuiGraphics g, ResinControllerClient client, GamepadState s,
                             ai.resincore.resincontroller.core.input.Button b, int x, int y, int size) {
        client.glyphs.draw(g, b, x, y, size);
    }

    @Override
    public void onClose() {
        ResinControllerClient.get().saveConfig();
        minecraft.setScreen(parent);
    }

    /** A slider over a float setting. */
    static final class Slider extends AbstractSliderButton {
        private final String key;
        private final float min, max;
        private final Consumer<Float> setter;
        private final boolean percent;

        Slider(int x, int y, int w, int h, String key, float min, float max, float current, Consumer<Float> setter) {
            this(x, y, w, h, key, min, max, current, setter, false);
        }

        /** {@code percent}: show the value as a percentage (1 = 100%). */
        Slider(int x, int y, int w, int h, String key, float min, float max, float current, Consumer<Float> setter, boolean percent) {
            super(x, y, w, h, Component.empty(), (current - min) / (max - min));
            this.percent = percent;
            this.key = key;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private float current() {
            return min + (float) value * (max - min);
        }

        @Override
        protected void updateMessage() {
            String v = percent ? Math.round(current() * 100f) + "%" : String.format(Locale.ROOT, "%.2f", current());
            setMessage(Text.tr("resincontroller.option." + key, v));
        }

        @Override
        protected void applyValue() {
            setter.accept(current());
        }
    }
}
