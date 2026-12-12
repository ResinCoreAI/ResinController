// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The mouse handler's own entry points, for the controller's cursor and clicks. */
@Mixin(MouseHandler.class)
public interface MouseHandlerInvoker {
    /** Since 26.3 a move carries SDL's relative motion too (only read while the mouse is grabbed). */
    @Invoker("onMove")
    void resincontroller$onMove(long window, double x, double y, double dx, double dy);

    @Invoker("onButton")
    void resincontroller$onButton(long window, MouseButtonInfo button, int action);

    /** Since 26.4 the window position has no public getter. */
    @Accessor("xpos")
    double resincontroller$xpos();

    @Accessor("ypos")
    double resincontroller$ypos();

    @Invoker("onScroll")
    void resincontroller$onScroll(long window, double xOffset, double yOffset);
}
