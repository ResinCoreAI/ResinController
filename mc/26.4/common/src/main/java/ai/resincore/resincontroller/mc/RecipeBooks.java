// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.ui.Rect;
import ai.resincore.resincontroller.mc.mixin.AbstractRecipeBookScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.RecipeBookComponentAccessor;
import ai.resincore.resincontroller.mc.mixin.RecipeBookPageAccessor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Quick craft goes through the game's own recipe book (so it works on servers too): this finds the book of a crafting,
 * inventory or furnace screen and the parts of it the D-pad can jump to.
 */
final class RecipeBooks {
    private RecipeBooks() {}

    /** The screen's recipe book, or null when it has none. */
    static RecipeBookComponent<?> of(Screen screen) {
        return screen instanceof AbstractRecipeBookScreen ? ((AbstractRecipeBookScreenAccessor) screen).resincontroller$getRecipeBook() : null;
    }

    static boolean open(Screen screen) {
        RecipeBookComponent<?> book = of(screen);
        return book != null && book.isVisible();
    }

    /** The green book button that shows and hides the recipe book (the only image button these screens add). */
    static AbstractWidget toggleButton(Screen screen) {
        for (GuiEventListener e : screen.children()) {
            if (e instanceof ImageButton && ((ImageButton) e).isVisible()) return (AbstractWidget) e;
        }
        return null;
    }

    /** The "show craftable only" switch, or null while the book is closed. */
    static AbstractWidget filter(Screen screen) {
        RecipeBookComponent<?> book = of(screen);
        if (book == null || !book.isVisible()) return null;
        AbstractWidget w = ((RecipeBookComponentAccessor) book).resincontroller$getFilter();
        return w != null && w.isVisible() ? w : null;
    }

    static boolean filtering(Screen screen) {
        RecipeBookComponent<?> book = of(screen);
        if (book == null) return false;
        Boolean on = ((RecipeBookComponentAccessor) book).resincontroller$getFilter().getValue();
        return on != null && on;
    }

    static boolean isRecipe(Object focus) {
        return focus instanceof RecipeButton;
    }

    /** The open book's recipe buttons, tabs, page arrows and filter switch, for the D-pad. */
    static void targets(Screen screen, List<Rect> out) {
        RecipeBookComponent<?> book = of(screen);
        if (book == null || !book.isVisible()) return;
        RecipeBookComponentAccessor acc = (RecipeBookComponentAccessor) book;
        RecipeBookPage page = acc.resincontroller$getPage();
        if (page != null) {
            RecipeBookPageAccessor p = (RecipeBookPageAccessor) page;
            for (RecipeButton b : p.resincontroller$getButtons()) add(b, out);
            add(p.resincontroller$getBack(), out);
            add(p.resincontroller$getForward(), out);
        }
        TabNavigationBar bar = acc.resincontroller$getTabBar();
        if (bar != null) {
            for (GuiEventListener tab : bar.children()) {
                if (tab instanceof AbstractWidget) add((AbstractWidget) tab, out);
            }
        }
        add(acc.resincontroller$getFilter(), out);
    }

    private static void add(AbstractWidget w, List<Rect> out) {
        if (w != null && w.isVisible() && w.getWidth() > 0) out.add(new Rect(w.getX(), w.getY(), w.getWidth(), w.getHeight(), w));
    }

    /** The crafting result slot, or null (furnaces have none to take at once). */
    static Slot resultSlot(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen)) return null;
        for (Slot s : ((AbstractContainerScreen<?>) screen).getMenu().slots) {
            if (s instanceof ResultSlot) return s;
        }
        return null;
    }
}
