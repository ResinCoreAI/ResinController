package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.Control;
import dev.isxander.controlify.gui.options.ControlBuilder;
import dev.isxander.controlify.gui.options.Option;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** A text box. */
public final class StringControllerBuilder implements ControlBuilder<String> {
    private final Option<String> option;
    private @Nullable Component hint;

    private StringControllerBuilder(Option<String> option) {
        this.option = option;
    }

    public static StringControllerBuilder create(Option<String> option) {
        return new StringControllerBuilder(option);
    }

    /** Grey text shown while the box is empty. */
    public StringControllerBuilder hint(Component hint) {
        this.hint = hint;
        return this;
    }

    @Override
    public Control<String> build() {
        return new StringControl(option, hint);
    }
}
