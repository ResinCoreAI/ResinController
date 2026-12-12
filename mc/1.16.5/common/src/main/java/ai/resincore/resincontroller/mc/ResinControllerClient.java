// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import net.minecraft.network.chat.TextComponent;
import ai.resincore.resincontroller.core.ModInfo;
import ai.resincore.resincontroller.core.binding.Context;
import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Controllers;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.input.PadType;
import ai.resincore.resincontroller.core.input.StickMath;
import ai.resincore.resincontroller.glfw.GlfwBackend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;

/**
 * The mod on the client. Created on the first frame (so it needs nothing from the loader), then driven by mixins:
 * {@link #frame()} at the start of every frame, {@link #tick()} every client tick, {@link #render} on top of screens.
 */
public final class ResinControllerClient {
    private static ResinControllerClient instance;

    final Minecraft mc = Minecraft.getInstance();
    private final Path configFile;
    public final Config config;
    public final Controllers controllers;
    final GameInput game = new GameInput(this);
    final ScreenInput screens = new ScreenInput(this);
    final KeyboardOverlay keyboard = new KeyboardOverlay(this);
    final Glyphs glyphs = new Glyphs(this);
    final HintBar hints = new HintBar(this);
    final StreamHud stream;
    private final TestDriver test;

    /** Shaped readings of the movement and camera sticks for this frame (after swap, deadzone and curve). */
    final float[] move = new float[2], look = new float[2];
    private final GameGuide guide = new GameGuide(this);
    private boolean controllerMode;
    private long lastFrame;
    private Screen lastScreen;
    private Context lastContext = Context.GAME;
    private boolean cursorHidden;
    /** Before 1.20.2 toasts have fixed ids; this one shows for five seconds. */
    // 1.16.5 has no periodic-notification toast id: the narrator toggle's slot is the one a pad message can reuse.
    private static final SystemToast.SystemToastIds TOAST = SystemToast.SystemToastIds.NARRATOR_TOGGLE;

    private ResinControllerClient() {
        // 1.16.5 logs through Log4j directly.
        final Logger logger = LogManager.getLogger(ModInfo.NAME);
        Log.use(new Log.Sink() {
            @Override
            public void info(String message) {
                logger.info("[{}] {}", ModInfo.NAME, message);
            }

            @Override
            public void warn(String message, Throwable error) {
                logger.warn("[{}] {}", ModInfo.NAME, message, error);
            }
        });
        Path configDir = mc.gameDirectory.toPath().resolve("config");
        configFile = configDir.resolve(ModInfo.MOD_ID + ".properties");
        config = Config.load(configFile);
        stream = new StreamHud(this, configDir);
        GlfwBackend glfw = new GlfwBackend();
        glfw.loadMappings(configDir.resolve(ModInfo.MOD_ID + "-mappings.txt"));
        controllers = new Controllers(glfw);
        controllers.addListener(new Controllers.Listener() {
            @Override
            public void connected(PadInfo pad) {
                Log.info("Gamepad connected: " + pad);
                SystemToast.addOrUpdate(mc.getToasts(), TOAST, Text.tr("resincontroller.toast.connected"),
                        new TextComponent(pad.name));
            }

            @Override
            public void disconnected(PadInfo pad) {
                Log.info("Gamepad disconnected: " + pad);
                SystemToast.addOrUpdate(mc.getToasts(), TOAST, Text.tr("resincontroller.toast.disconnected"),
                        new TextComponent(pad.name));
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

    /** The client if it has started, else null (mixins that may run before the first frame use this). */
    public static ResinControllerClient getIfReady() {
        return instance;
    }

    public void saveConfig() {
        config.save(configFile);
        stream.save();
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
            keyboard.close();
        } else if (mc.screen != null) {
            screens.onOpen(mc.screen);
        }
    }

    /** The player touched the mouse or keyboard. */
    public void onMouseOrKeyboard() {
        setControllerMode(false);
    }

    /** Glyph family to draw: the setting, or the family of the pad in use. */
    public PadType padType() {
        PadInfo p = controllers.active();
        return config.glyphs.resolve(p != null ? p.type : null);
    }

    public Context context() {
        if (mc.screen == null) return Context.GAME;
        return keyboard.isOpen() ? Context.KEYBOARD : Context.SCREEN;
    }

    /** Start of a frame, before the game's ticks and rendering. */
    public void frame() {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min((now - lastFrame) / 1e9f, 0.1f);
        lastFrame = now;
        if (test != null) test.beforeFrame();

        controllers.update(now, config.triggerThreshold, 0.35f);
        if (controllers.hadInput()) setControllerMode(true);
        stream.frame(now);

        GamepadState s = controllers.state();
        float lx = s.axis(Axis.LEFT_X), ly = s.axis(Axis.LEFT_Y), rx = s.axis(Axis.RIGHT_X), ry = s.axis(Axis.RIGHT_Y);
        if (config.swapSticks) {
            StickMath.shape(rx, ry, config.deadzone, 1f, move);
            StickMath.shape(lx, ly, config.deadzone, config.lookCurve, look);
        } else {
            StickMath.shape(lx, ly, config.deadzone, 1f, move);
            StickMath.shape(rx, ry, config.deadzone, config.lookCurve, look);
        }

        Screen screen = mc.screen;
        if (screen != lastScreen) {
            keyboard.onScreenChanged(screen);
            if (screen != null) screens.onOpen(screen);
            lastScreen = screen;
        }
        Context ctx = context();
        if (ctx != lastContext) {
            // The press that opened or closed something must not act again in the new context.
            game.releaseAll();
            screens.releaseAll();
            controllers.buttons().blockHeld();
            lastContext = ctx;
        }
        if (mc.getOverlay() == null && controllerMode) {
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
        }
        updateCursor(screen);
    }

    /** End of a frame, after it was drawn. */
    public void afterFrame() {
        if (test != null) test.afterFrame();
    }

    public void tick() {
        game.tick();
        if (test != null) test.tick();
    }

    /** The OS pointer is hidden while the controller drives our own cursor. */
    private void updateCursor(Screen screen) {
        long window = mc.getWindow().getWindow();
        boolean want = controllerMode && screen != null && !mc.mouseHandler.isMouseGrabbed();
        if (mc.mouseHandler.isMouseGrabbed()) {
            cursorHidden = false;
            return;
        }
        int mode = GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR);
        if (want && mode != GLFW.GLFW_CURSOR_HIDDEN) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
            cursorHidden = true;
        } else if (!want && cursorHidden) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
            cursorHidden = false;
        }
    }

    /** Drawn after a screen and its tooltips: cursor, hint bar and keyboard. */
    public void render(Gfx g, Screen screen) {
        if (mc.getOverlay() != null) return;
        // The button hints stay up while a controller is connected, even after the mouse took over.
        boolean pad = controllers.active() != null;
        if (!controllerMode && !pad) return;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 500f);
        if (controllerMode && keyboard.isOpen()) keyboard.render(g, screen);
        if (config.hints) hints.render(g, screen);
        if (!(screen instanceof StreamScreen)) stream.renderOverScreen(g);
        if (controllerMode && !keyboard.isOpen()) screens.renderCursor(g);
        g.pose().popPose();
        g.flush();
    }

    GameGuide guide() {
        return guide;
    }

    /** From the end of the HUD: the in-game controller guide, while the controller is in use. */
    public void renderGuide(Gfx g) {
        if (controllerMode && config.guide) guide.render(g);
        stream.renderHud(g);
    }

    /** From the end of KeyboardInput.tick: adds the movement stick to the player's input. */
    public void applyMovement(net.minecraft.client.player.Input input, boolean sneaking, float sneakFactor) {
        game.applyMovement(input, sneaking, sneakFactor);
    }

    TestDriver test() {
        return test;
    }
}
