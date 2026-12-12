// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Controllers;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.input.PadType;
import ai.resincore.resincontroller.core.input.StickMath;
import ai.resincore.resincontroller.lwjgl2.Lwjgl2Backend;
import ai.resincore.resincontroller.lwjgl2.Lwjgl2Input;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.util.List;

/**
 * The mod on the client. Created on first use (so it needs nothing from the loader), then driven by the loader layer:
 * Forge events or Legacy Fabric mixins call {@link #frame()} before each frame is drawn, {@link #tickStart()} and
 * {@link #tickEnd()} around each client tick, {@link #renderScreen} on top of screens and {@link #renderHud()} after
 * the HUD, and {@link #initGui}/{@link #actionPerformed} to add the Controller buttons.
 */
public final class ResinControllerClient {
    /** Button ids of this mod's buttons in other screens; high enough not to clash with the game's. */
    static final int PAUSE_BUTTON = 0x5245_5301, OPTIONS_BUTTON = 0x5245_5302;
    private static ResinControllerClient instance;

    final Minecraft mc = Minecraft.getMinecraft();
    private final Path configFile;
    public final Config config;
    public final Controllers controllers;
    final GameInput game = new GameInput(this);
    final ScreenInput screens = new ScreenInput(this);
    final KeyboardOverlay keyboard = new KeyboardOverlay(this);
    final Glyphs glyphs = new Glyphs(this);
    final HintBar hints = new HintBar(this);
    final Notice notice = new Notice();
    private final TestDriver test;

    final float[] move = new float[2], look = new float[2];
    private boolean controllerMode;
    private long lastFrame;
    private GuiScreen lastScreen;
    private Context lastContext = Context.GAME;

    private ResinControllerClient() {
        final Logger logger = LogManager.getLogger(ModInfo.NAME);
        Log.use(new Log.Sink() {
            @Override
            public void info(String message) {
                logger.info(message);
            }

            @Override
            public void warn(String message, Throwable error) {
                logger.warn(message, error);
            }
        });
        Path configDir = mc.mcDataDir.toPath().resolve("config");
        configFile = configDir.resolve(ModInfo.MOD_ID + ".properties");
        config = Config.load(configFile);
        controllers = new Controllers(new Lwjgl2Backend());
        controllers.addListener(new Controllers.Listener() {
            @Override
            public void connected(PadInfo pad) {
                Log.info("Gamepad connected: " + pad);
                notice.show(Text.tr("resincontroller.toast.connected"), pad.name);
            }

            @Override
            public void disconnected(PadInfo pad) {
                Log.info("Gamepad disconnected: " + pad);
                notice.show(Text.tr("resincontroller.toast.disconnected"), pad.name);
                if (controllers.pads().size() <= 1) setControllerMode(false);
            }
        });
        test = TestDriver.enabled() ? new TestDriver(this) : null;
        Log.info("Ready, gamepads through " + controllers.backend().name());
    }

    public static ResinControllerClient get() {
        if (instance == null) instance = new ResinControllerClient();
        return instance;
    }

    /** As early as the loader can call it: in test runs, hides the game window before much of it is seen. */
    public static void early() {
        if (TestDriver.enabled()) TestDriver.hideWindowSoon();
    }

    public void saveConfig() {
        config.save(configFile);
    }

    public boolean controllerMode() {
        return controllerMode;
    }

    void setControllerMode(boolean on) {
        if (controllerMode == on) return;
        controllerMode = on;
        if (!on) {
            game.releaseAll();
            game.forgetToggles();
            screens.releaseAll();
            keyboard.close();
        } else if (mc.currentScreen != null) {
            screens.onOpen(mc.currentScreen);
        }
    }

    public PadType padType() {
        PadInfo p = controllers.active();
        return config.glyphs.resolve(p != null ? p.type : null);
    }

    public Context context() {
        if (mc.currentScreen == null) return Context.GAME;
        return keyboard.isOpen() ? Context.KEYBOARD : Context.SCREEN;
    }

    /** Before a frame is drawn (after the client ticks of this frame). */
    public void frame() {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min((now - lastFrame) / 1e9f, 0.1f);
        lastFrame = now;
        if (test != null) test.beforeFrame();

        // The real mouse or keyboard takes over from the controller.
        if (controllerMode && test == null && (Lwjgl2Input.realMouseUsed() || Lwjgl2Input.anyRealKeyDown())) setControllerMode(false);

        controllers.update(now, config.triggerThreshold, 0.35f);
        if (controllers.hadInput()) setControllerMode(true);

        GamepadState s = controllers.state();
        float lx = s.axis(Axis.LEFT_X), ly = s.axis(Axis.LEFT_Y), rx = s.axis(Axis.RIGHT_X), ry = s.axis(Axis.RIGHT_Y);
        if (config.swapSticks) {
            StickMath.shape(rx, ry, config.deadzone, 1f, move);
            StickMath.shape(lx, ly, config.deadzone, config.lookCurve, look);
        } else {
            StickMath.shape(lx, ly, config.deadzone, 1f, move);
            StickMath.shape(rx, ry, config.deadzone, config.lookCurve, look);
        }

        GuiScreen screen = mc.currentScreen;
        if (screen != lastScreen) {
            keyboard.onScreenChanged(screen);
            if (screen != null) screens.onOpen(screen);
            lastScreen = screen;
        }
        Context ctx = context();
        if (ctx != lastContext) {
            game.releaseAll();
            screens.releaseAll();
            controllers.buttons().blockHeld();
            lastContext = ctx;
        }
        if (controllerMode) {
            switch (ctx) {
                case GAME:
                    game.frame(dt);
                    break;
                case SCREEN:
                    if (!(screen instanceof BindingsScreen) || !((BindingsScreen) screen).capture(controllers.buttons())) {
                        screens.frame(screen, dt);
                    }
                    break;
                case KEYBOARD:
                    keyboard.frame(screen, dt);
                    break;
                default:
                    break;
            }
            // The game's pointer sits on the controller's selection while this frame is drawn.
            if (mc.currentScreen != null) Synthetic.point();
        }
    }

    /** After a frame was drawn. */
    public void afterFrame() {
        if (test != null) test.afterFrame();
    }

    public void tickStart() {
        Synthetic.tickStart();
    }

    public void tickEnd() {
        Synthetic.tickEnd();
        game.tick();
        if (test != null) test.tick();
    }

    /** Drawn after a screen and its tooltips: selection, hint bar, keyboard and notices. */
    public void renderScreen(GuiScreen screen) {
        boolean pad = controllers.active() != null;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, 0f, 500f);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        if (controllerMode || pad) {
            if (controllerMode && keyboard.isOpen()) keyboard.render(screen);
            if (config.hints) hints.render(screen);
            if (controllerMode && !keyboard.isOpen()) screens.renderCursor();
        }
        notice.render(screen.width);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** After the HUD, with no screen open. */
    public void renderHud() {
        if (mc.currentScreen != null) return;
        ScaledResolution sr = new ScaledResolution(mc);
        notice.render(sr.getScaledWidth());
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** After a screen built its buttons: the Controller button in the pause menu and in Options. */
    public void initGui(GuiScreen screen, List<GuiButton> buttons) {
        if (screen instanceof GuiIngameMenu) {
            buttons.add(new GuiButton(PAUSE_BUTTON, 4, 4, Math.max(70, Ui.width(Text.tr("resincontroller.pause.button")) + 16), 20,
                    Text.tr("resincontroller.pause.button")));
        } else if (screen instanceof GuiOptions) {
            buttons.add(new GuiButton(OPTIONS_BUTTON, 4, 4, Math.max(90, Ui.width(Text.tr("resincontroller.options.button")) + 16), 20,
                    Text.tr("resincontroller.options.button")));
        }
    }

    /** A button was clicked; true if it was one of this mod's (then the screen must not handle it too). */
    public boolean actionPerformed(GuiScreen screen, GuiButton button) {
        if (button.id == PAUSE_BUTTON || button.id == OPTIONS_BUTTON) {
            mc.displayGuiScreen(new ControllerSettingsScreen(screen));
            return true;
        }
        return false;
    }

    TestDriver test() {
        return test;
    }
}
