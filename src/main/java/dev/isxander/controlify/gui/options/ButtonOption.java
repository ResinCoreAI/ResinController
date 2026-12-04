package dev.isxander.controlify.gui.options;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/** A row that runs an action when pressed. */
public final class ButtonOption implements OptionEntry {
    private final Component name;
    private final OptionDescription description;
    private final BiConsumer<ConfigScreen, ButtonOption> action;
    private final boolean available;

    private ButtonOption(Builder builder) {
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description;
        this.action = Objects.requireNonNull(builder.action, "action");
        this.available = builder.available;
    }

    public static Builder createBuilder() {
        return new Builder();
    }

    @Override
    public List<AbstractWidget> createWidgets(ConfigScreen screen, int width) {
        Button button = Button.builder(name, b -> action.accept(screen, this))
                .bounds(0, 0, width, 20)
                .build();
        Component tooltip = description.asTooltip();
        if (tooltip != null) button.setTooltip(Tooltip.create(tooltip));
        button.active = available;
        return List.of(button);
    }

    public static final class Builder {
        private Component name;
        private OptionDescription description = OptionDescription.EMPTY;
        private BiConsumer<ConfigScreen, ButtonOption> action;
        private boolean available = true;

        public Builder name(Component name) {
            this.name = name;
            return this;
        }

        public Builder description(OptionDescription description) {
            this.description = description;
            return this;
        }

        public Builder action(BiConsumer<ConfigScreen, ButtonOption> action) {
            this.action = action;
            return this;
        }

        public Builder available(boolean available) {
            this.available = available;
            return this;
        }

        public ButtonOption build() {
            return new ButtonOption(this);
        }
    }
}
