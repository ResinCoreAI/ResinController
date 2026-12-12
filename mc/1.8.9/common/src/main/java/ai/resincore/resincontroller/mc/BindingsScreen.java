// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Rebinding with the controller itself: pick an action, press the button for it. Actions are grouped by where they
 * apply (Playing, Menus, On-screen keyboard), in pages the bumpers switch; buttons used twice in a group show in red.
 */
public final class BindingsScreen extends GuiScreen implements ScreenInput.Paged {
    private static final int DONE = 1, RESET = 2, FIRST_ACTION = 100;

    private final GuiScreen parent;
    private final ResinControllerClient client = ResinControllerClient.get();
    /** Each page: a context and the actions of it shown there. */
    private final List<List<Action>> pages = new ArrayList<List<Action>>();
    private int page;
    private Action listening;
    private final List<Action> shown = new ArrayList<Action>();

    public BindingsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    boolean listening() {
        return listening != null;
    }

    /** Waits for the next button press for an action. */
    void listen(Action a) {
        listening = a;
        client.controllers.buttons().blockHeld();
    }

    @Override
    public void switchPage(int by) {
        if (pages.isEmpty()) return;
        page = ((page + by) % pages.size() + pages.size()) % pages.size();
        initGui();
    }

    /**
     * While waiting for a button: the first press binds it (and is not used for anything else). Start cancels. Returns
     * true while it is waiting, so the screen's normal controller input is off.
     */
    boolean capture(ButtonTracker t) {
        if (listening == null) return false;
        Button b = t.firstPressed();
        if (b != null) {
            if (b != Button.START || listening.context == Context.GAME && listening == Action.PAUSE) {
                client.config.bindings.set(listening, b);
                client.saveConfig();
            }
            listening = null;
            t.blockHeld();
            initGui();
        }
        return true;
    }

    @Override
    public void initGui() {
        pages.clear();
        int perColumn = Math.max(3, (height - 90) / 22);
        for (Context c : Context.values()) {
            List<Action> all = Action.in(c);
            for (int i = 0; i < all.size(); i += perColumn * 2) {
                pages.add(new ArrayList<Action>(all.subList(i, Math.min(all.size(), i + perColumn * 2))));
            }
        }
        if (page >= pages.size()) page = 0;
        buttonList.clear();
        shown.clear();
        shown.addAll(pages.get(page));
        int colW = 150, left = width / 2 - colW - 5, right = width / 2 + 5, top = 48;
        Bindings b = client.config.bindings;
        for (int i = 0; i < shown.size(); i++) {
            Action a = shown.get(i);
            int column = i / perColumn, row = i % perColumn;
            // Red for a button used twice in its group, yellow while waiting for a press.
            String colour = a == listening ? "\u00a7e" : !b.conflicts(a).isEmpty() ? "\u00a7c" : "";
            GuiButton btn = new GuiButton(FIRST_ACTION + i, column == 0 ? left : right, top + row * 22, colW, 20, colour + label(a));
            buttonList.add(btn);
        }
        buttonList.add(new GuiButton(RESET, left, height - 26, colW, 20, Text.tr("resincontroller.bindings.reset_all")));
        buttonList.add(new GuiButton(DONE, right, height - 26, colW, 20, net.minecraft.client.resources.I18n.format("gui.done")));
    }

    private String label(Action a) {
        Button bound = client.config.bindings.get(a);
        String what = a == listening ? Text.tr("resincontroller.bindings.press")
                : bound == null ? Text.tr("resincontroller.bindings.none") : Text.tr("resincontroller.button." + bound.id);
        return Ui.font().trimStringToWidth(Text.tr("resincontroller.action." + a.id()), 80) + ": " + what;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) {
            mc.displayGuiScreen(parent);
        } else if (button.id == RESET) {
            client.config.bindings.reset();
            client.saveConfig();
            initGui();
        } else if (button.id >= FIRST_ACTION && button.id - FIRST_ACTION < shown.size()) {
            listen(shown.get(button.id - FIRST_ACTION));
            initGui();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, Text.tr("resincontroller.bindings.title"), width / 2, 8, 0xFFFFFF);
        Context c = shown.isEmpty() ? Context.GAME : shown.get(0).context;
        String heading = Text.tr("resincontroller.context." + c.name().toLowerCase(Locale.ROOT))
                + (pages.size() > 1 ? "  (" + (page + 1) + "/" + pages.size() + ")" : "");
        Ui.heading(heading, width / 2 - 155, 30, 310);
        super.drawScreen(mouseX, mouseY, partialTicks);
        // The bound button's glyph at the right end of each row.
        for (GuiButton btn : buttonList) {
            int i = btn.id - FIRST_ACTION;
            if (i < 0 || i >= shown.size()) continue;
            Button bound = client.config.bindings.get(shown.get(i));
            if (bound != null) client.glyphs.draw(bound, Versioned.x(btn) + Versioned.w(btn) - 15, Versioned.y(btn) + 4, 12);
        }
        if (listening != null) {
            String s = Text.tr("resincontroller.bindings.press");
            Ui.panel(width / 2 - Ui.width(s) / 2 - 8, height / 2 - 10, Ui.width(s) + 16, 20);
            Ui.text(s, width / 2 - Ui.width(s) / 2, height / 2 - 4, Theme.ACCENT);
        }
    }

    @Override
    public void onGuiClosed() {
        client.saveConfig();
    }
}
