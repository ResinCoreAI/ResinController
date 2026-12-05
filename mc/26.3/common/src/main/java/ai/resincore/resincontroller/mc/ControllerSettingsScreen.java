// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GlyphStyle;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;

import java.util.Locale;
import java.util.function.Consumer;

/** Controller settings: camera, cursor, deadzone, rumble, glyphs, keyboard, and the way to the button bindings. */
public final class ControllerSettingsScreen extends Screen {
    private final Screen parent;

    public ControllerSettingsScreen(Screen parent) {
        super(Text.tr("resincontroller.settings.title"));
        this.parent = parent;
    }

    /** Layout: title, controller card, then the options in two sections, with Buttons and Done at the bottom. */
    private static final int CARD_H = 38, ROW = 22, HEAD = 13, CONTENT_H = CARD_H + 8 + HEAD + 3 * ROW + 6 + HEAD + 2 * ROW;
    private int top, playingY, menusY;

    @Override
    protected void init() {
        final Config c = ResinControllerClient.get().config;
        int left = width / 2 - 155, right = width / 2 + 5, w = 150, h = 20;
        top = Math.max(28, 28 + (height - 33 - 28 - CONTENT_H) / 2);

        playingY = top + CARD_H + 8;
        int y = playingY + HEAD;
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

        menusY = y + ROW + 6;
        y = menusY + HEAD;
        addRenderableWidget(new Slider(left, y, w, h, "cursor_speed", 0.2f, 3f, c.cursorSpeed, v -> c.cursorSpeed = v));
        addRenderableWidget(CycleButton.<GlyphStyle>builder(v -> Text.tr("resincontroller.glyphs." + v.name().toLowerCase(Locale.ROOT)), c.glyphs)
                .withValues(GlyphStyle.values())
                .create(right, y, w, h, Text.tr("resincontroller.option.glyphs"), (b, v) -> c.glyphs = v));
        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(c.keyboardAuto).create(left, y, w, h,
                Text.tr("resincontroller.option.keyboard_auto"), (b, v) -> c.keyboardAuto = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.hints).create(right, y, w, h,
                Text.tr("resincontroller.option.hints"), (b, v) -> c.hints = v));

        addRenderableWidget(Button.builder(Text.tr("resincontroller.settings.buttons"),
                b -> minecraft.gui.setScreen(new BindingsScreen(this))).bounds(left, height - 27, w, h).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(right, height - 27, w, h).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        g.centeredText(font, title, width / 2, 10, Theme.TEXT);
        int x = width / 2 - 155;
        Ui.heading(g, font, Text.tr("resincontroller.context.game"), x, playingY + 2, 310);
        Ui.heading(g, font, Text.tr("resincontroller.context.screen"), x, menusY + 2, 310);
        card(g, x, top, 310, CARD_H);
    }

    /** The controller card: which pad is in use, and a live picture of its sticks, triggers and face buttons. */
    private void card(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        ResinControllerClient client = ResinControllerClient.get();
        Ui.panel(g, x, y, w, h);
        PadInfo pad = client.controllers.active();
        int previewW = 132, textW = w - previewW - 22;
        Ui.round(g, x + 9, y + 11, 5, 5, pad == null ? Theme.FAINT : Theme.GOOD);
        if (pad == null) {
            g.text(font, Text.tr("resincontroller.settings.no_pad"), x + 19, y + 10, Theme.TEXT, false);
            g.text(font, Text.tr("resincontroller.settings.no_pad_hint"), x + 19, y + 22, Theme.MUTED, false);
            return;
        }
        g.text(font, font.plainSubstrByWidth(pad.name, textW), x + 19, y + 10, Theme.TEXT, false);
        String type = Text.tr("resincontroller.glyphs." + client.padType().name().toLowerCase(Locale.ROOT)).getString();
        Component detail = Text.tr(client.controllers.canRumble() ? "resincontroller.settings.pad_rumble" : "resincontroller.settings.pad_detail", type);
        g.text(font, detail, x + 19, y + 22, Theme.MUTED, false);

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

    private static void trigger(GuiGraphicsExtractor g, int x, int y, int h, float pulled) {
        Ui.round(g, x, y, 4, h, Theme.KEY);
        int fill = Math.round(h * Math.max(0f, Math.min(1f, pulled)));
        if (fill > 0) g.fill(x, y + h - fill, x + 4, y + h, Theme.ACCENT);
    }

    private static void face(GuiGraphicsExtractor g, ResinControllerClient client, GamepadState s,
                             ai.resincore.resincontroller.core.input.Button b, int x, int y, int size) {
        if (s.buttons[b.ordinal()]) Ui.round(g, x - 2, y - 2, size + 4, size + 4, Theme.ACCENT);
        client.glyphs.draw(g, b, x, y, size);
    }

    @Override
    public void onClose() {
        ResinControllerClient.get().saveConfig();
        minecraft.gui.setScreen(parent);
    }

    /** A slider over a float setting. */
    static final class Slider extends AbstractSliderButton {
        private final String key;
        private final float min, max;
        private final Consumer<Float> setter;

        Slider(int x, int y, int w, int h, String key, float min, float max, float current, Consumer<Float> setter) {
            super(x, y, w, h, Component.empty(), (current - min) / (max - min));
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
            setMessage(Text.tr("resincontroller.option." + key, String.format(Locale.ROOT, "%.2f", current())));
        }

        @Override
        protected void applyValue() {
            setter.accept(current());
        }
    }
}
