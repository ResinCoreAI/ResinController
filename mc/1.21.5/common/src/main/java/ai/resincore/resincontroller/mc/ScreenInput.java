// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.Rect;
import ai.resincore.resincontroller.core.ui.Snap;
import ai.resincore.resincontroller.core.ui.VirtualCursor;
import ai.resincore.resincontroller.mc.mixin.AbstractContainerScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.AbstractSelectionListAccessor;
import ai.resincore.resincontroller.mc.mixin.CreativeModeInventoryScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.TabNavigationBarAccessor;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Menus and containers: a virtual cursor, clicks, D-pad snapping, tabs, scrolling and going back. */
final class ScreenInput {
    private static final int SNAP_DELAY = 280, SNAP_INTERVAL = 110;
    /** Scroll steps a second at full tilt. */
    private static final float SCROLL_SPEED = 14f;

    private final ResinControllerClient client;
    final VirtualCursor cursor = new VirtualCursor();
    private float scrollAccumulator;
    private boolean leftHeld, rightHeld;

    ScreenInput(ResinControllerClient client) {
        this.client = client;
    }

    /** A screen opened: start the cursor where the mouse is, on the nearest thing to click. */
    void onOpen(Screen screen) {
        releaseAll();
        syncFromMouse();
        if (!client.controllerMode()) return;
        List<Rect> targets = targets(screen);
        int i = Snap.nearest(targets, cursor.x(), cursor.y());
        if (i >= 0) moveTo(targets.get(i).cx(), targets.get(i).cy());
    }

    private void syncFromMouse() {
        Window w = client.mc.getWindow();
        cursor.set((float) (client.mc.mouseHandler.xpos() * w.getGuiScaledWidth() / w.getScreenWidth()),
                (float) (client.mc.mouseHandler.ypos() * w.getGuiScaledHeight() / w.getScreenHeight()));
    }

    void releaseAll() {
        if (leftHeld) Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT, false);
        if (rightHeld) Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT, false);
        leftHeld = rightHeld = false;
        scrollAccumulator = 0f;
    }

    void frame(Screen screen, float dt) {
        Window w = client.mc.getWindow();
        float gw = w.getGuiScaledWidth(), gh = w.getGuiScaledHeight();
        // Follow the real mouse if it moved the pointer since our last move.
        float mx = (float) (client.mc.mouseHandler.xpos() * gw / w.getScreenWidth());
        float my = (float) (client.mc.mouseHandler.ypos() * gh / w.getScreenHeight());
        if (Math.abs(mx - cursor.x()) > 1f || Math.abs(my - cursor.y()) > 1f) cursor.set(mx, my);

        float slow = hoveringSlot(screen) ? 0.6f : 1f;
        if (cursor.move(client.move[0], client.move[1], dt, client.config.cursorSpeed * slow, gw, gh)) {
            Synthetic.moveTo(cursor.x(), cursor.y());
        }

        float sy = client.look[1];
        if (sy == 0f) scrollAccumulator = 0f;
        else {
            scrollAccumulator += -sy * SCROLL_SPEED * dt;
            while (Math.abs(scrollAccumulator) >= 1f) {
                double step = Math.signum(scrollAccumulator);
                Synthetic.scroll(step);
                scrollAccumulator -= step;
            }
        }

        Bindings b = client.config.bindings;
        ButtonTracker t = client.controllers.buttons();
        if (b.pressed(Action.CLICK, t)) {
            Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT, true);
            leftHeld = true;
            if (client.config.keyboardAuto && client.mc.screen == screen && focusedEditBox(screen) != null) client.keyboard.open();
        } else if (leftHeld && !b.down(Action.CLICK, t)) {
            Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT, false);
            leftHeld = false;
        }
        if (client.mc.screen != screen) return;
        if (b.pressed(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT, true);
            rightHeld = true;
        } else if (rightHeld && !b.down(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT, false);
            rightHeld = false;
        }
        if (b.pressed(Action.QUICK_MOVE, t)) Synthetic.shiftClick();
        if (b.pressed(Action.BACK, t) || b.pressed(Action.CLOSE, t)) {
            Synthetic.key(GLFW.GLFW_KEY_ESCAPE);
            return;
        }
        if (b.pressed(Action.TAB_NEXT, t)) switchTab(screen, 1);
        if (b.pressed(Action.TAB_PREVIOUS, t)) switchTab(screen, -1);
        if (b.pressed(Action.KEYBOARD, t)) client.keyboard.toggle(screen);

        Direction d = null;
        if (b.repeat(Action.SNAP_UP, t, SNAP_DELAY, SNAP_INTERVAL)) d = Direction.UP;
        else if (b.repeat(Action.SNAP_DOWN, t, SNAP_DELAY, SNAP_INTERVAL)) d = Direction.DOWN;
        else if (b.repeat(Action.SNAP_LEFT, t, SNAP_DELAY, SNAP_INTERVAL)) d = Direction.LEFT;
        else if (b.repeat(Action.SNAP_RIGHT, t, SNAP_DELAY, SNAP_INTERVAL)) d = Direction.RIGHT;
        if (d != null) snap(screen, d);
    }

    /** Jumps the cursor to the next slot, button or row in a direction; scrolls a list when there is none. */
    void snap(Screen screen, Direction d) {
        List<Rect> targets = targets(screen);
        int i = Snap.pick(targets, cursor.x(), cursor.y(), d);
        if (i >= 0) {
            moveTo(targets.get(i).cx(), targets.get(i).cy());
        } else if (d == Direction.UP || d == Direction.DOWN) {
            Synthetic.scroll(d == Direction.UP ? 1 : -1);
        }
    }

    void moveTo(float x, float y) {
        cursor.set(x, y);
        Synthetic.moveTo(x, y);
    }

    private boolean hoveringSlot(Screen screen) {
        return screen instanceof AbstractContainerScreen
                && ((AbstractContainerScreenAccessor) screen).resincontroller$getHoveredSlot() != null;
    }

    /** Creative tabs, or the tab bar of screens like world creation. */
    private void switchTab(Screen screen, int by) {
        if (screen instanceof CreativeModeInventoryScreen) {
            List<CreativeModeTab> tabs = CreativeModeTabs.tabs();
            int at = tabs.indexOf(CreativeModeInventoryScreenAccessor.resincontroller$getSelectedTab());
            if (at < 0 || tabs.isEmpty()) return;
            CreativeModeTab next = tabs.get(Math.floorMod(at + by, tabs.size()));
            ((CreativeModeInventoryScreenAccessor) screen).resincontroller$selectTab(next);
            return;
        }
        TabNavigationBar bar = find(screen, TabNavigationBar.class);
        if (bar != null) {
            int count = bar.children().size();
            if (count == 0) return;
            int at = ((TabNavigationBarAccessor) bar).resincontroller$currentTabIndex();
            bar.selectTab(Math.floorMod(at + by, count), true);
        }
    }

    private static <T> T find(ContainerEventHandler parent, Class<T> type) {
        for (GuiEventListener e : parent.children()) {
            if (type.isInstance(e)) return type.cast(e);
            if (e instanceof ContainerEventHandler) {
                T inner = find((ContainerEventHandler) e, type);
                if (inner != null) return inner;
            }
        }
        return null;
    }

    /** The text field with focus, following focus down through containers. */
    static EditBox focusedEditBox(Screen screen) {
        GuiEventListener f = screen.getFocused();
        while (f != null) {
            if (f instanceof EditBox) return ((EditBox) f).canConsumeInput() ? (EditBox) f : null;
            if (!(f instanceof ContainerEventHandler)) return null;
            f = ((ContainerEventHandler) f).getFocused();
        }
        return null;
    }

    // ---- what the D-pad can jump to ----

    List<Rect> targets(Screen screen) {
        List<Rect> out = new ArrayList<Rect>();
        if (screen instanceof AbstractContainerScreen) {
            AbstractContainerScreen<?> cs = (AbstractContainerScreen<?>) screen;
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
            int left = acc.resincontroller$getLeftPos(), top = acc.resincontroller$getTopPos();
            for (Slot slot : cs.getMenu().slots) {
                if (slot.isActive()) out.add(new Rect(left + slot.x - 1, top + slot.y - 1, 18, 18, slot));
            }
        }
        collect(screen, screen.width, screen.height, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, out);
        return out;
    }

    private static void collect(ContainerEventHandler parent, int sw, int sh, float clipTop, float clipBottom, List<Rect> out) {
        for (GuiEventListener e : parent.children()) {
            if (e instanceof AbstractSelectionList) {
                rows((AbstractSelectionList<?>) e, sw, sh, out);
                continue;
            }
            if (e instanceof AbstractWidget) {
                AbstractWidget w = (AbstractWidget) e;
                if (!w.visible) continue;
                float cy = w.getY() + w.getHeight() / 2f;
                if (w.active && cy >= clipTop && cy <= clipBottom && onScreen(w.getX(), w.getY(), w.getWidth(), w.getHeight(), sw, sh)) {
                    out.add(new Rect(w.getX(), w.getY(), w.getWidth(), w.getHeight(), w));
                }
            }
            if (e instanceof ContainerEventHandler) collect((ContainerEventHandler) e, sw, sh, clipTop, clipBottom, out);
        }
    }

    /** Visible rows of a list; rows made of widgets (like options lists) give their widgets instead. */
    private static void rows(AbstractSelectionList<?> list, int sw, int sh, List<Rect> out) {
        if (!list.visible) return;
        AbstractSelectionListAccessor acc = (AbstractSelectionListAccessor) list;
        float top = list.getY(), bottom = list.getY() + list.getHeight();
        int count = acc.resincontroller$getItemCount();
        int itemHeight = acc.resincontroller$getItemHeight();
        for (int i = 0; i < count; i++) {
            int rowTop = acc.resincontroller$getRowTop(i);
            int rowBottom = rowTop + itemHeight - 4;
            if (rowBottom < top || rowTop > bottom) continue;
            Object entry = list.children().get(i);
            if (entry instanceof ContainerEventHandler && !((ContainerEventHandler) entry).children().isEmpty()) {
                collect((ContainerEventHandler) entry, sw, sh, top, bottom, out);
            } else if (rowTop + (itemHeight - 4) / 2f >= top && rowTop + (itemHeight - 4) / 2f <= bottom) {
                out.add(new Rect(list.getRowLeft(), rowTop, list.getRowWidth(), itemHeight - 4, entry));
            }
        }
    }

    private static boolean onScreen(int x, int y, int w, int h, int sw, int sh) {
        return w > 0 && h > 0 && x + w > 0 && y + h > 0 && x < sw && y < sh;
    }

    void renderCursor(GuiGraphics g) {
        Window w = client.mc.getWindow();
        float x = (float) (client.mc.mouseHandler.xpos() * w.getGuiScaledWidth() / w.getScreenWidth());
        float y = (float) (client.mc.mouseHandler.ypos() * w.getGuiScaledHeight() / w.getScreenHeight());
        client.glyphs.drawCursor(g, x, y, 16f);
    }
}
