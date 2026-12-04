package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.Option;

/** A plain on/off option. */
public final class TickBoxControllerBuilder extends BooleanControllerBuilder {
    private TickBoxControllerBuilder(Option<Boolean> option) {
        super(option);
    }

    public static TickBoxControllerBuilder create(Option<Boolean> option) {
        return new TickBoxControllerBuilder(option);
    }
}
