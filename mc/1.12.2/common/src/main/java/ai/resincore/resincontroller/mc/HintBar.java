// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;

import java.util.ArrayList;
import java.util.List;

/** A pill of "glyph + what it does" hints in the bottom right corner of screens. */
final class HintBar {
    private static final int GLYPH = 12, PAD = 5, GAP = 10, HEIGHT = 18, MARGIN = 6;

    private final ResinControllerClient client;

    HintBar(ResinControllerClient client) {
        this.client = client;
    }

    void render(GuiScreen screen) {
        if (client.keyboard.isOpen()) return;
        if (screen instanceof BindingsScreen && ((BindingsScreen) screen).listening()) return;
        List<Action> actions = new ArrayList<Action>();
        actions.add(Action.CLICK);
        if (screen instanceof GuiContainer) {
            actions.add(Action.RIGHT_CLICK);
            actions.add(Action.QUICK_MOVE);
        }
        if (screen instanceof GuiContainerCreative || screen instanceof ScreenInput.Paged) actions.add(Action.TAB_NEXT);
        if (ScreenInput.focusedField(screen) != null) actions.add(Action.KEYBOARD);
        actions.add(Action.BACK);

        List<Button> buttons = new ArrayList<Button>();
        List<String> labels = new ArrayList<String>();
        int width = 0;
        for (Action a : actions) {
            Button b = client.config.bindings.get(a);
            if (b == null) continue;
            String label = Text.tr("resincontroller.hint." + a.id());
            buttons.add(b);
            labels.add(label);
            width += GLYPH + 3 + Ui.width(label) + GAP;
        }
        if (buttons.isEmpty()) return;
        width = width - GAP + PAD * 2;
        int x = screen.width - width - MARGIN, y = screen.height - HEIGHT - MARGIN;
        if (overlapsButton(screen, x, y, width, HEIGHT)) y = MARGIN;
        Ui.panel(x, y, width, HEIGHT);
        int cx = x + PAD, gy = y + (HEIGHT - GLYPH) / 2;
        for (int i = 0; i < buttons.size(); i++) {
            client.glyphs.draw(buttons.get(i), cx, gy, GLYPH);
            cx += GLYPH + 3;
            Ui.text(labels.get(i), cx, y + (HEIGHT - 8) / 2 + 1, Theme.TEXT);
            cx += Ui.width(labels.get(i)) + GAP;
        }
    }

    private static boolean overlapsButton(GuiScreen screen, int x, int y, int w, int h) {
        for (GuiButton b : Access.get().buttons(screen)) {
            int bx = Versioned.x(b), by = Versioned.y(b);
            if (b.visible && bx < x + w && bx + Versioned.w(b) > x && by < y + h && by + Versioned.h(b) > y) return true;
        }
        return false;
    }
}
