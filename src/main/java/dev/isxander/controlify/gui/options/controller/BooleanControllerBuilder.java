package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.Control;
import dev.isxander.controlify.gui.options.ControlBuilder;
import dev.isxander.controlify.gui.options.Option;
import dev.isxander.controlify.gui.options.ValueFormatter;
import net.minecraft.network.chat.CommonComponents;

import java.util.List;

public class BooleanControllerBuilder implements ControlBuilder<Boolean> {
    private final Option<Boolean> option;
    private ValueFormatter<Boolean> formatter = CommonComponents::optionStatus;

    protected BooleanControllerBuilder(Option<Boolean> option) {
        this.option = option;
    }

    public static BooleanControllerBuilder create(Option<Boolean> option) {
        return new BooleanControllerBuilder(option);
    }

    public BooleanControllerBuilder onOffFormatter() {
        this.formatter = CommonComponents::optionStatus;
        return this;
    }

    public BooleanControllerBuilder yesNoFormatter() {
        this.formatter = v -> v ? CommonComponents.GUI_YES : CommonComponents.GUI_NO;
        return this;
    }

    public BooleanControllerBuilder formatValue(ValueFormatter<Boolean> formatter) {
        this.formatter = formatter;
        return this;
    }

    /** Kept for source compatibility: vanilla buttons have no coloured values. */
    public BooleanControllerBuilder coloured(boolean coloured) {
        return this;
    }

    @Override
    public Control<Boolean> build() {
        return new CyclingControl<>(option, List.of(false, true), formatter);
    }
}
