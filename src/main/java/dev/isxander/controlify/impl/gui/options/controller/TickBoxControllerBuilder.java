/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options.controller;

import dev.isxander.controlify.impl.gui.options.Option;

/** A plain on/off option. */
public final class TickBoxControllerBuilder extends BooleanControllerBuilder {
	private TickBoxControllerBuilder(Option<Boolean> option) {
		super(option);
	}

	public static TickBoxControllerBuilder create(Option<Boolean> option) {
		return new TickBoxControllerBuilder(option);
	}
}
