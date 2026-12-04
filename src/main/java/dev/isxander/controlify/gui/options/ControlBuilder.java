package dev.isxander.controlify.gui.options;

@FunctionalInterface
public interface ControlBuilder<T> {
    Control<T> build();
}
