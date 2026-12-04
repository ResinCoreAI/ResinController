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

public final class FloatSliderControllerBuilder implements ControlBuilder<Float> {
	private final Option<Float> option;
	private float min = 0, max = 1, step = 0;
	private ValueFormatter<Float> formatter = v -> Component.literal(String.format("%.2f", v));

	private FloatSliderControllerBuilder(Option<Float> option) {
		this.option = option;
	}

	public static FloatSliderControllerBuilder create(Option<Float> option) {
		return new FloatSliderControllerBuilder(option);
	}

	public FloatSliderControllerBuilder range(float min, float max) {
		this.min = min;
		this.max = max;
		return this;
	}

	public FloatSliderControllerBuilder step(float step) {
		this.step = step;
		return this;
	}

	public FloatSliderControllerBuilder formatValue(ValueFormatter<Float> formatter) {
		this.formatter = formatter;
		return this;
	}

	@Override
	public Control<Float> build() {
		// round to 4 decimals so stepped values like 0.15 don't come out as 0.15000001
		return new SliderControl<>(option, min, max, step, d -> Math.round(d * 10000) / 10000f, formatter);
	}
}
