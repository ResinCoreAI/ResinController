// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(net.minecraft.client.gui.GuiTextField.class)
public interface GuiTextFieldAccessor {
    @Accessor("width") int resincontroller$width();
    @Accessor("height") int resincontroller$height();
}
