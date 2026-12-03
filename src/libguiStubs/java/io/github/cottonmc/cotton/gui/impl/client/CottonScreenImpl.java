// Compile-only stand-in for LibGui (CottonMC, MIT), whose maven (server.bbkr.space) is gone. Only the members
// LibGuiCompat calls are declared; this source set is not packaged, the real LibGui is used at runtime.
package io.github.cottonmc.cotton.gui.impl.client;

import io.github.cottonmc.cotton.gui.GuiDescription;

public interface CottonScreenImpl {
    GuiDescription getDescription();
}
