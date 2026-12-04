/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options.controller;

import dev.isxander.controlify.impl.gui.options.Control;
import dev.isxander.controlify.impl.gui.options.ControlBuilder;
import dev.isxander.controlify.impl.gui.options.Option;
import dev.isxander.controlify.impl.gui.options.ValueFormatter;
import net.minecraft.network.chat.Component;

public final class IntegerSliderControllerBuilder implements ControlBuilder<Integer> {
	private final Option<Integer> option;
	private int min = 0, max = 10, step = 1;
	private ValueFormatter<Integer> formatter = v -> Component.literal(String.valueOf(v));

	private IntegerSliderControllerBuilder(Option<Integer> option) {
		this.option = option;
	}

	public static IntegerSliderControllerBuilder create(Option<Integer> option) {
		return new IntegerSliderControllerBuilder(option);
	}

	public IntegerSliderControllerBuilder range(int min, int max) {
		this.min = min;
		this.max = max;
		return this;
	}

	public IntegerSliderControllerBuilder step(int step) {
		this.step = step;
		return this;
	}

	public IntegerSliderControllerBuilder formatValue(ValueFormatter<Integer> formatter) {
		this.formatter = formatter;
		return this;
	}

	@Override
	public Control<Integer> build() {
		return new SliderControl<>(option, min, max, Math.max(1, step), d -> (int) Math.round(d), formatter);
	}
}
