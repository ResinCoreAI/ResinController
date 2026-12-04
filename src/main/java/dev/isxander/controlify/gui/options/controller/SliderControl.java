package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.ConfigScreen;
import dev.isxander.controlify.gui.options.Option;
import dev.isxander.controlify.gui.options.ValueFormatter;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.DoubleFunction;

/** A vanilla slider over a number range, snapped to a step. */
public class SliderControl<T extends Number> extends WidgetControl<T, AbstractSliderButton> {
    private final double min, max, step;
    private final DoubleFunction<T> fromDouble;
    private final ValueFormatter<T> formatter;
    private boolean applying;

    public SliderControl(Option<T> option, double min, double max, double step, DoubleFunction<T> fromDouble, ValueFormatter<T> formatter) {
        super(option);
        this.min = min;
        this.max = max;
        this.step = step;
        this.fromDouble = fromDouble;
        this.formatter = formatter;
    }

    private double toSlider(T value) {
        return max <= min ? 0 : Mth.clamp((value.doubleValue() - min) / (max - min), 0, 1);
    }

    private T fromSlider(double slider) {
        double raw = min + slider * (max - min);
        if (step > 0) raw = min + Math.round((raw - min) / step) * step;
        return fromDouble.apply(Mth.clamp(raw, min, max));
    }

    private Component message() {
        return CommonComponents.optionNameValue(option.name(), formatter.format(option.pendingValue()));
    }

    @Override
    public AbstractWidget createWidget(ConfigScreen screen, int width) {
        return track(new Slider(width));
    }

    @Override
    public void refresh() {
        if (widget == null) return;
        if (!applying) ((Slider) widget).sync();
        widget.setMessage(message());
        updateCommon();
    }

    private class Slider extends AbstractSliderButton {
        Slider(int width) {
            super(0, 0, width, 20, Component.empty(), toSlider(option.pendingValue()));
            updateMessage();
        }

        void sync() {
            this.value = toSlider(option.pendingValue());
        }

        @Override
        protected void updateMessage() {
            setMessage(message());
        }

        @Override
        protected void applyValue() {
            // the slider keeps its raw position so small key/controller steps add up to a full step
            applying = true;
            try {
                option.requestSet(fromSlider(this.value));
            } finally {
                applying = false;
            }
        }
    }
}
