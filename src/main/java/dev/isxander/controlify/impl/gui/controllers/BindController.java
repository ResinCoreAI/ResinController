/*
 * Copyright (C) 2026 isXander
 * This file is part of Controlify.
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */
package dev.isxander.controlify.impl.gui.controllers;

import com.mojang.blaze3d.platform.InputConstants;
import dev.isxander.controlify.api.action.ActionBinding;
import dev.isxander.controlify.api.action.Gesture;
import dev.isxander.controlify.api.screenop.*;
import dev.isxander.controlify.impl.Controlify;
import dev.isxander.controlify.impl.action.BindingConflicts;
import dev.isxander.controlify.impl.action.ControlifyActions;
import dev.isxander.controlify.impl.action.activator.ActivatorConfig;
import dev.isxander.controlify.impl.action.activator.LeafConfig;
import dev.isxander.controlify.impl.controller.ControllerImpl;
import dev.isxander.controlify.impl.controllermanager.ControllerType;
import dev.isxander.controlify.impl.gui.options.ConfigScreen;
import dev.isxander.controlify.impl.gui.options.Option;
import dev.isxander.controlify.impl.gui.options.OptionDescription;
import dev.isxander.controlify.impl.gui.options.controller.WidgetControl;
import dev.isxander.controlify.impl.gui.screen.BindConsumerScreen;
import dev.isxander.controlify.impl.utils.MinecraftUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/// Edits all of an action's bindings in one row: the action name, then a button per binding slot.
public class BindController extends WidgetControl<List<ActionBinding>, BindController.BindControllerElement> {
	public static final int SLOTS = 2;

	public final @Nullable ControllerImpl controller;
	private final ActivatorConfig<?> activator;
	/// The leaf a binding may override the gesture of, if the action allows it.
	private final Optional<LeafConfig> editableLeaf;
	private final BindingConflicts.@Nullable Kind[] slotConflicts = new BindingConflicts.Kind[SLOTS];
	private List<Component> bindingLines = List.of();

	public BindController(Option<List<ActionBinding>> option, @Nullable ControllerImpl controller, ActivatorConfig<?> activator) {
		super(option);
		this.controller = controller;
		this.activator = activator;
		this.editableLeaf = activator.editableLeaf();
	}

	/// @param slotConflicts the most severe conflict on each slot, or null for none
	/// @param bindingLines each binding and its conflicts, shown in the description
	public void setConflicts(BindingConflicts.@Nullable Kind[] slotConflicts, List<Component> bindingLines) {
		System.arraycopy(slotConflicts, 0, this.slotConflicts, 0, SLOTS);
		this.bindingLines = List.copyOf(bindingLines);
		this.updateCommon();
	}

	public List<Component> bindingLines() {
		return this.bindingLines;
	}

	public Optional<ActionBinding> slot(int slot) {
		List<ActionBinding> bindings = this.option.pendingValue();
		return slot < bindings.size() ? Optional.of(bindings.get(slot)) : Optional.empty();
	}

	/// Clearing a slot moves later bindings up, so filled slots always come first.
	public void setSlot(int slot, Optional<ActionBinding> binding) {
		List<ActionBinding> bindings = new ArrayList<>(this.option.pendingValue());
		if (slot < bindings.size()) {
			if (binding.isPresent()) {
				bindings.set(slot, binding.get());
			} else {
				bindings.remove(slot);
			}
		} else {
			binding.ifPresent(bindings::add);
		}
		this.option.requestSet(List.copyOf(bindings));
	}

	public boolean canEditGesture(int slot) {
		return this.editableLeaf.isPresent() && this.slot(slot).isPresent();
	}

	/// Steps through every gesture of the editable leaf's kind, starting from the one in effect.
	/// Choosing the leaf's own gesture stores no override.
	public void cycleGesture(int slot) {
		if (!this.canEditGesture(slot)) {
			return;
		}
		LeafConfig leaf = this.editableLeaf.get();
		Gesture defaultGesture = leaf.gesture().orElseThrow();
		List<Gesture> choices = Arrays.stream(Gesture.values())
				.filter(gesture -> gesture.kind() == defaultGesture.kind())
				// GUI press is tied to GUI navigation, which only GUI actions have.
				.filter(gesture -> gesture != Gesture.GUI_PRESS || gesture == defaultGesture)
				.toList();
		ActionBinding binding = this.slot(slot).orElseThrow();
		Gesture current = leaf.gestureFor(binding).orElse(defaultGesture);
		Gesture next = choices.get((choices.indexOf(current) + 1) % choices.size());
		this.setSlot(slot, Optional.of(binding.withGesture(next == defaultGesture ? null : next)));
	}

	private Identifier fontNamespace() {
		return this.controller == null ? ControllerType.DEFAULT.id() : this.controller.info().type().id();
	}

	private Component slotText(int slot) {
		return this.slot(slot)
				.map(binding -> Controlify.instance().inputFontMapper().getComponentFromBinding(fontNamespace(), binding, this.activator.displayGesture(binding)))
				.orElseGet(() -> Component.literal("-").withStyle(ChatFormatting.DARK_GRAY));
	}

	@Override
	public AbstractWidget createWidget(ConfigScreen screen, int width) {
		return this.track(new BindControllerElement(this, width));
	}

	@Override
	public void refresh() {
		this.updateCommon();
	}

	/// The tooltip is the action's description, then the defaults if they were changed, then each binding and its conflicts.
	@Override
	protected void updateCommon() {
		if (this.widget == null) {
			return;
		}
		this.widget.active = this.option.available();
		List<Component> info = new ArrayList<>();
		List<ActionBinding> defaults = this.option.defaultValue();
		if (!this.option.pendingValue().equals(defaults)) {
			var fontMapper = Controlify.instance().inputFontMapper();
			Component shown = defaults.isEmpty()
					? fontMapper.getComponentFromInput(fontNamespace(), null)
					: ComponentUtils.formatList(defaults, Component.literal(", "),
							binding -> fontMapper.getComponentFromBinding(fontNamespace(), binding, this.activator.displayGesture(binding)));
			info.add(Component.translatable("controlify.gui.bind.default_bound_to", shown));
		}
		info.addAll(this.bindingLines);
		OptionDescription description = this.option.description();
		if (!info.isEmpty()) {
			MutableComponent joined = Component.empty();
			for (int i = 0; i < info.size(); i++) {
				if (i > 0) {
					joined.append("\n");
				}
				joined.append(info.get(i));
			}
			description = description.with(joined);
		}
		Component tooltip = description.asTooltip();
		this.widget.setTooltip(tooltip == null ? null : Tooltip.create(tooltip));
	}

	/// The row: the action name, then a button per binding slot.
	public static class BindControllerElement extends AbstractWidget implements ElementBehaviour {
		private static final int SLOT_GAP = 2;
		private static final int INACTIVE_COLOUR = 0xFFA0A0A0;
		private static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
				Identifier.withDefaultNamespace("widget/button"),
				Identifier.withDefaultNamespace("widget/button_disabled"),
				Identifier.withDefaultNamespace("widget/button_highlighted")
		);

		private final BindController control;
		public boolean awaitingControllerInput = false;
		private final Component awaitingText = Component.translatable("controlify.gui.bind_input_awaiting").withStyle(ChatFormatting.ITALIC);
		/// The slot keyboard and controller input act on. The mouse acts on whichever slot it is over.
		private int selectedSlot = 0;

		public BindControllerElement(BindController control, int width) {
			super(0, 0, width, 20, control.option().name());
			this.control = control;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
			Font font = Minecraft.getInstance().font;
			int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
			int textColour = this.active ? -1 : INACTIVE_COLOUR;

			// Unlike other options, the name sits outside any button so each slot reads as its own button.
			Component name = control.option().name();
			if (control.option().changed()) {
				name = name.copy().withStyle(ChatFormatting.ITALIC);
			}
			graphics.text(font, shorten(font, name, slotX(0) - getX() - 8), getX() + 4, textY, textColour, true);

			for (int slot = 0; slot < SLOTS; slot++) {
				int x1 = slotX(slot);
				boolean highlighted = isOverSlot(slot, mouseX, mouseY) || isFocused() && slot == selectedSlot;
				// The button sprite is greyscale, so tinting it marks conflicts without touching the glyphs,
				// which always render in their own colours.
				graphics.blitSprite(
						RenderPipelines.GUI_TEXTURED,
						BUTTON_SPRITES.get(this.active, highlighted && this.active),
						x1, getY(),
						slotWidth(), getHeight(),
						slotTint(slot)
				);

				Component text = awaitingControllerInput && slot == selectedSlot ? awaitingText : control.slotText(slot);
				Component shortened = shorten(font, text, slotWidth() - 4);
				int textX = x1 + (slotWidth() - font.width(shortened)) / 2;
				graphics.text(font, shortened, textX, textY, textColour, true);
			}
		}

		private static Component shorten(Font font, Component text, int maxWidth) {
			if (font.width(text) <= maxWidth) {
				return text;
			}
			String cut = font.plainSubstrByWidth(text.getString(), Math.max(0, maxWidth - font.width("...")));
			return Component.literal(cut + "...").setStyle(text.getStyle());
		}

		private int slotWidth() {
			return Math.min(100, (getWidth() / 2 - SLOT_GAP) / SLOTS);
		}

		private int slotX(int slot) {
			int firstX = getRight() - SLOTS * slotWidth() - (SLOTS - 1) * SLOT_GAP;
			return firstX + slot * (slotWidth() + SLOT_GAP);
		}

		private boolean isOverSlot(int slot, double mouseX, double mouseY) {
			int x1 = slotX(slot);
			return mouseX >= x1 && mouseX < x1 + slotWidth()
					&& mouseY >= getY() && mouseY < getBottom();
		}

		private int slotTint(int slot) {
			BindingConflicts.Kind conflict = control.slotConflicts[slot];
			if (conflict == null || !this.active) {
				return -1;
			}
			return switch (conflict) {
				case CONFLICT -> 0xFFFF6060;
				case MODIFIER_LEAK -> 0xFFFFB040;
				case REDUNDANT, SHADOWED -> 0xFFA0A0A0;
			};
		}

		/// The area the bind capture screen leaves undimmed: the slot being rebound.
		public ScreenRectangle awaitingSlotDimension() {
			return new ScreenRectangle(slotX(selectedSlot), getY(), slotWidth(), getHeight());
		}

		@Override
		public boolean keyPressed(KeyEvent keyEvent) {
			if (!isFocused()) {
				return false;
			}
			switch (keyEvent.key()) {
				case InputConstants.KEY_RETURN -> openConsumerScreen(selectedSlot);
				// Past either end, let focus move on, such as to the reset button.
				case InputConstants.KEY_LEFT -> {
					return moveSlot(-1);
				}
				case InputConstants.KEY_RIGHT -> {
					return moveSlot(1);
				}
				default -> {
					return false;
				}
			}
			return true;
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleClick) {
			if (!this.active || !this.visible) {
				return false;
			}
			for (int slot = 0; slot < SLOTS; slot++) {
				if (isOverSlot(slot, mouseButtonEvent.x(), mouseButtonEvent.y())) {
					selectedSlot = slot;
					playDownSound(Minecraft.getInstance().getSoundManager());
					if (mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
						control.cycleGesture(slot);
					} else {
						openConsumerScreen(slot);
					}
					return true;
				}
			}
			return false;
		}

		private void openConsumerScreen(int slot) {
			selectedSlot = slot;
			awaitingControllerInput = true;
			MinecraftUtil.setScreen(new BindConsumerScreen(
					control.controller != null ? control.controller : Controlify.instance().getCurrentController().orElse(null),
					control.slot(slot),
					binding -> control.setSlot(slot, binding),
					this,
					MinecraftUtil.getScreen(),
					control.activator.leaves().stream().noneMatch(leaf -> leaf.kind() == LeafConfig.Kind.CONTINUOUS)
			));
		}

		@Override
		public void handleNavigation(@NonNull ScreenContext<?> screen, dev.isxander.controlify.api.controller.@NonNull Controller controller, @NonNull Runnable next) {
			// Horizontal navigation moves between slots; the option list only scrolls vertically.
			// Past either end, the pulse is left for the screen to move focus on, such as to the reset button.
			if (controller == control.controller && isFocused()) {
				if (selectedSlot > 0 && ControlifyActions.GUI_NAVI_LEFT.on(controller).pulse().consumeAllPulses()) {
					moveSlot(-1);
					return;
				}
				if (selectedSlot < SLOTS - 1 && ControlifyActions.GUI_NAVI_RIGHT.on(controller).pulse().consumeAllPulses()) {
					moveSlot(1);
					return;
				}
			}
			next.run();
		}

		@Override
		public void handleInteraction(@NonNull ScreenContext<?> screen, dev.isxander.controlify.api.controller.@NonNull Controller controller, @NonNull Runnable next) {
			if (controller != control.controller) {
				next.run();
				return;
			}

			if (ControlifyActions.GUI_PRESS.on(controller).pulse().consumeAllPulses()) {
				openConsumerScreen(selectedSlot);
				return;
			}
			if (control.canEditGesture(selectedSlot) && ControlifyActions.GUI_ABSTRACT_ACTION_2.on(controller).pulse().consumeAllPulses()) {
				control.cycleGesture(selectedSlot);
				return;
			}

			next.run();
		}

		/// @return whether the selection moved; false at either end
		private boolean moveSlot(int direction) {
			int target = selectedSlot + direction;
			if (target < 0 || target >= SLOTS) {
				return false;
			}
			selectedSlot = target;
			return true;
		}

		@Override
		public void setFocused(boolean focused) {
			super.setFocused(focused);
			// Each row starts on its first slot. Rebinding takes focus away briefly, so keep the slot then.
			if (!focused && !awaitingControllerInput) {
				selectedSlot = 0;
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			output.add(NarratedElementType.TITLE, createNarrationMessage());
		}
	}
}
