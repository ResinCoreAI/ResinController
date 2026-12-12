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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiOptionSlider;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.Slot;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menus and containers. By default the sticks and D-pad jump between buttons, slots, text fields and list rows and a
 * frame shows the selection (the game's pointer follows it unseen, so hover effects, tooltips and clicks work in every
 * screen, modded ones included); with the pointer setting on, the left stick drives a free cursor instead. Also clicks,
 * creative tabs, scrolling and going back.
 */
final class ScreenInput {
    private static final int SNAP_DELAY = 280, SNAP_INTERVAL = 110;
    private static final float SLIDER_STEP = 0.05f;
    private static final float SCROLL_SPEED = 14f;

    private final ResinControllerClient client;
    final VirtualCursor cursor = new VirtualCursor();
    private float scrollAccumulator;
    private boolean leftHeld, rightHeld;

    private final StickRepeat stick = new StickRepeat();
    private final Snap.Lane lane = new Snap.Lane();
    private Object focus;
    private Rect focusRect;
    private float fx, fy, fw, fh;
    private boolean snapFrame = true;
    private long lastFrameNanos;

    ScreenInput(ResinControllerClient client) {
        this.client = client;
    }

    void onOpen(GuiScreen screen) {
        releaseAll();
        syncFromMouse();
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

    private Rect start(GuiScreen screen, List<Rect> targets) {
        if (screen instanceof GuiContainer) return targets.get(Snap.nearest(targets, screen.width / 2f, screen.height / 2f));
        Rect best = null;
        for (int pass = 0; pass < 2 && best == null; pass++) {
            for (Rect r : targets) {
                if (pass == 0 && Math.abs(r.cx() - screen.width / 2f) > screen.width / 4f) continue;
                if (best == null || r.y < best.y - 2 || (Math.abs(r.y - best.y) <= 2 && r.x < best.x)) best = r;
            }
        }
        return best;
    }

    Object focus() {
        return pointerMode() ? null : focus;
    }

    private boolean pointerMode() {
        return client.config.pointer;
    }

    private void syncFromMouse() {
        Minecraft mc = client.mc;
        ScaledResolution sr = new ScaledResolution(mc);
        float x = Mouse.getX() * sr.getScaledWidth() / (float) Math.max(1, mc.displayWidth);
        float y = sr.getScaledHeight() - Mouse.getY() * sr.getScaledHeight() / (float) Math.max(1, mc.displayHeight) - 1;
        cursor.set(x, y);
    }

    void releaseAll() {
        if (leftHeld) Synthetic.mouse(0, false);
        if (rightHeld) Synthetic.mouse(1, false);
        leftHeld = rightHeld = false;
        scrollAccumulator = 0f;
    }

    void frame(GuiScreen screen, float dt) {
        ScaledResolution sr = new ScaledResolution(client.mc);
        float gw = sr.getScaledWidth(), gh = sr.getScaledHeight();

        Direction stickDir = null;
        boolean fresh = false;
        if (pointerMode()) {
            float slow = hoveringSlot(screen) ? 0.6f : 1f;
            if (cursor.move(client.move[0], client.move[1], dt, client.config.cursorSpeed * slow, gw, gh)) {
                Synthetic.moveTo(cursor.x(), cursor.y());
            }
        } else {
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
        boolean onSlider = !pointerMode() && focus instanceof GuiOptionSlider;
        if (b.pressed(Action.CLICK, t) && !onSlider) {
            Synthetic.mouse(0, true);
            leftHeld = true;
            if (client.config.keyboardAuto && focus instanceof GuiTextField) client.keyboard.openSoon();
        } else if (leftHeld && !b.down(Action.CLICK, t)) {
            Synthetic.mouse(0, false);
            leftHeld = false;
        }
        if (b.pressed(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(1, true);
            rightHeld = true;
        } else if (rightHeld && !b.down(Action.RIGHT_CLICK, t)) {
            Synthetic.mouse(1, false);
            rightHeld = false;
        }
        if (b.pressed(Action.QUICK_MOVE, t)) Synthetic.shiftClick();
        if (b.pressed(Action.BACK, t) || b.pressed(Action.CLOSE, t)) {
            Synthetic.key(Keyboard.KEY_ESCAPE);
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

    void snap(GuiScreen screen, Direction d) {
        if (!pointerMode() && (d == Direction.LEFT || d == Direction.RIGHT) && focus instanceof GuiButton && sliderValue((GuiButton) focus) >= 0f) {
            nudge((GuiButton) focus, d == Direction.RIGHT ? 1 : -1);
            return;
        }
        List<Rect> targets = targets(screen);
        float[] from = !pointerMode() && focusRect != null ? lane.origin(focusRect, d) : new float[]{cursor.x(), cursor.y()};
        int i = Snap.pick(targets, from[0], from[1], d);
        if (i < 0 && (d == Direction.UP || d == Direction.DOWN)) {
            // Nothing further that way: scroll the list under the selection, then look again on the next frame.
            Synthetic.scroll(d == Direction.UP ? 1 : -1);
            return;
        }
        if (i >= 0) {
            select(targets.get(i));
            lane.moved(from, targets.get(i), d);
        }
    }

    void moveTo(float x, float y) {
        cursor.set(x, y);
        Synthetic.moveTo(x, y);
        GuiScreen screen = client.mc.currentScreen;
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

    private void follow(GuiScreen screen) {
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
            found = targets.get(Snap.nearest(targets, focusRect.cx(), focusRect.cy()));
        }
        boolean moved = focusRect == null || Math.abs(found.cx() - focusRect.cx()) > 0.5f || Math.abs(found.cy() - focusRect.cy()) > 0.5f;
        focus = found.tag;
        focusRect = found;
        if (moved || Math.abs(cursor.x() - found.cx()) > 1f || Math.abs(cursor.y() - found.cy()) > 1f) {
            cursor.set(found.cx(), found.cy());
            Synthetic.moveTo(found.cx(), found.cy());
        }
    }

    /** A vanilla options slider's value (0..1), or -1 for any other button. */
    private float sliderValue(GuiButton b) {
        if (b instanceof ResinSlider) return ((ResinSlider) b).value();
        if (!(b instanceof GuiOptionSlider)) return -1f;
        GameSettings.Options o = fieldOfType(b, GameSettings.Options.class);
        if (o == null) return -1f;
        return o.normalizeValue(client.mc.gameSettings.getOptionFloatValue(o));
    }

    private void nudge(GuiButton slider, int by) {
        if (slider instanceof ResinSlider) {
            ((ResinSlider) slider).step(by);
            return;
        }
        float value = Math.max(0f, Math.min(1f, sliderValue(slider) + by * SLIDER_STEP));
        float x = Versioned.x(slider) + 4 + value * (Versioned.w(slider) - 8), y = Versioned.y(slider) + Versioned.h(slider) / 2f;
        Synthetic.moveTo(x, y);
        Synthetic.click(0);
        Synthetic.moveTo(cursor.x(), cursor.y());
    }

    private boolean hoveringSlot(GuiScreen screen) {
        return screen instanceof GuiContainer && Access.get().hoveredSlot((GuiContainer) screen) != null;
    }

    private void switchTab(GuiScreen screen, int by) {
        if (screen instanceof Paged) {
            ((Paged) screen).switchPage(by);
            return;
        }
        if (screen instanceof GuiContainerCreative) {
            GuiContainerCreative c = (GuiContainerCreative) screen;
            CreativeTabs[] tabs = CreativeTabs.CREATIVE_TAB_ARRAY;
            int at = c.getSelectedTabIndex();
            for (int i = 1; i <= tabs.length; i++) {
                CreativeTabs next = tabs[((at + by * i) % tabs.length + tabs.length) % tabs.length];
                if (next != null) {
                    Access.get().setCreativeTab(c, next);
                    return;
                }
            }
        }
    }

    // ---- what the D-pad can jump to ----

    List<Rect> targets(GuiScreen screen) {
        List<Rect> out = new ArrayList<Rect>();
        if (screen instanceof GuiContainer) {
            GuiContainer cs = (GuiContainer) screen;
            for (Slot slot : cs.inventorySlots.inventorySlots) {
                if (Versioned.slotActive(slot)) {
                    out.add(new Rect(Access.get().guiLeft(cs) + Versioned.slotX(slot) - 1, Access.get().guiTop(cs) + Versioned.slotY(slot) - 1, 18, 18, slot));
                }
            }
        }
        for (GuiButton b : Access.get().buttons(screen)) {
            if (b.visible && b.enabled && onScreen(Versioned.x(b), Versioned.y(b), Versioned.w(b), Versioned.h(b), screen)) {
                out.add(new Rect(Versioned.x(b), Versioned.y(b), Versioned.w(b), Versioned.h(b), b));
            }
        }
        for (GuiTextField f : fieldsOfType(screen, GuiTextField.class)) {
            if (f.getVisible() && onScreen(Versioned.x(f), Versioned.y(f), Versioned.w(f), Versioned.h(f), screen)) {
                out.add(new Rect(Versioned.x(f), Versioned.y(f), Versioned.w(f), Versioned.h(f), f));
            }
        }
        for (GuiSlot list : fieldsOfType(screen, GuiSlot.class)) rows(list, out);
        return out;
    }

    /** Visible rows of a list; rows made of buttons (option lists) give their buttons instead. */
    private void rows(GuiSlot list, List<Rect> out) {
        int count = Access.get().size(list);
        if (count <= 0) return;
        int rowW = list.getListWidth();
        int[] b = Access.get().bounds(list);
        int listLeft = b[0], listWidth = b[1], listTop = b[2], listBottom = b[3], slotHeight = b[4], headerPadding = b[5];
        int left = listLeft + listWidth / 2 - rowW / 2 + 2;
        for (int i = 0; i < count; i++) {
            int top = listTop + 4 - (int) list.getAmountScrolled() + i * slotHeight + headerPadding;
            int h = slotHeight - 4;
            float cy = top + h / 2f;
            if (cy < listTop || cy > listBottom) continue;
            if (list instanceof GuiListExtended) {
                GuiListExtended.IGuiListEntry entry = ((GuiListExtended) list).getListEntry(i);
                List<GuiButton> inner = fieldsOfType(entry, GuiButton.class);
                boolean any = false;
                for (GuiButton button : inner) {
                    if (button.visible && button.enabled) {
                        out.add(new Rect(Versioned.x(button), Versioned.y(button), Versioned.w(button), Versioned.h(button), button));
                        any = true;
                    }
                }
                if (any) continue;
                if (!inner.isEmpty()) continue;
                out.add(new Rect(left, top, rowW - 4, h, entry));
            } else {
                out.add(new Rect(left, top, rowW - 4, h, list.getClass().getName() + "#" + i));
            }
        }
    }

    private static boolean onScreen(int x, int y, int w, int h, GuiScreen s) {
        return w > 0 && h > 0 && x + w > 0 && y + h > 0 && x < s.width && y < s.height;
    }

    // ---- fields found by type, so the code needs no names (they differ in every loader's runtime) ----

    private static final Map<Class<?>, Map<Class<?>, List<Field>>> FIELDS = new HashMap<Class<?>, Map<Class<?>, List<Field>>>();

    private static List<Field> fields(Class<?> owner, Class<?> type) {
        Map<Class<?>, List<Field>> byType = FIELDS.get(owner);
        if (byType == null) FIELDS.put(owner, byType = new HashMap<Class<?>, List<Field>>());
        List<Field> list = byType.get(type);
        if (list == null) {
            list = new ArrayList<Field>();
            for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || !type.isAssignableFrom(f.getType())) continue;
                    try {
                        f.setAccessible(true);
                        list.add(f);
                    } catch (RuntimeException ignored) {
                        // skip it
                    }
                }
            }
            byType.put(type, list);
        }
        return list;
    }

    static <T> List<T> fieldsOfType(Object owner, Class<T> type) {
        List<T> out = new ArrayList<T>();
        if (owner == null) return out;
        for (Field f : fields(owner.getClass(), type)) {
            try {
                Object v = f.get(owner);
                if (v != null && !out.contains(v)) out.add(type.cast(v));
            } catch (IllegalAccessException ignored) {
                // skip it
            }
        }
        return out;
    }

    static <T> T fieldOfType(Object owner, Class<T> type) {
        List<T> all = fieldsOfType(owner, type);
        return all.isEmpty() ? null : all.get(0);
    }

    /** The text field being typed in, if any. */
    static GuiTextField focusedField(GuiScreen screen) {
        if (screen == null) return null;
        for (GuiTextField f : fieldsOfType(screen, GuiTextField.class)) if (f.isFocused() && f.getVisible()) return f;
        return null;
    }

    // ---- drawing ----

    void renderCursor() {
        if (!pointerMode()) {
            renderFocus();
            return;
        }
        client.glyphs.drawCursor(Synthetic.x(), Synthetic.y(), 16f);
    }

    private void renderFocus() {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0f : Math.min(0.1f, (now - lastFrameNanos) / 1e9f);
        lastFrameNanos = now;
        Rect r = focusRect;
        if (r == null) {
            snapFrame = true;
            return;
        }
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
        float pulse = 0.6f + 0.4f * (float) Math.sin(now / 1e9 * 3.2);
        Ui.roundOutline(x - 1, y - 1, w + 2, h + 2, Theme.fade(Theme.ACCENT, 0.25f + 0.25f * pulse));
        Ui.roundOutline(x, y, w, h, Theme.ACCENT);
        if (slot) {
            Ui.fill(x + 1, y + 1, x + w - 1, y + h - 1, Theme.fade(Theme.ACCENT, 0.18f));
        } else {
            Ui.fill(x + 1, y + 1, x + w - 1, y + 2, Theme.ACCENT);
            Ui.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, Theme.ACCENT);
            Ui.fill(x + 1, y + 2, x + 2, y + h - 2, Theme.ACCENT);
            Ui.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, Theme.ACCENT);
        }
    }

    /** Screens of this mod with pages that the bumpers switch. */
    interface Paged {
        void switchPage(int by);
    }
}
