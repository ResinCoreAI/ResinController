// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(net.minecraft.client.settings.KeyBinding.class)
public interface KeyBindingAccessor {
    @Accessor("pressed") void resincontroller$setPressed(boolean v);
    @Accessor("pressTime") int resincontroller$pressTime();
    @Accessor("pressTime") void resincontroller$setPressTime(int v);
}
