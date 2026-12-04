package dev.isxander.controlify.gui.options.controller;

import dev.isxander.controlify.gui.options.ConfigScreen;
import dev.isxander.controlify.gui.options.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/** A vanilla text box; the option's name is drawn on the row above it. */
public class StringControl extends WidgetControl<String, EditBox> {
    private final @Nullable Component hint;
    private boolean updating;

    public StringControl(Option<String> option, @Nullable Component hint) {
        super(option);
        this.hint = hint;
    }

    @Override
    public AbstractWidget createWidget(ConfigScreen screen, int width) {
        EditBox box = new EditBox(Minecraft.getInstance().font, 0, 0, width, 20, option.name());
        box.setMaxLength(4096);
        box.setValue(option.pendingValue() == null ? "" : option.pendingValue());
        if (hint != null) box.setHint(hint);
        box.setResponder(text -> {
            if (!updating) option.requestSet(text);
        });
        return track(box);
    }

    @Override
    public void refresh() {
        if (widget == null) return;
        String value = option.pendingValue() == null ? "" : option.pendingValue();
        if (!Objects.equals(widget.getValue(), value)) {
            updating = true;
            widget.setValue(value);
            updating = false;
        }
        updateCommon();
        widget.setEditable(option.available());
    }
}
