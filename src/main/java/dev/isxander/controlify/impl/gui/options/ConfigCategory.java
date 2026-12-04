/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One page (tab) of a settings screen: loose entries first, then groups.
 */
public record ConfigCategory(Component name, List<OptionEntry> options, List<OptionGroup> groups) {
	public static Builder createBuilder() {
		return new Builder();
	}

	public List<OptionEntry> allEntries() {
		List<OptionEntry> all = new ArrayList<>(options);
		for (OptionGroup group : groups) all.addAll(group.options());
		return all;
	}

	public static final class Builder {
		private Component name;
		private final List<OptionEntry> options = new ArrayList<>();
		private final List<OptionGroup> groups = new ArrayList<>();

		public Builder name(Component name) {
			this.name = name;
			return this;
		}

		public Builder option(OptionEntry option) {
			this.options.add(option);
			return this;
		}

		public Builder optionIf(boolean condition, OptionEntry option) {
			if (condition) this.options.add(option);
			return this;
		}

		public Builder group(OptionGroup group) {
			this.groups.add(group);
			return this;
		}

		public Builder groups(java.util.Collection<OptionGroup> groups) {
			this.groups.addAll(groups);
			return this;
		}

		public ConfigCategory build() {
			return new ConfigCategory(Objects.requireNonNull(name, "name"), List.copyOf(options), List.copyOf(groups));
		}
	}
}
