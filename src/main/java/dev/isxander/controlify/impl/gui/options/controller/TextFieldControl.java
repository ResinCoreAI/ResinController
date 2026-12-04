/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options.controller;

import dev.isxander.controlify.impl.gui.options.ConfigScreen;
import dev.isxander.controlify.impl.gui.options.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** The option's name and a vanilla text box side by side. Text that doesn't parse leaves the value as it was. */
public class TextFieldControl<T> extends WidgetControl<T, EditBox> {
	private final Function<String, T> parse;
	private final Function<T, String> format;
	private StringWidget label;
	private boolean typing;

	public TextFieldControl(Option<T> option, Function<String, T> parse, Function<T, String> format) {
		super(option);
		this.parse = parse;
		this.format = format;
	}

	@Override
	public boolean oneRow() {
		return true;
	}

	@Override
	public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
		Font font = Minecraft.getInstance().font;
		int half = (width - 10) / 2;
		label = new StringWidget(half, 20, option.name(), font);
		label.setMaxWidth(half, StringWidget.TextOverflow.CLAMPED);
		EditBox box = createWidget(screen, half);
		return List.of(label, box);
	}

	@Override
	public EditBox createWidget(ConfigScreen screen, int width) {
		EditBox box = new EditBox(Minecraft.getInstance().font, 0, 0, width, 20, option.name());
		box.setMaxLength(256);
		box.setValue(format.apply(option.pendingValue()));
		box.setResponder(text -> {
			T value = parse.apply(text);
			if (value == null) return;
			typing = true;
			try {
				option.requestSet(value);
			} finally {
				typing = false;
			}
		});
		return track(box);
	}

	@Override
	public void refresh() {
		if (widget == null) return;
		String text = format.apply(option.pendingValue());
		// while typing, keep what is typed (such as "0" turned into "07")
		if (!typing && !Objects.equals(parse.apply(widget.getValue()), option.pendingValue())) {
			widget.setValue(text);
		}
		updateCommon();
	}

	@Override
	protected void updateCommon() {
		super.updateCommon();
		if (label != null) {
			Component tooltip = option.description().asTooltip();
			label.setTooltip(tooltip == null ? null : Tooltip.create(tooltip));
		}
	}
}
