/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** A titled set of entries inside a page. */
public record OptionGroup(Component name, OptionDescription description, List<OptionEntry> options) {
	public static Builder createBuilder() {
		return new Builder();
	}

	public static final class Builder {
		private Component name;
		private OptionDescription description = OptionDescription.EMPTY;
		private final List<OptionEntry> options = new ArrayList<>();

		public Builder name(Component name) {
			this.name = name;
			return this;
		}

		public Builder description(OptionDescription description) {
			this.description = description;
			return this;
		}

		public Builder option(OptionEntry option) {
			this.options.add(option);
			return this;
		}

		/** Kept for the old builder calls: every group is shown open. */
		public Builder collapsed(boolean collapsed) {
			return this;
		}

		public Builder optionIf(boolean condition, OptionEntry option) {
			if (condition) this.options.add(option);
			return this;
		}

		public Builder options(Collection<? extends OptionEntry> options) {
			this.options.addAll(options);
			return this;
		}

		public OptionGroup build() {
			return new OptionGroup(Objects.requireNonNull(name, "name"), description, List.copyOf(options));
		}
	}
}
