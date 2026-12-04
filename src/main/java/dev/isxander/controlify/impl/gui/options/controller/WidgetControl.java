/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options.controller;

import dev.isxander.controlify.impl.gui.options.Control;
import dev.isxander.controlify.impl.gui.options.Option;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** Keeps track of the widget last made for an option so it can be updated later. */
public abstract class WidgetControl<T, W extends AbstractWidget> implements Control<T> {
	protected final Option<T> option;
	protected W widget;

	protected WidgetControl(Option<T> option) {
		this.option = option;
	}

	@Override
	public Option<T> option() {
		return option;
	}

	protected W track(W widget) {
		this.widget = widget;
		updateCommon();
		return widget;
	}

	protected void updateCommon() {
		if (widget == null) return;
		widget.active = option.available();
		Component tooltip = option.description().asTooltip();
		widget.setTooltip(tooltip == null ? null : Tooltip.create(tooltip));
	}
}
