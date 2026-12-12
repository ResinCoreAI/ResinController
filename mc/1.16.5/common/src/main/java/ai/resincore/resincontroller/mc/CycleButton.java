// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * A button that steps through a list of values and shows "Name: Value", for settings. Minecraft has its own from 1.17;
 * 1.16.5 doesn't, so this one keeps the same builder calls (onOffBuilder, builder, withValues, withInitialValue,
 * create) for the settings screens. Shift-click steps backwards, like the game's.
 */
public final class CycleButton<T> extends AbstractButton {
    /** Called with the button and its new value after each step. */
    public interface OnValueChange<T> {
        void onValueChange(CycleButton<T> button, T value);
    }

    private final Component caption;
    private final List<T> values;
    private final Function<T, Component> describe;
    private final OnValueChange<T> onChange;
    private int index;

    private CycleButton(int x, int y, int w, int h, Component caption, List<T> values, int index,
                        Function<T, Component> describe, OnValueChange<T> onChange) {
        super(x, y, w, h, caption);
        this.caption = caption;
        this.values = values;
        this.index = index;
        this.describe = describe;
        this.onChange = onChange;
        updateMessage();
    }

    public T getValue() {
        return values.get(index);
    }

    @Override
    public void onPress() {
        index = Math.floorMod(index + (net.minecraft.client.gui.screens.Screen.hasShiftDown() ? -1 : 1), values.size());
        updateMessage();
        if (onChange != null) onChange.onValueChange(this, getValue());
    }

    private void updateMessage() {
        setMessage(new TranslatableComponent("options.generic_value", caption, describe.apply(getValue())));
    }

    public static Builder<Boolean> onOffBuilder(boolean initial) {
        return new Builder<Boolean>(v -> v ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF)
                .withValues(Boolean.TRUE, Boolean.FALSE).withInitialValue(initial);
    }

    public static <T> Builder<T> builder(Function<T, Component> describe) {
        return new Builder<T>(describe);
    }

    public static final class Builder<T> {
        private final Function<T, Component> describe;
        private List<T> values = new ArrayList<T>();
        private T initial;

        Builder(Function<T, Component> describe) {
            this.describe = describe;
        }

        @SafeVarargs
        public final Builder<T> withValues(T... values) {
            return withValues(Arrays.asList(values));
        }

        public Builder<T> withValues(Collection<T> values) {
            this.values = new ArrayList<T>(values);
            return this;
        }

        public Builder<T> withInitialValue(T value) {
            this.initial = value;
            return this;
        }

        public CycleButton<T> create(int x, int y, int w, int h, Component caption, OnValueChange<T> onChange) {
            int at = Math.max(0, values.indexOf(initial));
            return new CycleButton<T>(x, y, w, h, caption, values, at, describe, onChange);
        }
    }
}
