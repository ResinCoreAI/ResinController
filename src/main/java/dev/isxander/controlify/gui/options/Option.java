package dev.isxander.controlify.gui.options;

import net.minecraft.ChatFormatting;
import dev.isxander.controlify.gui.options.controller.StringControl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One setting. The screen edits a pending value; the setting itself only changes when the
 * screen is saved, so Cancel leaves the config untouched.
 */
public final class Option<T> implements OptionEntry {
    private final Component name;
    private final Function<T, OptionDescription> description;
    private final T defaultValue;
    private final Supplier<T> getter;
    private final Consumer<T> setter;
    private final List<BiConsumer<Option<T>, T>> listeners;
    private final List<OptionFlag> flags;
    private final List<Runnable> onApply;
    private final Control<T> control;
    private boolean available;
    private T pendingValue;

    private Option(Builder<T> builder) {
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description;
        this.defaultValue = builder.defaultValue;
        this.getter = Objects.requireNonNull(builder.getter, "binding");
        this.setter = builder.setter;
        this.listeners = List.copyOf(builder.listeners);
        this.flags = List.copyOf(builder.flags);
        this.onApply = List.copyOf(builder.onApply);
        this.available = builder.available;
        this.pendingValue = getter.get();
        this.control = Objects.requireNonNull(builder.controlFactory, "controller").apply(this);
    }

    public static <T> Builder<T> createBuilder() {
        return new Builder<>();
    }

    public Component name() {
        return name;
    }

    public OptionDescription description() {
        OptionDescription desc = description.apply(pendingValue);
        if (flags.contains(OptionFlag.GAME_RESTART)) {
            desc = desc.with(Component.translatableWithFallback("controlify.gui.restart_required", "Restart the game to apply this.").withStyle(ChatFormatting.GOLD));
        }
        return desc;
    }

    public Control<T> controller() {
        return control;
    }

    public T pendingValue() {
        return pendingValue;
    }

    public T defaultValue() {
        return defaultValue;
    }

    public boolean available() {
        return available;
    }

    public void setAvailable(boolean available) {
        if (this.available == available) return;
        this.available = available;
        control.refresh();
    }

    /** Sets the pending value, updates the widget and tells the listeners. */
    public void requestSet(T value) {
        if (Objects.equals(this.pendingValue, value)) {
            control.refresh();
            return;
        }
        this.pendingValue = value;
        control.refresh();
        for (BiConsumer<Option<T>, T> listener : listeners) {
            listener.accept(this, value);
        }
    }

    /** Drops the pending value and shows the stored one again (after something else changed the setting). */
    public void forgetPendingValue() {
        this.pendingValue = getter.get();
        control.refresh();
    }

    @Override
    public void requestSetDefault() {
        requestSet(defaultValue);
    }

    @Override
    public boolean applyValue() {
        if (setter == null || Objects.equals(pendingValue, getter.get())) return false;
        setter.accept(pendingValue);
        onApply.forEach(Runnable::run);
        return true;
    }

    @Override
    public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
        AbstractWidget widget = control.createWidget(screen, width);
        if (control instanceof StringControl) {
            // a text box can't show its name, so the name goes on a row above it
            StringWidget label = new StringWidget(width, 20, name, Minecraft.getInstance().font).alignLeft();
            label.active = false;
            return List.of(label, widget);
        }
        return List.of(widget);
    }

    public static final class Builder<T> {
        private Component name;
        private Function<T, OptionDescription> description = v -> OptionDescription.EMPTY;
        private T defaultValue;
        private Supplier<T> getter;
        private Consumer<T> setter;
        private Function<Option<T>, Control<T>> controlFactory;
        private boolean available = true;
        private final List<BiConsumer<Option<T>, T>> listeners = new ArrayList<>();
        private final List<OptionFlag> flags = new ArrayList<>();
        private final List<Runnable> onApply = new ArrayList<>();

        public Builder<T> name(Component name) {
            this.name = name;
            return this;
        }

        public Builder<T> description(OptionDescription description) {
            this.description = v -> description;
            return this;
        }

        public Builder<T> description(Function<T, OptionDescription> description) {
            this.description = description;
            return this;
        }

        public Builder<T> binding(T defaultValue, Supplier<T> getter, Consumer<T> setter) {
            this.defaultValue = defaultValue;
            this.getter = getter;
            this.setter = setter;
            return this;
        }

        public Builder<T> controller(Function<Option<T>, ? extends ControlBuilder<T>> builder) {
            this.controlFactory = opt -> builder.apply(opt).build();
            return this;
        }

        public Builder<T> customController(Function<Option<T>, ? extends Control<T>> factory) {
            this.controlFactory = factory::apply;
            return this;
        }

        public Builder<T> available(boolean available) {
            this.available = available;
            return this;
        }

        public Builder<T> addListener(BiConsumer<Option<T>, T> listener) {
            this.listeners.add(listener);
            return this;
        }

        public Builder<T> listener(BiConsumer<Option<T>, T> listener) {
            return addListener(listener);
        }

        /** Runs after the screen wrote a changed value to the setting. */
        public Builder<T> onApply(Runnable action) {
            this.onApply.add(action);
            return this;
        }

        public Builder<T> flag(OptionFlag flag) {
            this.flags.add(flag);
            return this;
        }

        public Option<T> build() {
            return new Option<>(this);
        }
    }
}
