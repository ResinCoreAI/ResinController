/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ConfigScreenBuilder {
	private Component title;
	private final List<ConfigCategory> categories = new ArrayList<>();
	private Runnable saveAction = () -> {};

	public static ConfigScreenBuilder create() {
		return new ConfigScreenBuilder();
	}

	public ConfigScreenBuilder title(Component title) {
		this.title = title;
		return this;
	}

	public ConfigScreenBuilder category(ConfigCategory category) {
		this.categories.add(category);
		return this;
	}

	public ConfigScreenBuilder save(Runnable saveAction) {
		this.saveAction = saveAction;
		return this;
	}

	public Screen generateScreen(Screen parent) {
		return new ConfigScreen(parent, Objects.requireNonNull(title, "title"), List.copyOf(categories), saveAction, 0);
	}
}
