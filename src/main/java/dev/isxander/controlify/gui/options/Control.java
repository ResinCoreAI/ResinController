package dev.isxander.controlify.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;

/** Draws one option as a vanilla widget and keeps that widget in step with the option. */
public interface Control<T> {
    Option<T> option();

    AbstractWidget createWidget(ConfigScreen screen, int width);

    /** Called when the option's pending value or availability changed from somewhere else. */
    void refresh();
}
