// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import com.google.common.collect.ImmutableList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Rebinding: every action of every context, with the button it is on. Pick one, then press the new button on the
 * controller (Escape on the keyboard cancels; waiting five seconds does too).
 */
public final class BindingsScreen extends Screen {
    private static final long LISTEN_MILLIS = 5000L;

    private final Screen parent;
    private Action listening;
    private long listenUntil;

    public BindingsScreen(Screen parent) {
        super(Text.tr("resincontroller.bindings.title"));
        this.parent = parent;
    }

    private Bindings bindings() {
        return ResinControllerClient.get().config.bindings;
    }

    @Override
    protected void init() {
        addRenderableWidget(new BindingList(minecraft, width, height, 32, height - 32));
        addRenderableWidget(Button.builder(Text.tr("resincontroller.bindings.reset_all"), b -> {
            bindings().reset();
            listening = null;
        }).bounds(width / 2 - 155, height - 27, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 + 5, height - 27, 150, 20).build());
    }

    public boolean listening() {
        return listening != null;
    }

    /** Starts waiting for a button for this action (also used by the test driver). */
    public void listen(Action a) {
        listening = a;
        listenUntil = System.currentTimeMillis() + LISTEN_MILLIS;
        ResinControllerClient.get().controllers.buttons().blockHeld();
    }

    /** Called every frame instead of the normal screen input while waiting. Returns whether it took the input. */
    boolean capture(ButtonTracker t) {
        if (listening == null) return false;
        if (System.currentTimeMillis() > listenUntil) {
            listening = null;
            t.blockHeld();
            return true;
        }
        ai.resincore.resincontroller.core.input.Button pressed = t.firstPressed();
        if (pressed != null) {
            bindings().set(listening, pressed);
            listening = null;
            t.blockHeld();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (listening != null && key == GLFW.GLFW_KEY_ESCAPE) {
            listening = null;
            return true;
        }
        return super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Before 1.20.2 screens draw their own background.
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        ResinControllerClient.get().saveConfig();
        minecraft.setScreen(parent);
    }

    private final class BindingList extends ContainerObjectSelectionList<BindingList.Entry> {
        BindingList(Minecraft mc, int w, int h, int top, int bottom) {
            // Before 1.20.3 lists take their top and bottom edges instead of a y and a height.
            super(mc, w, h, top, bottom, 22);
            for (Context c : Context.values()) {
                addEntry(new Header(c));
                for (Action a : Action.in(c)) addEntry(new Row(a));
            }
        }

        @Override
        public int getRowWidth() {
            return 340;
        }

        /** Before 1.20.5 the scroll bar sits at a fixed place inside wide rows; put it just right of them. */
        @Override
        protected int getScrollbarPosition() {
            return width / 2 + getRowWidth() / 2 + 6;
        }

        abstract class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        }

        final class Header extends Entry {
            private final Component text;

            Header(Context c) {
                text = Text.tr("resincontroller.context." + c.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.BOLD);
            }

            @Override
            public void render(GuiGraphics g, int index, int top, int left, int w, int h, int mx, int my, boolean hover, float pt) {
                g.drawCenteredString(font, text, left + w / 2, top + 7, ai.resincore.resincontroller.core.ui.Theme.ACCENT);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return ImmutableList.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return ImmutableList.of();
            }
        }

        final class Row extends Entry {
            private final Action action;
            private final Button change, reset;

            Row(Action action) {
                this.action = action;
                change = Button.builder(Component.empty(), b -> listen(action)).bounds(0, 0, 110, 20).build();
                reset = Button.builder(Component.translatable("controls.reset"), b -> bindings().set(action, action.defaultButton))
                        .bounds(0, 0, 50, 20).build();
            }

            @Override
            public void render(GuiGraphics g, int index, int top, int left, int w, int h, int mx, int my, boolean hover, float pt) {
                ai.resincore.resincontroller.core.input.Button bound = bindings().get(action);
                boolean conflict = !bindings().conflicts(action).isEmpty();
                Component label = Text.tr("resincontroller.action." + action.id());
                g.drawString(font, label, left, top + 6, conflict ? ai.resincore.resincontroller.core.ui.Theme.BAD : ai.resincore.resincontroller.core.ui.Theme.TEXT, false);

                change.setX(left + w - 164);
                change.setY(top);
                reset.setX(left + w - 50);
                reset.setY(top);
                reset.active = !bindings().isDefault(action);
                if (listening == action) {
                    change.setMessage(Text.tr("resincontroller.bindings.press").withStyle(ChatFormatting.YELLOW));
                } else if (bound == null) {
                    change.setMessage(Text.tr("resincontroller.bindings.none"));
                } else {
                    change.setMessage(Text.tr("resincontroller.button." + bound.id));
                }
                change.render(g, mx, my, pt);
                reset.render(g, mx, my, pt);
                if (bound != null && listening != action) {
                    ResinControllerClient.get().glyphs.draw(g, bound, change.getX() + 4, top + 4, 12);
                }
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return ImmutableList.of(change, reset);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return ImmutableList.of(change, reset);
            }
        }
    }
}
