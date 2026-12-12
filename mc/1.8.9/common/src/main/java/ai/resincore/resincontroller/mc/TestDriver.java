// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.binding.Action;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadBackend;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import ai.resincore.resincontroller.lwjgl2.TestWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Hands-free smoke test, on with {@code -Dresincontroller.test=true}: the game window is hidden, a scripted virtual
 * pad replaces the real ones, and a script plays through the features, logging PASS or FAIL for each check and saving
 * screenshots as {@code screenshots/resincontroller-*.png}. Quits when done.
 */
final class TestDriver {
    static final class ScriptedPad implements GamepadBackend {
        final GamepadState state = new GamepadState();
        final List<PadInfo> pads = Collections.singletonList(new PadInfo(0, "Scripted Test Pad", "030000005e040000ea02000000000000"));
        float maxRumble;

        @Override
        public String name() {
            return "scripted test pad";
        }

        @Override
        public List<PadInfo> pads() {
            return pads;
        }

        @Override
        public boolean read(int padId, GamepadState out) {
            out.copyFrom(state);
            return true;
        }

        @Override
        public void rumble(int padId, float low, float high) {
            maxRumble = Math.max(maxRumble, Math.max(low, high));
            if (low > 0f || high > 0f) Log.info(String.format(Locale.ROOT, "Test pad rumble %.2f / %.2f", low, high));
        }

        @Override
        public boolean canRumble(int padId) {
            return true;
        }
    }

    private interface Step {
        boolean run(int t);
    }

    private interface Check {
        boolean ok();
    }

    static boolean enabled() {
        return Boolean.getBoolean("resincontroller.test");
    }

    static void hideWindowSoon() {
        TestWindow.hideSoon();
    }

    private final ResinControllerClient client;
    private final Minecraft mc;
    private final ScriptedPad pad = new ScriptedPad();
    private final List<Step> steps = new ArrayList<Step>();
    private int index, ticks, passed, failed;
    private String pendingShot;
    private double savedX, savedY, savedZ;
    private float savedYaw, walkImpulse;
    private int savedInt;
    private Object savedObject;
    private boolean announcedHidden;

    TestDriver(ResinControllerClient client) {
        this.client = client;
        this.mc = client.mc;
        TestWindow.hideSoon();
        Log.info("Test: real gamepads seen by " + client.controllers.backend().name() + ": " + client.controllers.backend().pads());
        client.controllers.setBackend(pad);
        script();
    }

    private void script() {
        waitFor("title screen", 1200, new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiMainMenu;
            }
        });
        wait(20);
        tap(Button.DPAD_DOWN);
        wait(4);
        check("controller mode on after pad input", new Check() {
            public boolean ok() {
                return client.controllerMode();
            }
        });
        check("the selection is on a title button", new Check() {
            public boolean ok() {
                return client.screens.focus() instanceof GuiButton && buttonUnderPointer() == client.screens.focus();
            }
        });
        run(new Runnable() {
            public void run() {
                savedObject = client.screens.focus();
            }
        });
        hold(Axis.LEFT_Y, 1f, 3);
        wait(3);
        check("left stick moves the selection to another button", new Check() {
            public boolean ok() {
                Log.info("Test: selection " + describe(savedObject) + " -> " + describe(client.screens.focus()));
                return client.screens.focus() instanceof GuiButton && client.screens.focus() != savedObject
                        && buttonUnderPointer() == client.screens.focus();
            }
        });
        shot("0-title");
        run(new Runnable() {
            public void run() {
                Worlds.createTestWorld(mc);
            }
        });
        waitFor("in the world", 3000, new Check() {
            public boolean ok() {
                return mc.thePlayer != null && mc.theWorld != null && mc.currentScreen == null;
            }
        });
        wait(80);

        // Walking: left stick forward.
        run(new Runnable() {
            public void run() {
                savedX = mc.thePlayer.posX;
                savedZ = mc.thePlayer.posZ;
                walkImpulse = 0f;
            }
        });
        steps.add(new Step() {
            public boolean run(int t) {
                pad.state.setAxis(Axis.LEFT_Y, t >= 30 ? 0f : -1f);
                if (t > 2) walkImpulse = Math.max(walkImpulse, mc.thePlayer.movementInput.moveForward);
                return t >= 30;
            }
        });
        check("left stick walks", new Check() {
            public boolean ok() {
                double moved = Math.hypot(mc.thePlayer.posX - savedX, mc.thePlayer.posZ - savedZ);
                Log.info("Walked " + String.format(Locale.ROOT, "%.2f", moved) + " blocks, forward input " + walkImpulse);
                return moved > 2.0 && walkImpulse > 0.9f;
            }
        });
        run(new Runnable() {
            public void run() {
                savedYaw = mc.thePlayer.rotationYaw;
            }
        });
        hold(Axis.RIGHT_X, 1f, 10);
        check("right stick turns the camera", new Check() {
            public boolean ok() {
                return Math.abs(mc.thePlayer.rotationYaw - savedYaw) > 20f;
            }
        });
        run(new Runnable() {
            public void run() {
                savedY = mc.thePlayer.posY;
            }
        });
        press(Button.A, 3);
        wait(3);
        check("A jumps", new Check() {
            public boolean ok() {
                return mc.thePlayer.posY > savedY + 0.2;
            }
        });
        release(Button.A);
        wait(20);
        run(new Runnable() {
            public void run() {
                savedInt = mc.thePlayer.inventory.currentItem;
            }
        });
        tap(Button.RIGHT_BUMPER);
        check("RB selects the next hotbar slot", new Check() {
            public boolean ok() {
                return mc.thePlayer.inventory.currentItem == (savedInt + 1) % 9;
            }
        });
        shot("2-world");

        // Inventory with Y: creative tabs, snapping, back.
        tap(Button.Y);
        wait(5);
        check("Y opens the inventory", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiContainerCreative;
            }
        });
        run(new Runnable() {
            public void run() {
                savedInt = ((GuiContainerCreative) mc.currentScreen).getSelectedTabIndex();
            }
        });
        tap(Button.RIGHT_BUMPER);
        check("RB switches the creative tab", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiContainerCreative && ((GuiContainerCreative) mc.currentScreen).getSelectedTabIndex() != savedInt;
            }
        });
        tap(Button.DPAD_DOWN);
        tap(Button.DPAD_RIGHT);
        check("D-pad snaps onto a slot", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiContainer && Access.get().hoveredSlot((GuiContainer) mc.currentScreen) != null;
            }
        });
        shot("3-inventory");
        tap(Button.B);
        wait(3);
        check("B closes the inventory", new Check() {
            public boolean ok() {
                return mc.currentScreen == null;
            }
        });

        // Chat with the on-screen keyboard.
        tap(Button.DPAD_RIGHT);
        wait(5);
        check("D-pad right opens chat", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiChat;
            }
        });
        check("keyboard opens by itself in chat", new Check() {
            public boolean ok() {
                return client.keyboard.isOpen();
            }
        });
        language(KeyboardLayout.ENGLISH);
        select("h");
        tap(Button.A);
        select("i");
        tap(Button.A);
        tap(Button.LEFT_STICK);
        select("X");
        tap(Button.A);
        tap(Button.X);
        wait(2);
        check("typed \"hi\" through the keyboard (with shift and backspace)", new Check() {
            public boolean ok() {
                Log.info("Test: chat after typing hi: '" + chatText() + "'");
                return "hi".equals(chatText());
            }
        });
        tap(Button.LEFT_TRIGGER);
        check("LT changes the keyboard language", new Check() {
            public boolean ok() {
                Log.info("Test: keyboard language after LT: " + client.keyboard.layout.language());
                return client.keyboard.layout.language() != KeyboardLayout.ENGLISH;
            }
        });
        language(KeyboardLayout.THAI);
        tap(Button.X);
        tap(Button.X);
        select("\u0e01");
        tap(Button.A);
        select("\u0e32");
        tap(Button.A);
        wait(2);
        check("typed Thai with the Thai keyboard", new Check() {
            public boolean ok() {
                return "\u0e01\u0e32".equals(chatText());
            }
        });
        shot("4-keyboard-thai");
        language(KeyboardLayout.ENGLISH);
        tap(Button.X);
        tap(Button.X);
        run(new Runnable() {
            public void run() {
                Synthetic.type("/gam");
            }
        });
        wait(10);
        tap(Button.RIGHT_TRIGGER);
        wait(10);
        steps.add(new Step() {
            public boolean run(int t) {
                // The server answers the completion request a moment later; a second Tab takes the first match.
                if (t == 0 && !completed()) {
                    pad.state.set(Button.RIGHT_TRIGGER, true);
                }
                if (t == 3) pad.state.set(Button.RIGHT_TRIGGER, false);
                return t >= 12;
            }
        });
        check("RT presses Tab: the command is completed", new Check() {
            public boolean ok() {
                Log.info("Test: chat after Tab: " + chatText());
                return completed();
            }
        });
        shot("4-keyboard");
        tap(Button.B);
        check("B closes the keyboard", new Check() {
            public boolean ok() {
                return !client.keyboard.isOpen() && mc.currentScreen instanceof GuiChat;
            }
        });
        tap(Button.B);
        wait(3);
        check("B closes chat", new Check() {
            public boolean ok() {
                return mc.currentScreen == null;
            }
        });

        // Pause menu.
        tap(Button.START);
        wait(3);
        check("START pauses", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiIngameMenu;
            }
        });
        check("pause menu has the Controller button", new Check() {
            public boolean ok() {
                return findButton(mc.currentScreen, ResinControllerClient.PAUSE_BUTTON) != null;
            }
        });
        shot("5-pause");
        tap(Button.START);
        wait(3);
        check("START resumes", new Check() {
            public boolean ok() {
                return mc.currentScreen == null;
            }
        });

        // Sneak set to toggle.
        run(new Runnable() {
            public void run() {
                client.config.sneakToggle = true;
            }
        });
        tap(Button.B);
        wait(3);
        check("toggle sneak stays on after the button is let go", new Check() {
            public boolean ok() {
                return mc.thePlayer.isSneaking();
            }
        });
        tap(Button.B);
        wait(3);
        check("the next press stands up", new Check() {
            public boolean ok() {
                return !mc.thePlayer.isSneaking();
            }
        });
        run(new Runnable() {
            public void run() {
                client.config.sneakToggle = false;
            }
        });

        // Options gets a Controller... button clear of the others.
        run(new Runnable() {
            public void run() {
                mc.displayGuiScreen(new GuiOptions(null, mc.gameSettings));
            }
        });
        wait(10);
        shot("6-options");
        check("Options has a Controller... button clear of the others", new Check() {
            public boolean ok() {
                GuiScreen s = mc.currentScreen;
                GuiButton ours = findButton(s, ResinControllerClient.OPTIONS_BUTTON);
                if (!(s instanceof GuiOptions) || ours == null) return false;
                for (GuiButton b : Access.get().buttons(s)) {
                    if (b != ours && b.visible && Versioned.x(b) < Versioned.x(ours) + Versioned.w(ours) && Versioned.x(ours) < Versioned.x(b) + Versioned.w(b)
                            && Versioned.y(b) < Versioned.y(ours) + Versioned.h(ours) && Versioned.y(ours) < Versioned.y(b) + Versioned.h(b)) return false;
                }
                return true;
            }
        });

        // Settings and rebinding.
        run(new Runnable() {
            public void run() {
                mc.displayGuiScreen(new ControllerSettingsScreen(null));
            }
        });
        wait(10);
        shot("6-settings");
        tap(Button.RIGHT_BUMPER);
        wait(3);
        check("RB switches the settings page", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof ControllerSettingsScreen && ((ControllerSettingsScreen) mc.currentScreen).page() == 1;
            }
        });
        shot("6-settings-menus");
        run(new Runnable() {
            public void run() {
                mc.displayGuiScreen(new BindingsScreen(null));
            }
        });
        wait(10);
        run(new Runnable() {
            public void run() {
                ((BindingsScreen) mc.currentScreen).listen(Action.JUMP);
            }
        });
        wait(2);
        shot("7-bindings-listening");
        tap(Button.LEFT_BUMPER);
        check("rebinding puts Jump on LB", new Check() {
            public boolean ok() {
                return client.config.bindings.get(Action.JUMP) == Button.LEFT_BUMPER;
            }
        });
        check("LB now conflicts with Hotbar previous", new Check() {
            public boolean ok() {
                return client.config.bindings.conflicts(Action.JUMP).contains(Action.HOTBAR_PREVIOUS);
            }
        });
        wait(5);
        shot("8-bindings");
        run(new Runnable() {
            public void run() {
                client.config.bindings.set(Action.JUMP, Action.JUMP.defaultButton);
                mc.displayGuiScreen(null);
            }
        });
        wait(10);

        // Rumble on damage: survival, then hurt.
        command("/gamemode survival");
        wait(20);
        command(Worlds.HURT_COMMAND);
        wait(20);
        check("taking damage rumbles", new Check() {
            public boolean ok() {
                return pad.maxRumble > 0.3f;
            }
        });

        // Quick move in the survival inventory.
        command("/clear");
        wait(5);
        command("/give @p minecraft:stone 8");
        wait(10);
        tap(Button.Y);
        wait(5);
        check("Y opens the survival inventory", new Check() {
            public boolean ok() {
                return mc.currentScreen instanceof GuiInventory;
            }
        });
        run(new Runnable() {
            public void run() {
                GuiContainer s = (GuiContainer) mc.currentScreen;
                for (Slot slot : s.inventorySlots.inventorySlots) {
                    if (slot.inventory == mc.thePlayer.inventory && slot.getStack() != null && slot.getStack().getItem() == Worlds.stone()) {
                        client.screens.moveTo(Access.get().guiLeft(s) + Versioned.slotX(slot) + 8, Access.get().guiTop(s) + Versioned.slotY(slot) + 8);
                    }
                }
            }
        });
        wait(3);
        tap(Button.Y);
        wait(5);
        check("Y quick-moves the hovered stack", new Check() {
            public boolean ok() {
                return Worlds.isEmpty(mc.thePlayer.inventory.getStackInSlot(0)) && Worlds.count(mc.thePlayer, Worlds.stone()) == 8;
            }
        });
        tap(Button.B);
        wait(5);

        run(new Runnable() {
            public void run() {
                Log.info("Test summary: " + passed + " passed, " + failed + " failed");
                mc.shutdown();
            }
        });
    }

    // ---- script building blocks ----

    private void run(final Runnable r) {
        steps.add(new Step() {
            public boolean run(int t) {
                r.run();
                return true;
            }
        });
    }

    private void command(final String c) {
        run(new Runnable() {
            public void run() {
                mc.thePlayer.sendChatMessage(c);
            }
        });
    }

    private void language(final KeyboardLayout l) {
        run(new Runnable() {
            public void run() {
                client.keyboard.layout.setLanguage(l);
            }
        });
    }

    private void select(final String c) {
        run(new Runnable() {
            public void run() {
                client.keyboard.layout.selectChar(c);
            }
        });
    }

    private void wait(final int n) {
        steps.add(new Step() {
            public boolean run(int t) {
                return t >= n;
            }
        });
    }

    private void waitFor(final String what, final int timeout, final Check cond) {
        steps.add(new Step() {
            public boolean run(int t) {
                if (cond.ok()) return true;
                if (t >= timeout) {
                    fail("timed out waiting for " + what);
                    return true;
                }
                return false;
            }
        });
    }

    private void check(final String what, final Check cond) {
        steps.add(new Step() {
            public boolean run(int t) {
                boolean ok;
                try {
                    ok = cond.ok();
                } catch (RuntimeException e) {
                    Log.warn("Test check threw: " + what, e);
                    ok = false;
                }
                if (ok) {
                    passed++;
                    Log.info("Test PASS: " + what);
                } else {
                    fail(what);
                }
                return true;
            }
        });
    }

    private int frames, framesAtTick;

    private void fail(String what) {
        failed++;
        Log.info("Test FAIL: " + what + " (screen " + (mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName()) + ")");
    }

    private void press(final Button b, final int n) {
        steps.add(new Step() {
            public boolean run(int t) {
                pad.state.set(b, true);
                return t >= n;
            }
        });
    }

    private void release(final Button b) {
        run(new Runnable() {
            public void run() {
                pad.state.set(b, false);
            }
        });
    }

    private void tap(Button b) {
        press(b, 3);
        release(b);
        wait(3);
    }

    private void hold(final Axis a, final float v, final int n) {
        steps.add(new Step() {
            public boolean run(int t) {
                pad.state.setAxis(a, t >= n ? 0f : v);
                return t >= n;
            }
        });
    }

    private void shot(final String name) {
        run(new Runnable() {
            public void run() {
                pendingShot = name;
            }
        });
        wait(2);
    }

    // ---- hooks ----

    void beforeFrame() {
        frames++;
        // The watcher keeps the window hidden; say once that it is.
        if (!announcedHidden && !TestWindow.visible()) {
            announcedHidden = true;
            Log.info("Test: game window is hidden");
        }
    }

    void tick() {
        if (index >= steps.size()) return;
        // Several ticks can run between two frames when the game catches up; the controller is read once a frame,
        // so a step only moves on after a frame has seen the pad.
        if (frames == framesAtTick) return;
        framesAtTick = frames;
        boolean done;
        try {
            done = steps.get(index).run(ticks++);
        } catch (RuntimeException e) {
            Log.warn("Test step " + index + " threw", e);
            fail("step " + index + " threw " + e);
            done = true;
        }
        if (done) {
            index++;
            ticks = 0;
        }
    }

    void afterFrame() {
        if (pendingShot == null) return;
        String name = "resincontroller-" + pendingShot + ".png";
        pendingShot = null;
        Log.info("Test screenshot: " + Worlds.screenshot(mc, name));
    }

    // ---- helpers ----

    private static String describe(Object o) {
        return o instanceof GuiButton ? "'" + ((GuiButton) o).displayString + "'" : String.valueOf(o);
    }

    private GuiButton buttonUnderPointer() {
        GuiScreen s = mc.currentScreen;
        if (s == null) return null;
        float x = Synthetic.x(), y = Synthetic.y();
        for (GuiButton b : Access.get().buttons(s)) {
            if (b.visible && x >= Versioned.x(b) && y >= Versioned.y(b) && x < Versioned.x(b) + Versioned.w(b) && y < Versioned.y(b) + Versioned.h(b)) return b;
        }
        return null;
    }

    private static GuiButton findButton(GuiScreen s, int id) {
        if (s == null) return null;
        for (GuiButton b : Access.get().buttons(s)) if (b.id == id) return b;
        return null;
    }

    private String chatText() {
        if (!(mc.currentScreen instanceof GuiChat)) return null;
        GuiTextField f = ScreenInput.fieldOfType(mc.currentScreen, GuiTextField.class);
        return f == null ? null : f.getText();
    }

    private boolean completed() {
        String s = chatText();
        return s != null && s.startsWith("/game") && s.length() > "/gam".length() + 2;
    }
}
