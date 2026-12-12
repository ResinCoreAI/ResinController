// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.Rect;
import ai.resincore.resincontroller.core.ui.Snap;
import ai.resincore.resincontroller.core.ui.StickRepeat;
import ai.resincore.resincontroller.core.ui.Theme;
import ai.resincore.resincontroller.core.ui.VirtualCursor;
import ai.resincore.resincontroller.mc.mixin.MouseHandlerInvoker;
import ai.resincore.resincontroller.mc.mixin.AbstractContainerScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.AbstractSliderButtonAccessor;
import ai.resincore.resincontroller.mc.mixin.CreativeModeInventoryScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.TabNavigationBarAccessor;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * Menus and containers. By default the sticks and D-pad jump between buttons, slots and list rows and a frame shows the
 * selection (the mouse follows it unseen, so hover effects, tooltips and clicks work in every screen, modded ones
 * included); with the pointer setting on, the left stick drives a free cursor instead. Also clicks, tabs, scrolling
 * and going back.
 */
final class ScreenInput {
    private static final int SNAP_DELAY = 280, SNAP_INTERVAL = 110;
    /** A slider moves by this share of its range per press. */
    private static final double SLIDER_STEP = 0.05;
    /** Scroll steps a second at full tilt. */
    private static final float SCROLL_SPEED = 14f;

    private final ResinControllerClient client;
    final VirtualCursor cursor = new VirtualCursor();
    private float scrollAccumulator;
    private boolean leftHeld, rightHeld;

    // Focus navigation: what is selected, and the frame drawn around it (eased towards the target rectangle).
    private final StickRepeat stick = new StickRepeat();
    private final Snap.Lane lane = new Snap.Lane();
    private Object focus;
    private Rect focusRect;
    private float fx, fy, fw, fh;
    private boolean snapFrame = true;
    private long lastFrameNanos;

    // Quick craft: the recipe book was just opened (set it up in a moment), or a "craft all" waits for its result.
    private int bookSetup;
    private Screen craftScreen;
    private Slot craftSlot;
    private int craftWait;

    ScreenInput(ResinControllerClient client) {
        this.client = client;
    }

    /** A screen opened: start the cursor where the mouse is, on the nearest thing to click. */
    void onOpen(Screen screen) {
        releaseAll();
        syncFromMouse();
        bookSetup = 0;
        craftScreen = null;
        focus = null;
        focusRect = null;
        snapFrame = true;
        stick.reset();
        lane.reset();
        if (!client.controllerMode()) return;
        List<Rect> targets = targets(screen);
        if (pointerMode()) {
            int i = Snap.nearest(targets, cursor.x(), cursor.y());
            if (i >= 0) moveTo(targets.get(i).cx(), targets.get(i).cy());
        } else if (!targets.isEmpty()) {
            select(start(screen, targets));
        }
    }

    /**
     * Where the selection starts: in menus the top item near the middle (Singleplayer, Back to Game, the first row),
     * so corner buttons don't win; in containers the slot nearest the middle, where the mouse is put when they open.
     */
    private Rect start(Screen screen, List<Rect> targets) {
        if (screen instanceof AbstractContainerScreen) return targets.get(Snap.nearest(targets, cursor.x(), cursor.y()));
        Rect best = null;
        for (int pass = 0; pass < 2 && best == null; pass++) {
            for (Rect r : targets) {
                if (pass == 0 && Math.abs(r.cx() - screen.width / 2f) > screen.width / 4f) continue;
                if (best == null || r.y < best.y - 2 || (Math.abs(r.y - best.y) <= 2 && r.x < best.x)) best = r;
            }
        }
        return best;
    }

    /** What the selection frame is on: a widget, a slot or a list row (null in pointer mode or on an empty screen). */
    Object focus() {
        return pointerMode() ? null : focus;
    }

    private boolean pointerMode() {
        return client.config.pointer;
    }

    private void syncFromMouse() {
        Window w = client.mc.getWindow();
        float x = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$xpos() * w.getGuiScaledWidth() / w.getScreenWidth());
        float y = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$ypos() * w.getGuiScaledHeight() / w.getScreenHeight());
        // A minimised window has no size: put the cursor in the middle rather than nowhere.
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            x = w.getGuiScaledWidth() / 2f;
            y = w.getGuiScaledHeight() / 2f;
        }
        cursor.set(x, y);
    }

    void releaseAll() {
        if (leftHeld) Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, false);
        if (rightHeld) Synthetic.mouse(InputConstants.MOUSE_BUTTON_RIGHT, false);
        leftHeld = rightHeld = false;
        scrollAccumulator = 0f;
    }

    void frame(Screen screen, float dt) {
        Window w = client.mc.getWindow();
        float gw = w.getGuiScaledWidth(), gh = w.getGuiScaledHeight();
        // Follow the real mouse if it moved the pointer since our last move.
        float mx = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$xpos() * gw / w.getScreenWidth());
        float my = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$ypos() * gh / w.getScreenHeight());
        if (Math.abs(mx - cursor.x()) > 1f || Math.abs(my - cursor.y()) > 1f) cursor.set(mx, my);

        Direction stickDir = null;
        boolean fresh = false;
        if (pointerMode()) {
            float slow = hoveringSlot(screen) ? 0.6f : 1f;
            if (cursor.move(client.move[0], client.move[1], dt, client.config.cursorSpeed * slow, gw, gh)) {
                Synthetic.moveTo(cursor.x(), cursor.y());
            }
        } else {
            // The press that wakes the controller only shows where the selection starts; the next one moves it.
            fresh = focus == null;
            follow(screen);
            stickDir = stick.update(client.move[0], client.move[1], System.nanoTime() / 1_000_000L);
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
        boolean onSlider = !pointerMode() && focus instanceof AbstractSliderButton;
        if (b.pressed(Action.CLICK, t) && !onSlider) {
            Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, true);
            leftHeld = true;
            if (client.config.keyboardAuto && client.mc.gui.screen() == screen && focusedEditBox(screen) != null) client.keyboard.open();
        } else if (leftHeld && !b.down(Action.CLICK, t)) {
            Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, false);
            leftHeld = false;
        }
        if (client.mc.gui.screen() != screen) return;
        if (b.pressed(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(InputConstants.MOUSE_BUTTON_RIGHT, true);
            rightHeld = true;
        } else if (rightHeld && !b.down(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(InputConstants.MOUSE_BUTTON_RIGHT, false);
            rightHeld = false;
        }
        if (b.pressed(Action.QUICK_MOVE, t)) {
            if (RecipeBooks.isRecipe(under(screen))) quickCraft(screen);
            else Synthetic.shiftClick();
        }
        if (b.pressed(Action.RECIPES, t)) recipes(screen);
        quickCraftFrame(screen);
        if (b.pressed(Action.BACK, t) || b.pressed(Action.CLOSE, t)) {
            Synthetic.key(InputConstants.KEY_ESCAPE);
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
        if (d == null) d = stickDir;
        if (d != null && !fresh) snap(screen, d);
    }

    /** What A and Y act on: the selection, or in pointer mode whatever is under the pointer. */
    private Object under(Screen screen) {
        if (!pointerMode()) return focus;
        for (Rect r : targets(screen)) if (r.contains(cursor.x(), cursor.y())) return r.tag;
        return null;
    }

    /** Clicks a point without moving the selection. */
    private void clickAt(AbstractWidget w) {
        Synthetic.moveTo(w.getX() + w.getWidth() / 2f, w.getY() + w.getHeight() / 2f);
        Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, true);
        Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, false);
        Synthetic.moveTo(cursor.x(), cursor.y());
    }

    /** The recipes button: shows or hides the recipe book of a crafting, inventory or furnace screen. */
    private void recipes(Screen screen) {
        AbstractWidget toggle = RecipeBooks.of(screen) != null ? RecipeBooks.toggleButton(screen) : null;
        if (toggle == null) return;
        boolean wasOpen = RecipeBooks.open(screen);
        clickAt(toggle);
        // Opening moves the window aside; set the book up once it has settled.
        bookSetup = wasOpen ? 0 : 2;
    }

    /**
     * Quick craft: the recipe placed as many times as the ingredients allow (what shift-clicking it does), then, once
     * the result is there, all of it moved into the inventory.
     */
    private void quickCraft(Screen screen) {
        Synthetic.shiftClick();
        craftSlot = RecipeBooks.resultSlot(screen);
        craftScreen = craftSlot != null ? screen : null;
        craftWait = 0;
    }

    private void quickCraftFrame(Screen screen) {
        if (bookSetup > 0 && --bookSetup == 0 && RecipeBooks.open(screen)) {
            // Only what can be crafted now, and the selection on the first of it.
            if (!RecipeBooks.filtering(screen)) {
                AbstractWidget filter = RecipeBooks.filter(screen);
                if (filter != null) clickAt(filter);
            }
            Rect first = null;
            for (Rect r : targets(screen)) {
                if (!RecipeBooks.isRecipe(r.tag)) continue;
                if (first == null || r.y < first.y - 2 || (Math.abs(r.y - first.y) <= 2 && r.x < first.x)) first = r;
            }
            if (first != null) {
                select(first);
                lane.reset();
            }
        }
        if (craftScreen == null) return;
        if (craftScreen != screen || ++craftWait > 40) {
            craftScreen = null;
        } else if (craftSlot.hasItem() && screen instanceof AbstractContainerScreen) {
            AbstractContainerScreen<?> cs = (AbstractContainerScreen<?>) screen;
            client.mc.gameMode.handleContainerInput(cs.getMenu().containerId, craftSlot.index, 0, ContainerInput.QUICK_MOVE, client.mc.player);
            craftScreen = null;
        }
    }

    /** Jumps to the next slot, button or row in a direction; scrolls a list when there is none. */
    void snap(Screen screen, Direction d) {
        if (!pointerMode() && (d == Direction.LEFT || d == Direction.RIGHT) && focus instanceof AbstractSliderButton) {
            nudge((AbstractSliderButton) focus, d == Direction.RIGHT ? 1 : -1);
            return;
        }
        List<Rect> targets = targets(screen);
        // Moves start from the selection, keeping to the column (or row) they have been following.
        float[] from = !pointerMode() && focusRect != null ? lane.origin(focusRect, d) : new float[]{cursor.x(), cursor.y()};
        int i = Snap.pick(targets, from[0], from[1], d);
        if (i < 0 && (d == Direction.UP || d == Direction.DOWN)) {
            // Nothing further that way: scroll the list under the selection, then look again.
            Synthetic.scroll(d == Direction.UP ? 1 : -1);
            if (pointerMode()) return;
            targets = targets(screen);
            if (focusRect != null) from = lane.origin(focusRect, d);
            i = Snap.pick(targets, from[0], from[1], d);
        }
        if (i >= 0) {
            select(targets.get(i));
            lane.moved(from, targets.get(i), d);
        }
    }

    /** Moves the cursor (seen or not) to a point; the thing under it becomes the selection. */
    void moveTo(float x, float y) {
        cursor.set(x, y);
        Synthetic.moveTo(x, y);
        Screen screen = client.mc.gui.screen();
        if (screen != null) {
            for (Rect r : targets(screen)) {
                if (r.contains(x, y)) {
                    focus = r.tag;
                    focusRect = r;
                    return;
                }
            }
        }
    }

    private void select(Rect r) {
        focus = r.tag;
        focusRect = r;
        cursor.set(r.cx(), r.cy());
        Synthetic.moveTo(r.cx(), r.cy());
    }

    /**
     * Keeps the selection on the same thing while the screen changes under it (a list scrolls, a page is rebuilt):
     * finds it again by identity, or else takes whatever is nearest to where it was.
     */
    private void follow(Screen screen) {
        List<Rect> targets = targets(screen);
        if (targets.isEmpty()) {
            focus = null;
            focusRect = null;
            return;
        }
        Rect found = null;
        if (focus != null) {
            for (Rect r : targets) {
                if (r.tag == focus) {
                    found = r;
                    break;
                }
            }
        }
        if (found == null && focusRect == null) {
            found = start(screen, targets);
        } else if (found == null) {
            float px = focusRect != null ? focusRect.cx() : cursor.x(), py = focusRect != null ? focusRect.cy() : cursor.y();
            found = targets.get(Snap.nearest(targets, px, py));
        }
        boolean moved = focusRect == null || Math.abs(found.cx() - focusRect.cx()) > 0.5f || Math.abs(found.cy() - focusRect.cy()) > 0.5f;
        focus = found.tag;
        focusRect = found;
        if (moved || Math.abs(cursor.x() - found.cx()) > 1f || Math.abs(cursor.y() - found.cy()) > 1f) {
            cursor.set(found.cx(), found.cy());
            Synthetic.moveTo(found.cx(), found.cy());
        }
    }

    /** Steps a slider by clicking just beside its handle, the way the mouse would; then the selection stays put. */
    private void nudge(AbstractSliderButton slider, int by) {
        double value = Math.max(0.0, Math.min(1.0, ((AbstractSliderButtonAccessor) slider).resincontroller$getValue() + by * SLIDER_STEP));
        float x = slider.getX() + 4 + (float) (value * (slider.getWidth() - 8)), y = slider.getY() + slider.getHeight() / 2f;
        Synthetic.moveTo(x, y);
        Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, true);
        Synthetic.mouse(InputConstants.MOUSE_BUTTON_LEFT, false);
        Synthetic.moveTo(cursor.x(), cursor.y());
    }

    private boolean hoveringSlot(Screen screen) {
        return screen instanceof AbstractContainerScreen
                && ((AbstractContainerScreenAccessor) screen).resincontroller$getHoveredSlot() != null;
    }

    /** Creative tabs, or the tab bar of screens like world creation. */
    private void switchTab(Screen screen, int by) {
        if (screen instanceof GuideScreen) {
            ((GuideScreen) screen).switchSide(by);
            return;
        }
        if (screen instanceof ControllerSettingsScreen) {
            ((ControllerSettingsScreen) screen).switchPage(by);
            return;
        }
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
            RecipeBooks.targets(screen, out);
        }
        collect(screen, screen.width, screen.height, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, out);
        return out;
    }

    private static void collect(ContainerEventHandler parent, int sw, int sh, float clipTop, float clipBottom, List<Rect> out) {
        for (GuiEventListener e : parent.children()) {
            // Since 26.4 slots are widgets too; they are already listed from the menu.
            if (e instanceof SlotWidget) continue;
            if (e instanceof AbstractSelectionList) {
                rows((AbstractSelectionList<?>) e, sw, sh, out);
                continue;
            }
            if (e instanceof AbstractWidget) {
                AbstractWidget w = (AbstractWidget) e;
                if (!w.isVisible()) continue;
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
        if (!list.isVisible()) return;
        float top = list.getY(), bottom = list.getY() + list.getHeight();
        // Since 1.21.9 every entry knows its own place and height (entries are layout elements).
        for (Object child : list.children()) {
            LayoutElement entry = (LayoutElement) child;
            int rowTop = entry.getY() + 2, rowHeight = entry.getHeight() - 4;
            if (rowTop + rowHeight < top || rowTop > bottom) continue;
            if (entry instanceof ContainerEventHandler) {
                // A row of widgets; one without any is a section header, nothing to select.
                collect((ContainerEventHandler) entry, sw, sh, top, bottom, out);
            } else if (rowTop + rowHeight / 2f >= top && rowTop + rowHeight / 2f <= bottom) {
                out.add(new Rect(entry.getX() + 2, rowTop, entry.getWidth() - 4, rowHeight, entry));
            }
        }
    }

    private static boolean onScreen(int x, int y, int w, int h, int sw, int sh) {
        return w > 0 && h > 0 && x + w > 0 && y + h > 0 && x < sw && y < sh;
    }

    /** The pointer in pointer mode; otherwise the selection frame, easing from the last selection to this one. */
    void renderCursor(GuiGraphicsExtractor g) {
        if (!pointerMode()) {
            renderFocus(g);
            return;
        }
        Window w = client.mc.getWindow();
        float x = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$xpos() * w.getGuiScaledWidth() / w.getScreenWidth());
        float y = (float) (((MouseHandlerInvoker) client.mc.mouseHandler).resincontroller$ypos() * w.getGuiScaledHeight() / w.getScreenHeight());
        client.glyphs.drawCursor(g, x, y, 16f);
    }

    private void renderFocus(GuiGraphicsExtractor g) {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0f : Math.min(0.1f, (now - lastFrameNanos) / 1e9f);
        lastFrameNanos = now;
        Rect r = focusRect;
        if (r == null) {
            snapFrame = true;
            return;
        }
        // Slots get a frame on their edge; widgets get one outside their own border, so the two don't blend.
        boolean slot = r.tag instanceof Slot;
        float grow = slot ? 0f : 2f;
        float tx = r.x - grow, ty = r.y - grow, tw = r.w + grow * 2, th = r.h + grow * 2;
        if (snapFrame) {
            fx = tx;
            fy = ty;
            fw = tw;
            fh = th;
            snapFrame = false;
        } else {
            fx = Theme.approach(fx, tx, dt, 26f);
            fy = Theme.approach(fy, ty, dt, 26f);
            fw = Theme.approach(fw, tw, dt, 26f);
            fh = Theme.approach(fh, th, dt, 26f);
        }
        int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
        // A solid accent ring with a soft glow that breathes slowly, so the selection is easy to find without flashing.
        float pulse = 0.6f + 0.4f * (float) Math.sin(now / 1e9 * 3.2);
        Ui.roundOutline(g, x - 1, y - 1, w + 2, h + 2, Theme.fade(Theme.ACCENT, 0.25f + 0.25f * pulse));
        Ui.roundOutline(g, x, y, w, h, Theme.ACCENT);
        if (slot) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, Theme.fade(Theme.ACCENT, 0.18f));
        } else {
            // Second pixel of the ring, square inside the rounded one.
            g.fill(x + 1, y + 1, x + w - 1, y + 2, Theme.ACCENT);
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, Theme.ACCENT);
            g.fill(x + 1, y + 2, x + 2, y + h - 2, Theme.ACCENT);
            g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, Theme.ACCENT);
        }
    }
}
