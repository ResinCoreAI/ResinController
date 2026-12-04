package dev.isxander.controlify.gui.controllers;

import dev.isxander.controlify.Controlify;
import dev.isxander.controlify.bindings.input.*;
import dev.isxander.controlify.controller.*;
import dev.isxander.controlify.controller.input.ControllerStateView;
import dev.isxander.controlify.controller.input.HatState;
import dev.isxander.controlify.controller.input.InputComponent;
import dev.isxander.controlify.controller.input.Inputs;
import dev.isxander.controlify.gui.options.ConfigScreen;
import dev.isxander.controlify.gui.options.Option;
import dev.isxander.controlify.gui.options.controller.WidgetControl;
import dev.isxander.controlify.gui.screen.BindConsumerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** A row showing "Action: [button]"; pressing it waits for the next controller input and binds it. */
public class BindController extends WidgetControl<Input, Button> {
    public final @Nullable ControllerEntity controller;
    private boolean conflicting;
    private boolean awaitingControllerInput;

    public BindController(Option<Input> option, @Nullable ControllerEntity controller) {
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
        Button button = track(Button.builder(message(), b -> openConsumerScreen())
                .bounds(0, 0, width, 20)
                .build());
        refresh();
        return button;
    }

    @Override
    public void refresh() {
        if (widget == null) return;
        widget.setMessage(message());
        updateCommon();
        // binding a button needs the controller the screen was opened for
        if (controller == null || controller.input().isEmpty()) widget.active = false;
    }

    private Component message() {
        MutableComponent name = option.name().copy();
        if (conflicting) name.withStyle(ChatFormatting.RED);

        Component value;
        if (awaitingControllerInput) {
            value = Component.translatable("controlify.gui.bind_input_awaiting").withStyle(ChatFormatting.ITALIC);
        } else {
            value = formatInput(controller, option.pendingValue());
        }
        return Component.empty().append(name).append(": ").append(value);
    }

    /** The glyphs for an input when the controller is known, otherwise its name. */
    public static Component formatInput(@Nullable ControllerEntity controller, Input input) {
        if (EmptyInput.equals(input)) return Component.literal("-").withStyle(ChatFormatting.GRAY);
        if (controller == null) return Inputs.getInputComponentAnd(input.getRelevantInputs());
        return Controlify.instance().inputFontMapper()
                .getComponentFromBind(controller.info().type().namespace(), input);
    }

    private void openConsumerScreen() {
        if (controller == null || controller.input().isEmpty() || widget == null) return;
        awaitingControllerInput = true;
        refresh();
        Minecraft.getInstance().setScreen(new BindConsumerScreen(
                this::getPressedBind,
                option,
                widget,
                () -> {
                    awaitingControllerInput = false;
                    refresh();
                },
                Minecraft.getInstance().screen
        ));
    }

    public Optional<Input> getPressedBind() {
        InputComponent input = controller.input().orElseThrow();
        ControllerStateView state = input.stateNow();
        ControllerStateView prevState = input.stateThen();

        for (ResourceLocation button : state.getButtons()) {
            if (state.isButtonDown(button) && !prevState.isButtonDown(button)) {
                return Optional.of(new ButtonInput(button));
            }
        }

        for (ResourceLocation axis : state.getAxes()) {
            if (state.getAxisState(axis) > 0.5f && prevState.getAxisState(axis) <= 0.5f) {
                return Optional.of(new AxisInput(axis));
            }
        }

        for (ResourceLocation hat : state.getHats()) {
            HatState hatState = state.getHatState(hat);
            if (hatState != HatState.CENTERED && prevState.getHatState(hat) == HatState.CENTERED) {
                return Optional.of(new HatInput(hat, hatState));
            }
        }

        return Optional.empty();
    }
}
