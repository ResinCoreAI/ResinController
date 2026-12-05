// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.input.Button;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** A row of "glyph + what it does" hints in the bottom right corner of screens. */
final class HintBar {
    private static final int GLYPH = 11, GAP = 8;

    private final ResinControllerClient client;

    HintBar(ResinControllerClient client) {
        this.client = client;
    }

    void render(GuiGraphics g, Screen screen) {
        if (client.keyboard.isOpen()) return;
        List<Action> actions = new ArrayList<Action>();
        actions.add(Action.CLICK);
        if (screen instanceof AbstractContainerScreen) {
            actions.add(Action.RIGHT_CLICK);
            actions.add(Action.QUICK_MOVE);
        }
        if (screen instanceof CreativeModeInventoryScreen || hasTabs(screen)) actions.add(Action.TAB_NEXT);
        if (ScreenInput.focusedEditBox(screen) != null) actions.add(Action.KEYBOARD);
        if (screen.shouldCloseOnEsc()) actions.add(Action.BACK);
        if (screen instanceof BindingsScreen && ((BindingsScreen) screen).listening()) return;

        Font font = client.mc.font;
        List<Button> buttons = new ArrayList<Button>();
        List<String> labels = new ArrayList<String>();
        int width = 0;
        for (Action a : actions) {
            Button b = client.config.bindings.get(a);
            if (b == null) continue;
            String label = Text.tr("resincontroller.hint." + a.id()).getString();
            buttons.add(b);
            labels.add(label);
            width += GLYPH + 2 + font.width(label) + GAP;
        }
        if (buttons.isEmpty()) return;
        width -= GAP;
        int x = screen.width - width - 6, y = screen.height - GLYPH - 5;
        g.fill(x - 4, y - 2, x + width + 4, y + GLYPH + 2, 0x90000000);
        for (int i = 0; i < buttons.size(); i++) {
            client.glyphs.draw(g, buttons.get(i), x, y, GLYPH);
            x += GLYPH + 2;
            g.drawString(font, labels.get(i), x, y + 2, 0xFFE8E8E8, false);
            x += font.width(labels.get(i)) + GAP;
        }
    }

    private static boolean hasTabs(Screen screen) {
        for (Object e : screen.children()) if (e instanceof TabNavigationBar) return true;
        return false;
    }
}
