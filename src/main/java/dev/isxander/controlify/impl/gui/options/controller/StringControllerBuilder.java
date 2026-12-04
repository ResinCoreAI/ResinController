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

/** A text box for a text option. */
public final class StringControllerBuilder implements ControlBuilder<String> {
	private final Option<String> option;

	private StringControllerBuilder(Option<String> option) {
		this.option = option;
	}

	public static StringControllerBuilder create(Option<String> option) {
		return new StringControllerBuilder(option);
	}

	@Override
	public Control<String> build() {
		return new TextFieldControl<>(option, text -> text, value -> value);
	}
}
