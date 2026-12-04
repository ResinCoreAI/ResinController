/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;

import java.util.List;

/** Draws one option as a vanilla widget and keeps that widget in step with the option. */
public interface Control<T> {
	Option<T> option();

	AbstractWidget createWidget(ConfigScreen screen, int width);

	/** The widgets for the option's row. Most controls make one full-width widget. */
	default List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
		return List.of(createWidget(screen, width));
	}

	/** Whether {@link #createWidgets} returns two half-width widgets for one row. */
	default boolean oneRow() {
		return false;
	}

	/** Called when the option's pending value or availability changed from somewhere else. */
	void refresh();
}
