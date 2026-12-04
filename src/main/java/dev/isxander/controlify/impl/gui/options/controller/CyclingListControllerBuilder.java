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

import java.util.List;

public final class CyclingListControllerBuilder<T> implements ControlBuilder<T> {
	private final Option<T> option;
	private List<T> values = List.of();
	private ValueFormatter<T> formatter = v -> Component.literal(String.valueOf(v));

	private CyclingListControllerBuilder(Option<T> option) {
		this.option = option;
	}

	public static <T> CyclingListControllerBuilder<T> create(Option<T> option) {
		return new CyclingListControllerBuilder<>(option);
	}

	@SafeVarargs
	public final CyclingListControllerBuilder<T> values(T... values) {
		this.values = List.of(values);
		return this;
	}

	public CyclingListControllerBuilder<T> values(List<T> values) {
		this.values = List.copyOf(values);
		return this;
	}

	public CyclingListControllerBuilder<T> formatValue(ValueFormatter<T> formatter) {
		this.formatter = formatter;
		return this;
	}

	@Override
	public Control<T> build() {
		return new CyclingControl<>(option, values, formatter);
	}
}
