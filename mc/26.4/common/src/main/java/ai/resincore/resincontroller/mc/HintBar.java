// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

import java.util.ArrayList;
import java.util.List;

/** A pill of "glyph + what it does" hints in the bottom right corner of screens. */
final class HintBar {
    private static final int GLYPH = 12, PAD = 5, GAP = 10, HEIGHT = 18, MARGIN = 6;

    private final ResinControllerClient client;

    HintBar(ResinControllerClient client) {
        this.client = client;
    }

    void render(GuiGraphicsExtractor g, Screen screen) {
        if (client.keyboard.isOpen()) return;
        if (screen instanceof BindingsScreen && ((BindingsScreen) screen).listening()) return;
        List<Action> actions = new ArrayList<Action>();
        actions.add(Action.CLICK);
        // On a recipe of the recipe book, A places it and Y crafts all of it.
        boolean recipe = RecipeBooks.isRecipe(client.screens.focus());
        if (screen instanceof AbstractContainerScreen) {
            if (!recipe) actions.add(Action.RIGHT_CLICK);
            actions.add(Action.QUICK_MOVE);
            if (RecipeBooks.of(screen) != null) actions.add(Action.RECIPES);
        }
        if (screen instanceof CreativeModeInventoryScreen || screen instanceof ControllerSettingsScreen || hasTabs(screen)) actions.add(Action.TAB_NEXT);
        if (ScreenInput.focusedEditBox(screen) != null) actions.add(Action.KEYBOARD);
        if (screen.shouldCloseOnEsc()) actions.add(Action.BACK);

        Font font = client.mc.font;
        List<Button> buttons = new ArrayList<Button>();
        List<String> labels = new ArrayList<String>();
        int width = 0;
        for (Action a : actions) {
            Button b = client.config.bindings.get(a);
            if (b == null) continue;
            String key = a.id();
            if (recipe && a == Action.CLICK) key = "place_recipe";
            if (recipe && a == Action.QUICK_MOVE) key = "craft_all";
            String label = Text.tr("resincontroller.hint." + key).getString();
            buttons.add(b);
            labels.add(label);
            width += GLYPH + 3 + font.width(label) + GAP;
        }
        if (buttons.isEmpty()) return;
        width = width - GAP + PAD * 2;
        // Bottom right, unless a button is there: then top right.
        int x = screen.width - width - MARGIN, y = screen.height - HEIGHT - MARGIN;
        if (overlapsWidget(screen, x, y, width, HEIGHT)) y = MARGIN;
        Ui.panel(g, x, y, width, HEIGHT);
        int cx = x + PAD, gy = y + (HEIGHT - GLYPH) / 2;
        for (int i = 0; i < buttons.size(); i++) {
            client.glyphs.draw(g, buttons.get(i), cx, gy, GLYPH);
            cx += GLYPH + 3;
            g.text(font, labels.get(i), cx, y + (HEIGHT - 8) / 2 + 1, Theme.TEXT, false);
            cx += font.width(labels.get(i)) + GAP;
        }
    }

    private static boolean overlapsWidget(Screen screen, int x, int y, int w, int h) {
        for (Object e : screen.children()) {
            if (!(e instanceof AbstractWidget)) continue;
            AbstractWidget wd = (AbstractWidget) e;
            if (wd.isVisible() && wd.getX() < x + w && wd.getX() + wd.getWidth() > x && wd.getY() < y + h && wd.getY() + wd.getHeight() > y) return true;
        }
        return false;
    }

    private static boolean hasTabs(Screen screen) {
        for (Object e : screen.children()) if (e instanceof TabNavigationBar) return true;
        return false;
    }
}
