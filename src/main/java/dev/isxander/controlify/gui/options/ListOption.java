package dev.isxander.controlify.gui.options;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A list of text values, edited in one box as a comma separated list (put it in a group for its title). */
public final class ListOption implements OptionEntry {
    private final Component name;
    private final OptionDescription description;
    private final List<String> defaultValue;
    private final Supplier<List<String>> getter;
    private final Consumer<List<String>> setter;
    private List<String> pendingValue;
    private EditBox box;

    private ListOption(Builder builder) {
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description;
        this.defaultValue = builder.defaultValue;
        this.getter = builder.getter;
        this.setter = builder.setter;
        this.pendingValue = new ArrayList<>(getter.get());
    }

    public static Builder createBuilder() {
        return new Builder();
    }

    public List<String> pendingValue() {
        return pendingValue;
    }

    /** Adds a value to the list, unless it is already there. */
    public void addEntry(String value) {
        if (pendingValue.contains(value)) return;
        pendingValue = new ArrayList<>(pendingValue);
        pendingValue.add(value);
        if (box != null) box.setValue(String.join(", ", pendingValue));
    }

    @Override
    public void requestSetDefault() {
        pendingValue = new ArrayList<>(defaultValue);
        if (box != null) box.setValue(String.join(", ", pendingValue));
    }

    @Override
    public boolean applyValue() {
        if (pendingValue.equals(getter.get())) return false;
        setter.accept(new ArrayList<>(pendingValue));
        return true;
    }

    @Override
    public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
        var font = Minecraft.getInstance().font;
        box = new EditBox(font, 0, 0, width, 20, name);
        box.setHint(Component.translatableWithFallback("controlify.gui.list_option.hint", "Comma separated, e.g. play.example.com, 192.168.1.5"));
        box.setMaxLength(4096);
        box.setValue(String.join(", ", pendingValue));
        box.setResponder(text -> pendingValue = parse(text));
        Component tooltip = description.asTooltip();
        if (tooltip != null) box.setTooltip(Tooltip.create(tooltip));
        return List.of(box);
    }

    private static List<String> parse(String text) {
        return new ArrayList<>(Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList());
    }

    public static final class Builder {
        private Component name;
        private OptionDescription description = OptionDescription.EMPTY;
        private List<String> defaultValue = List.of();
        private Supplier<List<String>> getter;
        private Consumer<List<String>> setter;

        public Builder name(Component name) {
            this.name = name;
            return this;
        }

        public Builder description(OptionDescription description) {
            this.description = description;
            return this;
        }

        public Builder binding(List<String> defaultValue, Supplier<List<String>> getter, Consumer<List<String>> setter) {
            this.defaultValue = defaultValue;
            this.getter = getter;
            this.setter = setter;
            return this;
        }

        public ListOption build() {
            return new ListOption(this);
        }
    }
}
