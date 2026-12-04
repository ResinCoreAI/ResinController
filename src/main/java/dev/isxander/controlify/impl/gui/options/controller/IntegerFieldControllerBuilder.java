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

/** A text box for a whole number, with optional limits. */
public final class IntegerFieldControllerBuilder implements ControlBuilder<Integer> {
	private final Option<Integer> option;
	private int min = Integer.MIN_VALUE, max = Integer.MAX_VALUE;

	private IntegerFieldControllerBuilder(Option<Integer> option) {
		this.option = option;
	}

	public static IntegerFieldControllerBuilder create(Option<Integer> option) {
		return new IntegerFieldControllerBuilder(option);
	}

	public IntegerFieldControllerBuilder min(int min) {
		this.min = min;
		return this;
	}

	public IntegerFieldControllerBuilder max(int max) {
		this.max = max;
		return this;
	}

	@Override
	public Control<Integer> build() {
		return new TextFieldControl<>(option, text -> {
			try {
				int value = Integer.parseInt(text.trim());
				return value < min || value > max ? null : value;
			} catch (NumberFormatException e) {
				return null;
			}
		}, String::valueOf);
	}
}
