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
import ai.resincore.resincontroller.mc.mixin.AbstractContainerScreenAccessor;
import ai.resincore.resincontroller.mc.mixin.CreativeModeInventoryScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Hands-free smoke test, on with {@code -Dresincontroller.test=true}: the game window is hidden, a scripted virtual
 * pad replaces the real ones, and a script plays through the features, logging PASS or FAIL for each check and saving
 * screenshots as {@code screenshots/resincontroller-*.png}. Quits when done.
 */
final class TestDriver {
    /** A virtual pad whose state the script sets. */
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
            if (low > 0f || high > 0f) Log.info(String.format(java.util.Locale.ROOT, "Test pad rumble %.2f / %.2f", low, high));
        }

        @Override
        public boolean canRumble(int padId) {
            return true;
        }
    }

    /** One step of the script; returns true when finished. {@code t} counts ticks from the step's start. */
    private interface Step {
        boolean run(int t);
    }

    static boolean enabled() {
        return Boolean.getBoolean("resincontroller.test");
    }

    private final ResinControllerClient client;
    private final Minecraft mc;
    private final ScriptedPad pad = new ScriptedPad();
    private final List<Step> steps = new ArrayList<Step>();
    private int index, ticks, passed, failed;
    private String pendingShot;
    private Vec3 savedPos;
    private float savedYaw;
    private int savedInt;
    private Object savedObject;

    TestDriver(ResinControllerClient client) {
        this.client = client;
        this.mc = client.mc;
        // Probe the real backend once, so the log shows GLFW and XInput working, then take over with the script.
        Log.info("Test: real gamepads seen by " + client.controllers.backend().name() + ": " + client.controllers.backend().pads());
        client.controllers.setBackend(pad);
        script();
    }

    private void script() {
        // Title screen: the pad wakes controller mode, the D-pad snaps the cursor to a button.
        // A loaded machine can take over a minute to load resources: wait up to two minutes of ticks.
        waitFor("title screen", 2400, () -> mc.screen instanceof TitleScreen && mc.getOverlay() == null);
        wait(20);
        tap(Button.DPAD_DOWN);
        wait(4);
        check("controller mode on after pad input", () -> client.controllerMode());
        check("cursor snapped onto a title button", () -> widgetUnderCursor() != null);
        // Menus are driven by selection, not a pointer: the left stick jumps to the next button up.
        // 1.16.5 greys out Multiplayer and Realms without a signed-in account (as in the dev run), so the D-pad lands on
        // the bottom row (Options) and only up leads anywhere; with them active it goes from Multiplayer to Singleplayer.
        run(() -> savedObject = client.screens.focus());
        hold(Axis.LEFT_Y, -1f, 3);
        wait(3);
        run(() -> Log.info("Test: selection " + describe(savedObject) + " -> " + describe(client.screens.focus()) + ", under cursor " + describe(widgetUnderCursor())));
        check("left stick moves the selection to another button",
                () -> client.screens.focus() instanceof AbstractWidget && client.screens.focus() != savedObject && widgetUnderCursor() == client.screens.focus());
        shot("0-title");
        run(() -> {
            mc.setScreen(CreateWorldScreen.create(mc.screen));
        });
        waitFor("create world screen", 200, () -> mc.screen instanceof CreateWorldScreen);
        wait(10);
        run(() -> {
            ai.resincore.resincontroller.mc.mixin.CreateWorldScreenInvoker s = (ai.resincore.resincontroller.mc.mixin.CreateWorldScreenInvoker) mc.screen;
            s.resincontroller$getNameEdit().setValue("Resin Controller Test");
            // Survival, hardcore, creative: the game mode button cycles through them. 1.16.5 has no cycle button
            // value to read; the button's text names the mode by its translation key.
            net.minecraft.client.gui.components.Button mode = s.resincontroller$getModeButton();
            for (int i = 0; i < 4 && !mode.getMessage().toString().contains("selectWorld.gameMode.creative"); i++) mode.onPress();
        });
        // Before 1.19.4 world creation has no tabs, so there is no tab bar for the bumpers to switch.
        shot("1-create-world");
        run(this::chooseSuperflat);
        run(() -> ((ai.resincore.resincontroller.mc.mixin.CreateWorldScreenInvoker) mc.screen).resincontroller$onCreate());
        waitFor("in the world", 2400, () -> mc.player != null && mc.level != null && mc.screen == null);
        wait(80);

        // Walking: left stick forward.
        run(() -> savedPos = mc.player.position());
        run(() -> walkImpulse = 0f);
        steps.add(t -> {
            pad.state.setAxis(Axis.LEFT_Y, t >= 30 ? 0f : -1f);
            if (t > 2) walkImpulse = Math.max(walkImpulse, mc.player.input.forwardImpulse);
            return t >= 30;
        });
        // The test world is superflat, so nothing is in the way.
        check("left stick walks", () -> {
            double moved = mc.player.position().distanceTo(savedPos);
            Log.info("Walked " + String.format(java.util.Locale.ROOT, "%.2f", moved) + " blocks, forward input " + walkImpulse);
            return moved > 2.0 && walkImpulse > 0.9f;
        });
        // Camera: right stick right.
        run(() -> savedYaw = mc.player.yRot);
        hold(Axis.RIGHT_X, 1f, 10);
        check("right stick turns the camera", () -> Math.abs(mc.player.yRot - savedYaw) > 20f);
        // Jump with A.
        run(() -> savedPos = mc.player.position());
        press(Button.A, 3);
        wait(3);
        check("A jumps", () -> mc.player.position().y > savedPos.y + 0.2);
        release(Button.A);
        wait(20);
        // Hotbar on RB.
        run(() -> savedInt = mc.player.inventory.selected);
        tap(Button.RIGHT_BUMPER);
        check("RB selects the next hotbar slot", () -> mc.player.inventory.selected == (savedInt + 1) % 9);
        shot("2-world");

        // Inventory with Y: snapping, tabs, back.
        tap(Button.Y);
        wait(5);
        check("Y opens the inventory", () -> mc.screen instanceof CreativeModeInventoryScreen);
        run(() -> savedInt = CreativeModeInventoryScreenAccessor.resincontroller$getSelectedTab());
        tap(Button.RIGHT_BUMPER);
        check("RB switches the creative tab", () -> CreativeModeInventoryScreenAccessor.resincontroller$getSelectedTab() != savedInt);
        tap(Button.DPAD_DOWN);
        tap(Button.DPAD_RIGHT);
        check("D-pad snaps onto a slot", () -> mc.screen instanceof CreativeModeInventoryScreen
                && ((AbstractContainerScreenAccessor) mc.screen).resincontroller$getHoveredSlot() != null);
        shot("3-inventory");
        tap(Button.B);
        wait(3);
        check("B closes the inventory", () -> mc.screen == null);

        // Chat with the on-screen keyboard: type "hi".
        tap(Button.DPAD_RIGHT);
        wait(5);
        check("D-pad right opens chat", () -> mc.screen instanceof ChatScreen);
        check("keyboard opens by itself in chat", () -> client.keyboard.isOpen());
        // The test types English, whatever language this Windows uses.
        run(() -> client.keyboard.layout.setLanguage(KeyboardLayout.ENGLISH));
        run(() -> client.keyboard.layout.selectChar("h"));
        tap(Button.A);
        run(() -> client.keyboard.layout.selectChar("j"));
        tap(Button.DPAD_RIGHT);
        tap(Button.DPAD_UP);
        tap(Button.DPAD_DOWN);
        run(() -> Log.info("Test: keyboard key after j, right, up, down: " + client.keyboard.layout.label(client.keyboard.layout.selected())));
        run(() -> client.keyboard.layout.selectChar("i"));
        tap(Button.A);
        tap(Button.LEFT_STICK);
        run(() -> client.keyboard.layout.selectChar("X"));
        tap(Button.A);
        tap(Button.X);
        check("typed \"hi\" through the keyboard (with shift and backspace)", () -> "hi".equals(chatText()));
        run(() -> Log.info("Test: chat after typing hi: '" + chatText() + "'"));
        // LT changes the keyboard's language; Thai types Thai.
        tap(Button.LEFT_TRIGGER);
        run(() -> Log.info("Test: keyboard language after LT: " + client.keyboard.layout.language()));
        check("LT changes the keyboard language", () -> client.keyboard.layout.language() != KeyboardLayout.ENGLISH);
        run(() -> client.keyboard.layout.setLanguage(KeyboardLayout.THAI));
        tap(Button.X);
        tap(Button.X);
        run(() -> client.keyboard.layout.selectChar("ก"));
        tap(Button.A);
        run(() -> client.keyboard.layout.selectChar("า"));
        tap(Button.A);
        check("typed Thai with the Thai keyboard", () -> "กา".equals(chatText()));
        shot("4-keyboard-thai");
        wait(5);
        run(() -> client.keyboard.layout.setLanguage(KeyboardLayout.ENGLISH));
        // Tab on the keyboard (RT) completes commands.
        tap(Button.X);
        tap(Button.X);
        run(() -> Synthetic.type("/gam"));
        wait(10);
        tap(Button.RIGHT_TRIGGER);
        wait(3);
        run(() -> Log.info("Test: chat after Tab: " + chatText()));
        check("RT presses Tab: the command is completed", () -> chatText().startsWith("/game") && chatText().length() > "/gam".length() + 2);
        shot("4-keyboard");
        tap(Button.B);
        check("B closes the keyboard", () -> !client.keyboard.isOpen() && mc.screen instanceof ChatScreen);
        // The first B closes the command suggestions (as Escape does), the next one chat.
        tap(Button.B);
        tap(Button.B);
        wait(3);
        check("B closes chat", () -> mc.screen == null);

        // Pause menu: START opens it, it has the Controller button, START closes it.
        tap(Button.START);
        wait(3);
        check("START pauses", () -> mc.screen instanceof PauseScreen);
        check("pause menu has the Controller button", () -> mc.screen != null && hasControllerButton(mc.screen));
        shot("5-pause");
        tap(Button.START);
        wait(3);
        check("START resumes", () -> mc.screen == null);

        // Sneak set to toggle: one press keeps sneaking, the next one stands up.
        run(() -> client.config.sneakToggle = true);
        tap(Button.B);
        wait(3);
        check("toggle sneak stays on after the button is let go", () -> mc.player.isShiftKeyDown());
        tap(Button.B);
        wait(3);
        check("the next press stands up", () -> !mc.player.isShiftKeyDown());
        run(() -> client.config.sneakToggle = false);
        // The guide with a button held: its glyph shows pressed.
        press(Button.B, 4);
        shot("2-guide-pressed");
        release(Button.B);
        wait(3);

        // The stream overlay: off at first; turned on, it shows the pad live and counts presses.
        check("the stream overlay starts off", () -> !client.config.streamOverlay && !client.config.streamCounter);
        run(() -> {
            client.config.streamOverlay = true;
            client.config.streamCounter = true;
            client.config.streamCounterEach = true;
            client.config.streamPressFx = true;
            client.stream.counter.reset();
        });
        wait(2);
        // Long presses: the hidden test window draws few frames, and presses are read once a frame.
        for (int i = 0; i < 2; i++) {
            press(Button.A, 8);
            release(Button.A);
            wait(8);
        }
        check("the stream overlay counts presses", () -> client.stream.counter.count(Button.A) == 2);
        run(() -> {
            pad.state.setAxis(Axis.LEFT_X, 0.8f);
            pad.state.setTrigger(Axis.RIGHT_TRIGGER, 0.6f);
        });
        // Shot soon after the press, so the press effect is still on.
        press(Button.B, 2);
        shot("2-stream");
        release(Button.B);
        run(() -> {
            pad.state.setAxis(Axis.LEFT_X, 0f);
            pad.state.setTrigger(Axis.RIGHT_TRIGGER, 0f);
        });
        wait(3);
        // Its settings screen, with the white controller in the retro look.
        run(() -> {
            client.config.streamSkin = "white";
            client.config.streamLook = "retro";
            mc.setScreen(new StreamScreen(null));
        });
        wait(10);
        shot("6-stream");
        run(() -> {
            mc.setScreen(null);
            client.config.streamOverlay = false;
            client.config.streamCounter = false;
            client.config.streamCounterEach = false;
            client.config.streamPressFx = false;
            client.config.streamSkin = "dark";
            client.config.streamButtons = "auto";
            client.config.streamLook = "auto";
            client.stream.counter.reset();
        });
        wait(3);

        // The game's Options get a "Controller..." button in a row of its own, clear of the others.
        run(() -> mc.setScreen(new net.minecraft.client.gui.screens.OptionsScreen(null, mc.options)));
        wait(10);
        shot("6-options");
        check("Options has a Controller... button clear of the others", () -> {
            net.minecraft.client.gui.screens.Screen s = mc.screen;
            if (!(s instanceof net.minecraft.client.gui.screens.OptionsScreen)) return false;
            String label = Text.tr("resincontroller.options.button").getString();
            net.minecraft.client.gui.components.AbstractWidget ours = null;
            java.util.List<net.minecraft.client.gui.components.AbstractWidget> all = new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
            for (net.minecraft.client.gui.components.events.GuiEventListener e : s.children()) {
                if (!(e instanceof net.minecraft.client.gui.components.AbstractWidget)) continue;
                net.minecraft.client.gui.components.AbstractWidget w = (net.minecraft.client.gui.components.AbstractWidget) e;
                all.add(w);
                if (w.getMessage().getString().equals(label)) ours = w;
            }
            if (ours == null || ours.y + ours.getHeight() > s.height - 33) return false;
            for (net.minecraft.client.gui.components.AbstractWidget w : all) {
                if (w != ours && w.x < ours.x + ours.getWidth() && ours.x < w.x + w.getWidth()
                        && w.y < ours.y + ours.getHeight() && ours.y < w.y + w.getHeight()) return false;
            }
            return true;
        });

        // Settings and rebinding.
        run(() -> mc.setScreen(new ControllerSettingsScreen(null)));
        wait(10);
        shot("6-settings");
        tap(Button.RIGHT_BUMPER);
        wait(3);
        check("RB switches the settings page", () -> mc.screen instanceof ControllerSettingsScreen && ((ControllerSettingsScreen) mc.screen).page() == 1);
        shot("6-settings-menus");
        // The guide's own screen: RB picks the right side, the right stick moves it.
        run(() -> mc.setScreen(new GuideScreen(null)));
        wait(10);
        final float[] rightX = new float[1];
        run(() -> rightX[0] = client.config.guideRightX);
        tap(Button.RIGHT_BUMPER);
        hold(Axis.RIGHT_X, -1f, 12);
        wait(2);
        check("the right stick moves the chosen side of the guide", () -> client.config.guideRightX < rightX[0] - 0.1f);
        shot("6-guide");
        run(() -> client.config.resetGuidePlace());
        run(() -> {
            BindingsScreen s = new BindingsScreen(null);
            mc.setScreen(s);
        });
        wait(10);
        run(() -> ((BindingsScreen) mc.screen).listen(Action.JUMP));
        wait(2);
        shot("7-bindings-listening");
        tap(Button.LEFT_BUMPER);
        check("rebinding puts Jump on LB", () -> client.config.bindings.get(Action.JUMP) == Button.LEFT_BUMPER);
        check("LB now conflicts with Hotbar previous", () -> client.config.bindings.conflicts(Action.JUMP).contains(Action.HOTBAR_PREVIOUS));
        wait(5);
        shot("8-bindings");
        run(() -> client.config.bindings.set(Action.JUMP, Action.JUMP.defaultButton));
        run(() -> mc.setScreen(null));
        wait(10);

        // Rumble on damage: survival, then hurt.
        run(() -> mc.player.chat("/gamemode survival"));
        wait(20);
        run(() -> mc.player.chat("/effect give @s minecraft:instant_damage 1 0"));
        wait(20);
        check("taking damage rumbles", () -> pad.maxRumble > 0.3f);

        // Quick move in the survival inventory: the quick-move button on a hotbar stack sends it up.
        run(() -> mc.player.chat("/clear @s"));
        wait(5);
        run(() -> mc.player.chat("/give @s minecraft:stone 8"));
        wait(10);
        tap(Button.Y);
        wait(5);
        check("Y opens the survival inventory", () -> mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen);
        run(() -> {
            net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s =
                    (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.screen;
            AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) s;
            for (net.minecraft.world.inventory.Slot slot : s.getMenu().slots) {
                // No getContainerSlot() before 1.17: the hotbar's first slot is the one holding the same stack.
                if (slot.container == mc.player.inventory && !slot.getItem().isEmpty() && slot.getItem() == mc.player.inventory.getItem(0)) {
                    client.screens.moveTo(a.resincontroller$getLeftPos() + slot.x + 8, a.resincontroller$getTopPos() + slot.y + 8);
                }
            }
        });
        wait(3);
        tap(Button.Y);
        wait(5);
        check("Y quick-moves the hovered stack", () -> mc.player.inventory.getItem(0).isEmpty()
                && mc.player.inventory.countItem(net.minecraft.world.item.Items.STONE) == 8);
        tap(Button.B);
        wait(5);

        // Quick craft: LT opens the recipe book on what can be crafted, Y on a recipe crafts all of it.
        run(() -> mc.player.chat("/clear @s"));
        wait(5);
        run(() -> mc.player.chat("/give @s minecraft:oak_log 4"));
        wait(20);
        tap(Button.Y);
        wait(5);
        tap(Button.LEFT_TRIGGER);
        wait(8);
        check("LT opens the recipe book", () -> RecipeBooks.open(mc.screen));
        check("the selection is on a recipe", () -> RecipeBooks.isRecipe(client.screens.focus()));
        shot("9-recipes");
        tap(Button.Y);
        wait(20);
        // The book's order differs by version: 4 logs become 16 planks or 3 oak wood, both use every log.
        check("Y on a recipe crafts all of it into the inventory",
                () -> mc.player.inventory.countItem(net.minecraft.world.item.Items.OAK_LOG) == 0
                        && (mc.player.inventory.countItem(net.minecraft.world.item.Items.OAK_PLANKS) == 16
                        || mc.player.inventory.countItem(net.minecraft.world.item.Items.OAK_WOOD) == 3));
        tap(Button.LEFT_TRIGGER);
        wait(3);
        tap(Button.B);
        wait(5);

        run(() -> {
            Log.info("Test summary: " + passed + " passed, " + failed + " failed");
            mc.stop();
        });
    }

    // ---- script building blocks ----

    private void run(final Runnable r) {
        steps.add(t -> {
            r.run();
            return true;
        });
    }

    private float walkImpulse;

    /** A superflat test world: flat ground to walk on, and quick to generate. */
    private void chooseSuperflat() {
        // The world type button cycles through the presets; pressing it applies each one.
        ai.resincore.resincontroller.mc.mixin.WorldGenSettingsComponentAccessor gen = (ai.resincore.resincontroller.mc.mixin.WorldGenSettingsComponentAccessor)
                ((CreateWorldScreen) mc.screen).worldGenSettingsComponent;
        net.minecraft.client.gui.components.Button type = gen.resincontroller$getTypeButton();
        // Before 1.19 the presets are client classes; superflat is the one described as "generator.flat".
        for (int i = 0; i < 12; i++) {
            if (gen.resincontroller$getPreset().isPresent()) {
                net.minecraft.network.chat.Component d = gen.resincontroller$getPreset().get().description();
                if (d instanceof net.minecraft.network.chat.TranslatableComponent
                        && ((net.minecraft.network.chat.TranslatableComponent) d).getKey().equals("generator.flat")) return;
            }
            type.onPress();
        }
        Log.warn("Test: no superflat preset found");
    }

    private void wait(final int n) {
        steps.add(t -> t >= n);
    }

    private void waitFor(final String what, final int timeout, final BooleanSupplier cond) {
        steps.add(t -> {
            if (cond.getAsBoolean()) return true;
            if (t >= timeout) {
                fail("timed out waiting for " + what);
                return true;
            }
            return false;
        });
    }

    private void check(final String what, final BooleanSupplier cond) {
        steps.add(t -> {
            boolean ok;
            try {
                ok = cond.getAsBoolean();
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
        });
    }

    private void fail(String what) {
        failed++;
        Log.info("Test FAIL: " + what + " (screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + ")");
    }

    /**
     * Holds a button for n ticks and at least two drawn frames: presses are read once a frame, and a loaded machine
     * can draw the hidden test window less often than the game ticks.
     */
    private void press(final Button b, final int n) {
        final long[] from = new long[1];
        steps.add(t -> {
            if (t == 0) from[0] = frames;
            pad.state.set(b, true);
            return t >= n && frames - from[0] >= 2;
        });
    }

    /** Lets go of a button for at least two drawn frames, so the next press is seen as a new one. */
    private void release(final Button b) {
        final long[] from = new long[1];
        steps.add(t -> {
            if (t == 0) from[0] = frames;
            pad.state.set(b, false);
            return frames - from[0] >= 2;
        });
    }

    /** Press for three ticks, release for three (each at least two frames). */
    private void tap(Button b) {
        press(b, 3);
        release(b);
        wait(3);
    }

    private void hold(final Axis a, final float v, final int n) {
        steps.add(t -> {
            pad.state.setAxis(a, t >= n ? 0f : v);
            return t >= n;
        });
    }

    private void shot(final String name) {
        run(() -> pendingShot = name);
        wait(2);
    }

    // ---- hooks ----

    /** Frames drawn so far, to pace presses by frames as well as ticks. */
    private long frames;

    void beforeFrame() {
        frames++;
        long window = mc.getWindow().getWindow();
        if (org.lwjgl.glfw.GLFW.glfwGetWindowAttrib(window, org.lwjgl.glfw.GLFW.GLFW_VISIBLE) != 0) {
            org.lwjgl.glfw.GLFW.glfwHideWindow(window);
        }
    }

    void tick() {
        if (index >= steps.size()) return;
        if (steps.get(index).run(ticks++)) {
            index++;
            ticks = 0;
        }
    }

    void afterFrame() {
        if (pendingShot == null) return;
        String name = "resincontroller-" + pendingShot + ".png";
        pendingShot = null;
        Screenshot.grab(mc.gameDirectory, name, mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), msg -> Log.info("Test screenshot: " + msg.getString()));
    }

    // ---- helpers ----

    private static String describe(Object o) {
        return o instanceof AbstractWidget ? "'" + ((AbstractWidget) o).getMessage().getString() + "'" : String.valueOf(o);
    }

    private AbstractWidget widgetUnderCursor() {
        Screen s = mc.screen;
        if (s == null) return null;
        double x = client.screens.cursor.x(), y = client.screens.cursor.y();
        for (Object e : s.children()) {
            if (e instanceof AbstractWidget && ((AbstractWidget) e).isMouseOver(x, y)) return (AbstractWidget) e;
        }
        return null;
    }

    private String chatText() {
        if (!(mc.screen instanceof ChatScreen)) return null;
        EditBox box = ScreenInput.focusedEditBox(mc.screen);
        return box == null ? null : box.getValue();
    }

    private static boolean hasControllerButton(Screen s) {
        String label = Text.tr("resincontroller.pause.button").getString();
        for (Object e : s.children()) {
            if (e instanceof AbstractWidget && ((AbstractWidget) e).getMessage().getString().equals(label)) return true;
        }
        return false;
    }
}
