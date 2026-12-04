/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options.controller;

import dev.isxander.controlify.impl.gui.options.ConfigScreen;
import dev.isxander.controlify.impl.gui.options.Option;
import dev.isxander.controlify.impl.gui.options.ValueFormatter;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

/** A vanilla button showing "Name: Value" that moves to the next value when pressed. */
public class CyclingControl<T> extends WidgetControl<T, Button> {
	private final List<T> values;
	private final ValueFormatter<T> formatter;

	public CyclingControl(Option<T> option, List<T> values, ValueFormatter<T> formatter) {
		super(option);
		this.values = values;
		this.formatter = formatter;
	}

	@Override
	public AbstractWidget createWidget(ConfigScreen screen, int width) {
		return track(Button.builder(message(), b -> cycle())
				.bounds(0, 0, width, 20)
				.build());
	}

	private void cycle() {
		int index = values.indexOf(option.pendingValue());
		option.requestSet(values.get((index + 1) % values.size()));
	}

	private Component message() {
		return CommonComponents.optionNameValue(option.name(), formatter.format(option.pendingValue()));
	}

	@Override
	public void refresh() {
		if (widget == null) return;
		widget.setMessage(message());
		updateCommon();
	}
}
