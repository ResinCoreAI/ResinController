/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/** A row that runs an action when pressed. */
public final class ButtonOption implements OptionEntry {
	private final Component name;
	private final Component text;
	private final OptionDescription description;
	private final BiConsumer<ConfigScreen, ButtonOption> action;
	private final boolean available;

	private ButtonOption(Builder builder) {
		this.name = Objects.requireNonNull(builder.name, "name");
		this.text = builder.text;
		this.description = builder.description;
		this.action = Objects.requireNonNull(builder.action, "action");
		this.available = builder.available;
	}

	public static Builder createBuilder() {
		return new Builder();
	}

	@Override
	public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
		Button button = Button.builder(text == null ? name : CommonComponents.optionNameValue(name, text), b -> action.accept(screen, this))
				.bounds(0, 0, width, 20)
				.build();
		Component tooltip = description.asTooltip();
		if (tooltip != null) button.setTooltip(Tooltip.create(tooltip));
		button.active = available;
		return List.of(button);
	}

	public static final class Builder {
		private Component name;
		private Component text;
		private OptionDescription description = OptionDescription.EMPTY;
		private BiConsumer<ConfigScreen, ButtonOption> action;
		private boolean available = true;

		public Builder name(Component name) {
			this.name = name;
			return this;
		}

		/** Text shown on the button after the name. */
		public Builder text(Component text) {
			this.text = text;
			return this;
		}

		public Builder description(OptionDescription description) {
			this.description = description;
			return this;
		}

		public Builder action(BiConsumer<ConfigScreen, ButtonOption> action) {
			this.action = action;
			return this;
		}

		public Builder available(boolean available) {
			this.available = available;
			return this;
		}

		public ButtonOption build() {
			return new ButtonOption(this);
		}
	}
}
