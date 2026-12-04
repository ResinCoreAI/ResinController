package dev.isxander.controlify.gui.options;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/** The text shown in an option's tooltip. Empty lines are skipped. */
public final class OptionDescription {
    public static final OptionDescription EMPTY = new OptionDescription(List.of());

    private final List<Component> lines;

    private OptionDescription(List<Component> lines) {
        this.lines = lines;
    }

    public static OptionDescription of(Component... text) {
        Builder builder = createBuilder();
        for (Component line : text) builder.text(line);
        return builder.build();
    }

    public static Builder createBuilder() {
        return new Builder();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** All lines joined with blank lines between them, or null when there is no text. */
    public Component asTooltip() {
        if (lines.isEmpty()) return null;
        MutableComponent out = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) out.append("\n\n");
            out.append(lines.get(i));
        }
        return out;
    }

    public OptionDescription with(Component extra) {
        List<Component> copy = new ArrayList<>(lines);
        if (!extra.getString().isEmpty()) copy.add(extra);
        return new OptionDescription(List.copyOf(copy));
    }

    public static final class Builder {
        private final List<Component> lines = new ArrayList<>();

        public Builder text(Component... text) {
            for (Component line : text) {
                if (line != null && !line.getString().isEmpty()) lines.add(line);
            }
            return this;
        }

        public OptionDescription build() {
            return new OptionDescription(List.copyOf(lines));
        }
    }
}
