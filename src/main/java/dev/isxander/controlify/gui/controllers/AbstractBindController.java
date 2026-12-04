package dev.isxander.controlify.gui.controllers;

import dev.isxander.controlify.api.event.ControlifyEvents;
import dev.isxander.controlify.bindings.IBind;
import dev.isxander.controlify.controller.ControllerState;
import dev.isxander.controlify.gui.options.ConfigScreen;
import dev.isxander.controlify.gui.options.Option;
import dev.isxander.controlify.gui.options.controller.WidgetControl;
import dev.isxander.controlify.screenop.ComponentProcessor;
import dev.isxander.controlify.screenop.ScreenProcessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/** A row showing the action's name and its bound button; pressing it waits for the next controller input and binds it. */
public abstract class AbstractBindController<T extends ControllerState> extends WidgetControl<IBind<T>, AbstractBindController.BindButton<T>> implements ControlifyEvents.ControllerStateUpdate {
    private static final Component AWAITING_TEXT = Component.translatable("controlify.gui.bind_input_awaiting").withStyle(ChatFormatting.ITALIC);

    public final dev.isxander.controlify.controller.Controller<T, ?> controller;
    private boolean conflicting;
    private boolean awaitingControllerInput = false;
    private boolean justTookInput = false;

    public AbstractBindController(Option<IBind<T>> option, dev.isxander.controlify.controller.Controller<T, ?> controller) {
        super(option);
        this.controller = controller;
    }

    public void setConflicting(boolean conflicting) {
        if (this.conflicting == conflicting) return;
        this.conflicting = conflicting;
        refresh();
    }

    public boolean getConflicting() {
        return this.conflicting;
    }

    @Override
    public AbstractWidget createWidget(ConfigScreen screen, int width) {
        awaitingControllerInput = false;
        justTookInput = false;
        return track(new BindButton<>(this, width));
    }

    @Override
    public void refresh() {
        if (widget == null) return;
        widget.setMessage(option.name());
        updateCommon();
    }

    private void startAwaiting() {
        if (awaitingControllerInput) return;
        awaitingControllerInput = true;
        ControllerBindHandler.setBindListener(this);
    }

    @Override
    public void onControllerStateUpdate(dev.isxander.controlify.controller.Controller<?, ?> controller) {
        if (controller != this.controller) return;

        if (!awaitingControllerInput) return;

        Optional<IBind<T>> pressedBind = getPressedBind();
        if (pressedBind.isPresent()) {
            option.requestSet(pressedBind.get());
            awaitingControllerInput = false;
            justTookInput = true;
            ControllerBindHandler.clearBindListener();
        }
    }

    public abstract Optional<IBind<T>> getPressedBind();

    public static class BindButton<T extends ControllerState> extends Button implements ComponentProcessor {
        private final AbstractBindController<T> control;

        BindButton(AbstractBindController<T> control, int width) {
            super(0, 0, width, 20, control.option().name(), b -> control.startAwaiting(), DEFAULT_NARRATION);
            this.control = control;
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            int right = getX() + getWidth() - 6;
            int centerY = getY() + getHeight() / 2;

            int valueWidth;
            if (control.awaitingControllerInput) {
                valueWidth = font.width(AWAITING_TEXT);
                graphics.drawString(font, AWAITING_TEXT, right - valueWidth, centerY - font.lineHeight / 2, color, true);
            } else {
                IBind<T> bind = control.option().pendingValue();
                valueWidth = bind.drawSize().width();
                bind.draw(graphics, right - valueWidth, centerY);
            }

            Component name = control.conflicting
                    ? getMessage().copy().withStyle(ChatFormatting.RED)
                    : getMessage();
            renderScrollingString(graphics, font, name, getX() + 6, getY(), right - valueWidth - 6, getY() + getHeight(), color);
        }

        @Override
        public boolean overrideControllerButtons(ScreenProcessor<?> screen, dev.isxander.controlify.controller.Controller<?, ?> controller) {
            if (controller != control.controller) return true;

            if (!control.justTookInput && !control.awaitingControllerInput) {
                if (controller.bindings().GUI_PRESS.justPressed()) {
                    control.startAwaiting();
                    return true;
                }
            }

            if (control.justTookInput) {
                control.justTookInput = false;
                return true;
            }

            return false;
        }

        @Override
        public boolean overrideControllerNavigation(ScreenProcessor<?> screen, dev.isxander.controlify.controller.Controller<?, ?> controller) {
            return control.awaitingControllerInput || control.justTookInput;
        }
    }
}
