/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;

import java.util.List;

/** Anything that can sit in a settings page: an option, a button, a label or a list. */
public interface OptionEntry {
	/** Makes the widgets for this entry, one per row, each {@code width} wide. */
	List<AbstractWidget> createWidgets(ConfigScreen screen, int width);

	/** Whether the widgets share one row, two half-width widgets side by side. */
	default boolean oneRow() {
		return false;
	}

	/** Applies the pending value to the setting. Returns true if something changed. */
	default boolean applyValue() {
		return false;
	}

	/** Puts the default value back as the pending value. */
	default void requestSetDefault() {
	}
}
