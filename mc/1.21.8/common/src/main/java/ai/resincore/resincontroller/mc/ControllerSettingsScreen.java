// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GlyphStyle;
import ai.resincore.resincontroller.core.input.PadInfo;
import net.minecraft.client.gui.GuiGraphics;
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

    @Override
    protected void init() {
        final Config c = ResinControllerClient.get().config;
        int left = width / 2 - 155, right = width / 2 + 5, y = 44, w = 150, h = 20, step = 24;

        addRenderableWidget(new Slider(left, y, w, h, "look_sensitivity", 0.1f, 3f, c.lookSensitivity, v -> c.lookSensitivity = v));
        addRenderableWidget(new Slider(right, y, w, h, "cursor_speed", 0.2f, 3f, c.cursorSpeed, v -> c.cursorSpeed = v));
        y += step;
        addRenderableWidget(new Slider(left, y, w, h, "deadzone", 0f, 0.5f, c.deadzone, v -> c.deadzone = v));
        addRenderableWidget(new Slider(right, y, w, h, "rumble_strength", 0f, 1f, c.rumbleStrength, v -> c.rumbleStrength = v));
        y += step;
        addRenderableWidget(CycleButton.onOffBuilder(c.invertY).create(left, y, w, h,
                Text.tr("resincontroller.option.invert_y"), (b, v) -> c.invertY = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.swapSticks).create(right, y, w, h,
                Text.tr("resincontroller.option.swap_sticks"), (b, v) -> c.swapSticks = v));
        y += step;
        addRenderableWidget(CycleButton.onOffBuilder(c.rumble).create(left, y, w, h,
                Text.tr("resincontroller.option.rumble"), (b, v) -> c.rumble = v));
        addRenderableWidget(CycleButton.<GlyphStyle>builder(v -> Text.tr("resincontroller.glyphs." + v.name().toLowerCase(Locale.ROOT)))
                .withValues(GlyphStyle.values()).withInitialValue(c.glyphs)
                .create(right, y, w, h, Text.tr("resincontroller.option.glyphs"), (b, v) -> c.glyphs = v));
        y += step;
        addRenderableWidget(CycleButton.onOffBuilder(c.keyboardAuto).create(left, y, w, h,
                Text.tr("resincontroller.option.keyboard_auto"), (b, v) -> c.keyboardAuto = v));
        addRenderableWidget(CycleButton.onOffBuilder(c.hints).create(right, y, w, h,
                Text.tr("resincontroller.option.hints"), (b, v) -> c.hints = v));
        y += step + 8;
        addRenderableWidget(Button.builder(Text.tr("resincontroller.settings.buttons"),
                b -> minecraft.setScreen(new BindingsScreen(this))).bounds(width / 2 - 155, y, 310, h).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 27, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        PadInfo pad = ResinControllerClient.get().controllers.active();
        Component status = pad == null ? Text.tr("resincontroller.settings.no_pad")
                : Text.tr("resincontroller.settings.pad", pad.name);
        g.drawCenteredString(font, status, width / 2, 26, pad == null ? 0xFFB0B0B0 : 0xFF8FD18F);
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
