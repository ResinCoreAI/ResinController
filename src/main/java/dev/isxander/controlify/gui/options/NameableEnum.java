package dev.isxander.controlify.gui.options;

import net.minecraft.network.chat.Component;

/** An enum that knows how to show its values in the settings screen. */
public interface NameableEnum {
    Component getDisplayName();
}
