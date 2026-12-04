/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.network.chat.Component;

@FunctionalInterface
public interface ValueFormatter<T> {
	Component format(T value);
}
