// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core;

import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GlyphStyle;
import ai.resincore.resincontroller.core.config.GuideLayout;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.ButtonTracker;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadType;
import ai.resincore.resincontroller.core.input.StickMath;
import ai.resincore.resincontroller.core.ui.Direction;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import ai.resincore.resincontroller.core.ui.OnScreenKeyboard;
import ai.resincore.resincontroller.core.ui.Rect;
import ai.resincore.resincontroller.core.ui.Snap;
import ai.resincore.resincontroller.core.ui.StickRepeat;
import ai.resincore.resincontroller.core.ui.VirtualCursor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    private static final long MS = 1_000_000L;

    @Test
    void padTypeFromGuid() {
        // SDL-style GUIDs: bus 0x0003, then vendor and product little-endian.
        assertEquals(PadType.PLAYSTATION, PadType.detect("030000004c050000e60c000000000000", "Unknown"));
        assertEquals(PadType.XBOX, PadType.detect("030000005e040000ea02000000000000", "Unknown"));
        assertEquals(PadType.NINTENDO, PadType.detect("030000007e0500000920000000000000", "Unknown"));
        assertEquals(PadType.XBOX, PadType.detect("78696e70757401000000000000000000", "XInput Gamepad (GLFW)"));
        assertEquals(PadType.GENERIC, PadType.detect("03000000790000000600000000000000", "USB gamepad"));
        assertEquals(PadType.PLAYSTATION, PadType.detect("", "PS4 Controller"));
        assertEquals(0x054c, PadType.vendorId("030000004c050000e60c000000000000"));
        assertEquals(0x0ce6, PadType.productId("030000004c050000e60c000000000000"));
    }

    @Test
    void deadzoneIsRadialAndRescaled() {
        float[] out = new float[2];
        StickMath.shape(0.1f, 0.1f, 0.15f, 1f, out);
        assertEquals(0f, out[0]);
        StickMath.shape(1f, 0f, 0.15f, 1f, out);
        assertEquals(1f, out[0], 1e-5);
        StickMath.shape(0.575f, 0f, 0.15f, 1f, out);
        assertEquals(0.5f, out[0], 1e-3);
        StickMath.shape(0.575f, 0f, 0.15f, 2f, out);
        assertEquals(0.25f, out[0], 1e-3);
        // Diagonals keep their direction.
        StickMath.shape(0.7f, 0.7f, 0.15f, 1f, out);
        assertEquals(out[0], out[1], 1e-6);
    }

    @Test
    void trackerPressReleaseRepeatAndBlock() {
        ButtonTracker t = new ButtonTracker();
        GamepadState s = new GamepadState();
        t.update(s, 0.4f, 0);
        s.set(Button.A, true);
        t.update(s, 0.4f, 10 * MS);
        assertTrue(t.pressed(Button.A));
        assertTrue(t.repeat(Button.A, 300, 80));
        t.update(s, 0.4f, 200 * MS);
        assertFalse(t.pressed(Button.A));
        assertFalse(t.repeat(Button.A, 300, 80));
        t.update(s, 0.4f, 320 * MS);
        assertTrue(t.repeat(Button.A, 300, 80));
        t.update(s, 0.4f, 330 * MS);
        assertFalse(t.repeat(Button.A, 300, 80));
        t.update(s, 0.4f, 410 * MS);
        assertTrue(t.repeat(Button.A, 300, 80));
        t.blockHeld();
        assertFalse(t.down(Button.A));
        s.set(Button.A, false);
        t.update(s, 0.4f, 420 * MS);
        assertTrue(t.released(Button.A));
        s.set(Button.A, true);
        t.update(s, 0.4f, 430 * MS);
        assertTrue(t.pressed(Button.A), "block ends on release");
        // Triggers count as buttons past the threshold.
        s.set(Button.A, false);
        s.setTrigger(ai.resincore.resincontroller.core.input.Axis.RIGHT_TRIGGER, 0.5f);
        t.update(s, 0.4f, 440 * MS);
        assertTrue(t.pressed(Button.RIGHT_TRIGGER));
        assertEquals(Button.RIGHT_TRIGGER, t.firstPressed());
    }

    @Test
    void bindingsSaveOnlyChangesAndFindConflicts() {
        Bindings b = new Bindings();
        assertEquals(Button.A, b.get(Action.JUMP));
        b.set(Action.JUMP, Button.Y);
        b.set(Action.DROP, null);
        assertEquals(Arrays.asList(Action.INVENTORY), b.conflicts(Action.JUMP));
        assertTrue(b.conflicts(Action.CLICK).isEmpty(), "other contexts don't conflict");
        Properties p = new Properties();
        b.save(p);
        assertEquals(2, p.size());
        assertEquals("y", p.getProperty("bind.jump"));
        assertEquals("none", p.getProperty("bind.drop"));
        Bindings back = new Bindings();
        back.load(p);
        assertEquals(Button.Y, back.get(Action.JUMP));
        assertNull(back.get(Action.DROP));
        assertEquals(Button.B, back.get(Action.SNEAK));
    }

    @Test
    void defaultBindingsHaveNoConflicts() {
        Bindings b = new Bindings();
        for (Action a : Action.values()) assertTrue(b.conflicts(a).isEmpty(), a + " conflicts with " + b.conflicts(a));
        for (Context c : Context.values()) assertFalse(Action.in(c).isEmpty());
    }

    @Test
    void configRoundTrip(@TempDir Path dir) {
        Path file = dir.resolve("resincontroller.properties");
        Config c = new Config();
        c.lookSensitivity = 1.7f;
        c.invertY = true;
        c.glyphs = GlyphStyle.PLAYSTATION;
        c.bindings.set(Action.ATTACK, Button.RIGHT_BUMPER);
        c.save(file);
        Config d = Config.load(file);
        assertEquals(1.7f, d.lookSensitivity);
        assertTrue(d.invertY);
        assertEquals(GlyphStyle.PLAYSTATION, d.glyphs);
        assertEquals(Button.RIGHT_BUMPER, d.bindings.get(Action.ATTACK));
        assertEquals(PadType.NINTENDO, GlyphStyle.AUTO.resolve(PadType.NINTENDO));
    }

    @Test
    void snapPrefersTargetsInLine() {
        // A 3x3 grid of 16px slots 18px apart, like an inventory.
        List<Rect> grid = new ArrayList<Rect>();
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) grid.add(new Rect(c * 18, r * 18, 16, 16, r * 3 + c));
        // From the middle slot.
        assertEquals(5, grid.get(Snap.pick(grid, 26, 26, Direction.RIGHT)).tag);
        assertEquals(3, grid.get(Snap.pick(grid, 26, 26, Direction.LEFT)).tag);
        assertEquals(1, grid.get(Snap.pick(grid, 26, 26, Direction.UP)).tag);
        assertEquals(7, grid.get(Snap.pick(grid, 26, 26, Direction.DOWN)).tag);
        // Nothing further right of the right column.
        assertEquals(-1, Snap.pick(grid, 44, 26, Direction.RIGHT));
        // A wide button under a slot is reached even though its centre is off to the side.
        List<Rect> mixed = new ArrayList<Rect>(grid);
        mixed.add(new Rect(-100, 80, 300, 20, "wide"));
        mixed.add(new Rect(100, 60, 16, 16, "far side"));
        assertEquals("wide", mixed.get(Snap.pick(mixed, 8, 44, Direction.DOWN)).tag);
        assertEquals(4, grid.get(Snap.nearest(grid, 27, 25)).tag);
    }

    @Test
    void cursorMovesAndStaysOnScreen() {
        VirtualCursor c = new VirtualCursor();
        c.set(100, 100);
        assertFalse(c.move(0, 0, 0.016f, 1f, 400, 300));
        assertTrue(c.move(1f, 0, 0.1f, 1f, 400, 300));
        assertEquals(124f, c.x(), 0.5f);
        for (int i = 0; i < 100; i++) c.move(1f, 1f, 0.1f, 1f, 400, 300);
        assertEquals(399f, c.x());
        assertEquals(299f, c.y());
    }

    @Test
    void keyboardTypesShiftsAndNavigates() {
        OnScreenKeyboard k = new OnScreenKeyboard();
        assertEquals("q", k.label(k.selected()));
        assertEquals("q", k.press().text);
        k.move(Direction.RIGHT);
        assertEquals("w", k.press().text);
        k.move(Direction.LEFT);
        k.move(Direction.LEFT);
        assertEquals("p", k.label(k.selected()), "left wraps around the row");
        k.toggleShift();
        assertEquals("P", k.press().text);
        assertEquals("p", k.press().text, "one shift is one capital");
        k.toggleShift();
        k.toggleShift();
        assertEquals("P", k.press().text);
        assertEquals("P", k.press().text, "twice is caps lock");
        k.toggleShift();
        assertTrue(k.selectChar("m"));
        k.move(Direction.DOWN);
        assertEquals(OnScreenKeyboard.Kind.SPACE, k.selected().kind, "m sits above the space bar");
        assertEquals(" ", k.press().text);
        k.move(Direction.DOWN);
        assertEquals(0, k.rows().indexOf(k.rows().get(0)));
        assertTrue(k.selectChar("1"));
        k.toggleSymbols();
        assertTrue(k.selectChar("@"));
        assertEquals("@", k.press().text);
    }

    @Test
    void laneKeepsTheColumnThroughWideButtons() {
        // The pause screen: a wide button over a pair, then a wide button again.
        List<Rect> pause = new ArrayList<Rect>();
        pause.add(new Rect(0, 0, 204, 20, "back"));
        pause.add(new Rect(0, 24, 98, 20, "left"));
        pause.add(new Rect(106, 24, 98, 20, "right"));
        pause.add(new Rect(0, 48, 204, 20, "quit"));
        Snap.Lane lane = new Snap.Lane();
        Rect at = pause.get(2);
        at = step(pause, lane, at, Direction.UP);
        assertEquals("back", at.tag);
        at = step(pause, lane, at, Direction.DOWN);
        assertEquals("right", at.tag, "up then down comes back to the right-hand button");
        at = step(pause, lane, at, Direction.DOWN);
        at = step(pause, lane, at, Direction.UP);
        assertEquals("right", at.tag, "and so does down then up");
        // A sideways move starts a new column.
        at = step(pause, lane, at, Direction.LEFT);
        at = step(pause, lane, at, Direction.UP);
        at = step(pause, lane, at, Direction.DOWN);
        assertEquals("left", at.tag);
    }

    private static Rect step(List<Rect> targets, Snap.Lane lane, Rect at, Direction d) {
        float[] o = lane.origin(at, d);
        Rect next = targets.get(Snap.pick(targets, o[0], o[1], d));
        lane.moved(o, next, d);
        return next;
    }

    @Test
    void keyboardLanguages() {
        OnScreenKeyboard k = new OnScreenKeyboard();
        float w = k.width();
        k.setLanguage(KeyboardLayout.THAI);
        assertEquals(w, k.width(), "switching language keeps the size");
        assertTrue(k.selectChar("ก"));
        assertEquals("ก", k.press().text);
        k.toggleShift();
        assertEquals("ฏ", k.label(k.selected()));
        assertEquals("ก", k.alternate(k.selected()), "the plain character shows in the corner while shifted");
        k.toggleShift();
        k.toggleShift();
        assertTrue(k.selectChar("ๆ"));
        k.move(Direction.UP);
        assertEquals("ๅ", k.label(k.selected()));
        assertEquals(KeyboardLayout.THAI, KeyboardLayout.forLanguage("th_th"));
        assertEquals(KeyboardLayout.THAI, KeyboardLayout.forWindowsLanguage(0x041E));
        assertEquals(KeyboardLayout.FRENCH, KeyboardLayout.forWindowsLanguage(0x040C));
        assertNull(KeyboardLayout.forWindowsLanguage(0x0C0C), "Canadian French types on QWERTY");
        assertNull(KeyboardLayout.forLanguage("ja_jp"));
        for (KeyboardLayout l : KeyboardLayout.ALL) {
            k.setLanguage(l);
            for (java.util.List<OnScreenKeyboard.Key> row : k.rows()) {
                OnScreenKeyboard.Key last = row.get(row.size() - 1);
                assertTrue(last.x + last.width <= k.width() + 0.001f, l + " fits");
            }
        }
    }

    @Test
    void stickRepeatsMenuMoves() {
        StickRepeat s = new StickRepeat();
        assertNull(s.update(0.3f, 0f, 0), "inside the threshold");
        assertEquals(Direction.DOWN, s.update(0.1f, 0.7f, 0), "first push moves at once");
        assertNull(s.update(0.1f, 0.7f, 100), "then waits");
        assertEquals(Direction.DOWN, s.update(0.1f, 0.7f, 330), "then repeats");
        assertNull(s.update(0.1f, 0.7f, 400));
        assertEquals(Direction.DOWN, s.update(0f, 1f, 470), "full tilt repeats faster");
        assertNull(s.update(0f, 0.4f, 480), "held a little under the engage threshold: no new press");
        assertNull(s.update(0f, 0.2f, 490), "let go");
        assertEquals(Direction.LEFT, s.update(-0.8f, 0.1f, 500));
        s.reset();
        assertEquals(Direction.LEFT, s.update(-0.8f, 0.1f, 510), "reset starts over");
    }

    @Test
    void guideSplitsLikeTheController(@TempDir Path dir) {
        assertEquals(0, GuideLayout.SPLIT.side(Button.LEFT_TRIGGER));
        assertEquals(0, GuideLayout.SPLIT.side(Button.LEFT_STICK));
        assertEquals(1, GuideLayout.SPLIT.side(Button.RIGHT_TRIGGER));
        assertEquals(1, GuideLayout.SPLIT.side(Button.A));
        assertEquals(0, GuideLayout.LEFT.side(Button.A), "one side takes everything");
        assertEquals(1, GuideLayout.RIGHT.side(Button.LEFT_TRIGGER));
        assertEquals(4, GuideLayout.place(0f, 400, 100, 4), "against the start edge");
        assertEquals(296, GuideLayout.place(1f, 400, 100, 4), "against the end edge");
        assertEquals(0.5f, GuideLayout.frac(GuideLayout.place(0.5f, 400, 100, 4), 400, 100, 4), 0.01f);
        Config c = new Config();
        c.guideLayout = GuideLayout.RIGHT;
        c.guideScale = 1.5f;
        c.guideRightY = 0.2f;
        c.save(dir.resolve("c.properties"));
        Config back = Config.load(dir.resolve("c.properties"));
        assertEquals(GuideLayout.RIGHT, back.guideLayout);
        assertEquals(1.5f, back.guideScale, 0.001f);
        assertEquals(0.2f, back.guideRightY, 0.001f);
        back.resetGuidePlace();
        assertEquals(GuideLayout.SPLIT, back.guideLayout);
        assertEquals(1f, back.guideScale, 0.001f);
    }
}
