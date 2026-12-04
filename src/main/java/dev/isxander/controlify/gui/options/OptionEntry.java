package dev.isxander.controlify.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;

import java.util.List;

/** Anything that can sit in a settings page: an option, a button, a label or a list. */
public interface OptionEntry {
    /** Makes the widgets for this entry, one per row, each {@code width} wide. */
    List<AbstractWidget> createWidgets(ConfigScreen screen, int width);

    /** Applies the pending value to the setting. Returns true if something changed. */
    default boolean applyValue() {
        return false;
    }

    /** Puts the default value back as the pending value. */
    default void requestSetDefault() {
    }
}
