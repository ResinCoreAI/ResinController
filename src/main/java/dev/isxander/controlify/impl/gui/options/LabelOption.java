/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.options;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;

/** A piece of text in a settings page, wrapped over as many rows as it needs. */
public final class LabelOption implements OptionEntry {
	private final Component text;

	private LabelOption(Component text) {
		this.text = text;
	}

	public static LabelOption create(Component text) {
		return new LabelOption(text);
	}

	@Override
	public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
		Font font = Minecraft.getInstance().font;
		Style style = text.getStyle();
		List<AbstractWidget> rows = new ArrayList<>();
		for (FormattedText line : font.getSplitter().splitLines(text, width, Style.EMPTY)) {
			StringWidget widget = new StringWidget(width, 20, Component.literal(line.getString()).withStyle(style), font);
			widget.active = false;
			rows.add(widget);
		}
		return rows;
	}
}
