package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.Control;
import dev.isxander.controlify.gui.options.ControlBuilder;
import dev.isxander.controlify.gui.options.NameableEnum;
import dev.isxander.controlify.gui.options.Option;
import dev.isxander.controlify.gui.options.ValueFormatter;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class EnumControllerBuilder<E extends Enum<E>> implements ControlBuilder<E> {
    private final Option<E> option;
    private Class<E> enumClass;
    private ValueFormatter<E> formatter;

    private EnumControllerBuilder(Option<E> option) {
        this.option = option;
    }

    public static <E extends Enum<E>> EnumControllerBuilder<E> create(Option<E> option) {
        return new EnumControllerBuilder<>(option);
    }

    public EnumControllerBuilder<E> enumClass(Class<E> enumClass) {
        this.enumClass = enumClass;
        return this;
    }

    public EnumControllerBuilder<E> formatValue(ValueFormatter<E> formatter) {
        this.formatter = formatter;
        return this;
    }

    /** Uses the enum's own name if it has one, otherwise "SOME_VALUE" becomes "Some Value". */
    public static <E extends Enum<E>> Component defaultName(E value) {
        if (value instanceof NameableEnum nameable) return nameable.getDisplayName();
        String[] words = value.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return Component.literal(out.toString());
    }

    @Override
    public Control<E> build() {
        Class<E> cls = enumClass != null ? enumClass : option.pendingValue().getDeclaringClass();
        List<E> values = Arrays.asList(cls.getEnumConstants());
        return new CyclingControl<>(option, values, formatter != null ? formatter : EnumControllerBuilder::defaultName);
    }
}
