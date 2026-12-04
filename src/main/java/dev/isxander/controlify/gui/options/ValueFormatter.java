package dev.isxander.controlify.gui.options;

import net.minecraft.network.chat.Component;

@FunctionalInterface
public interface ValueFormatter<T> {
    Component format(T value);
}
