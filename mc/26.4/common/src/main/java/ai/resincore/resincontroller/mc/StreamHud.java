// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GuideLayout;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadType;
import ai.resincore.resincontroller.core.stream.PressCounter;
import ai.resincore.resincontroller.core.stream.StreamLayout;
import ai.resincore.resincontroller.core.stream.StreamParts;
import ai.resincore.resincontroller.core.stream.StreamSkins;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.nio.file.Path;

/**
 * The stream overlay: a live picture of the controller in a corner of the screen, for streams and videos. The
 * built-in controllers look like the pad in use and are drawn part by part: held buttons light up and sink, triggers
 * slide in as they are pulled, sticks move. A burst can mark each press, and a counter can show how many there have
 * been. Skins
 * come from {@link StreamSkins}. Off until the player turns it on, and every part of it can be turned off.
 */
final class StreamHud {
    static final int MARGIN = 4;
    /** Room under the picture for the press count. */
    private static final int COUNT_H = 11;
    private static final long SAVE_NANOS = 30_000_000_000L;

    private final ResinControllerClient client;
    final StreamSkins skins;
    final PressCounter counter = new PressCounter();
    private final Path counterFile;
    private long lastSave;
    /** When each button was last pressed (for the press effect), 0 for not lately; and whether it was held. */
    private final long[] pressedAt = new long[Button.values().length];
    private final boolean[] wasDown = new boolean[Button.values().length];
    private boolean primed;

    StreamHud(ResinControllerClient client, Path configDir) {
        this.client = client;
        skins = new StreamSkins(configDir.resolve("resincontroller-skins"));
        counterFile = configDir.resolve("resincontroller-presses.properties");
        counter.load(counterFile);
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                counter.save(counterFile);
            }
        }, "Resin Controller press count"));
    }

    /** Each frame, after the pads were read: counts presses and now and then writes the count down. */
    void frame(long now) {
        Config c = client.config;
        if (c.streamOverlay && c.streamCounter && client.controllers.active() != null) {
            counter.update(client.controllers.state(), c.triggerThreshold);
        } else {
            counter.unprime();
        }
        if (c.streamOverlay && c.streamPressFx && client.controllers.active() != null) {
            GamepadState state = client.controllers.state();
            for (Button b : Button.values()) {
                boolean down = state.down(b, c.triggerThreshold);
                // Held when the effect came on: not a press.
                if (down && !wasDown[b.ordinal()] && primed) pressedAt[b.ordinal()] = now;
                wasDown[b.ordinal()] = down;
            }
            primed = true;
        } else {
            primed = false;
        }
        if (now - lastSave > SAVE_NANOS) {
            lastSave = now;
            counter.save(counterFile);
        }
    }

    void save() {
        counter.save(counterFile);
    }

    /** From the HUD, while playing with no screen open. */
    void renderHud(GuiGraphicsExtractor g) {
        if (client.mc.gui.screen() != null || client.mc.gui.hud.isHidden()) return;
        if (visible()) drawPlaced(g, g.guiWidth(), g.guiHeight());
    }

    /** Over a screen, when the overlay is set to show over menus too. */
    void renderOverScreen(GuiGraphicsExtractor g) {
        if (visible() && client.config.streamMenus) drawPlaced(g, g.guiWidth(), g.guiHeight());
    }

    private boolean visible() {
        return client.config.streamOverlay && client.controllers.active() != null;
    }

    int width() {
        return Math.round(StreamLayout.W * client.config.streamScale);
    }

    int height() {
        return Math.round(StreamLayout.H * client.config.streamScale) + (client.config.streamCounter ? COUNT_H : 0);
    }

    /** Where the overlay goes on a screen of this size: {x, y, w, h}. */
    int[] place(int screenW, int screenH) {
        int w = width(), h = height();
        return new int[]{GuideLayout.place(client.config.streamX, screenW, w, MARGIN),
                GuideLayout.place(client.config.streamY, screenH, h, MARGIN), w, h};
    }

    int[] drawPlaced(GuiGraphicsExtractor g, int screenW, int screenH) {
        int[] p = place(screenW, screenH);
        draw(g, p[0], p[1]);
        return p;
    }

    /** Draws the overlay with its top-left at (x, y). */
    void draw(GuiGraphicsExtractor g, int x, int y) {
        Config c = client.config;
        float s = c.streamScale;
        PadType type = StreamSkins.glyphType(c.streamButtons, client.padType());
        // The controller's look: the one picked, or the pad in use's.
        String look = StreamParts.family(c.streamLook, client.padType());
        StreamLayout layout = skins.layout(c.streamSkin, look);
        GamepadState state = client.controllers.state();
        Font font = client.mc.font;

        if (StreamSkins.realParts(c.streamSkin, c.streamButtons)) {
            drawParts(g, x, y, s, look, state);
        } else {
            Canvas body = skins.body(c.streamSkin, look, c.streamOpacity);
            if (body != null) client.glyphs.image(g, "stream/body", body, x, y, StreamLayout.W * s, StreamLayout.H * s);

            for (Button b : Button.values()) {
                float[] p = layout.place(b);
                float size = p[2] * s, cx = x + p[0] * s, cy = y + p[1] * s;
                boolean down = state.down(b, c.triggerThreshold);
                if (b.isTrigger() && c.streamTriggers) {
                    float pulled = state.trigger(b == Button.LEFT_TRIGGER ? Axis.LEFT_TRIGGER : Axis.RIGHT_TRIGGER);
                    bar(g, b == Button.LEFT_TRIGGER, cx, cy, size, s, pulled);
                }
                if (StreamLayout.isStick(b) && c.streamSticks) {
                    boolean left = b == Button.LEFT_STICK;
                    float travel = size * 0.2f;
                    cx += clamp(state.axis(left ? Axis.LEFT_X : Axis.RIGHT_X)) * travel;
                    cy += clamp(state.axis(left ? Axis.LEFT_Y : Axis.RIGHT_Y)) * travel;
                }
                Canvas custom = skins.button(c.streamButtons, b, down);
                if (custom != null) {
                    client.glyphs.image(g, "stream/" + b.id + (down ? "_pressed" : ""), custom, cx - size / 2f, cy - size / 2f, size, size);
                } else {
                    client.glyphs.draw(g, b, type, down, cx - size / 2f, cy - size / 2f, size);
                }
            }
        }
        if (c.streamPressFx) drawPresses(g, layout, x, y, s);

        if (!c.streamCounter) return;
        if (c.streamCounterEach) {
            for (Button b : Button.values()) {
                long n = counter.count(b);
                if (n == 0) continue;
                float[] p = layout.place(b);
                float scale = Math.max(0.5f, s * 0.5f);
                String text = PressCounter.brief(n);
                if (b.isTrigger() || b == Button.LEFT_BUMPER || b == Button.RIGHT_BUMPER) {
                    // Beside the shoulder buttons, towards the middle: under each one is the next.
                    float side = p[2] / 2f * s + font.width(text) * scale / 2f + 1f;
                    boolean left = b == Button.LEFT_TRIGGER || b == Button.LEFT_BUMPER;
                    small(g, font, text, x + p[0] * s + (left ? side : -side), y + p[1] * s - 4f * scale, scale);
                } else {
                    small(g, font, text, x + p[0] * s, y + (p[1] + p[2] / 2f) * s + 0.5f, scale);
                }
            }
        }
        String total = Text.tr("resincontroller.stream.presses", PressCounter.full(counter.total())).getString();
        int tw = font.width(total);
        int ty = y + Math.round(StreamLayout.H * s) + 2;
        g.text(font, total, x + (Math.round(StreamLayout.W * s) - tw) / 2, ty, Theme.TEXT, true);
    }

    /** The built-in controller, part by part, back to front: held parts lit, triggers slid in, sticks moved. */
    private void drawParts(GuiGraphicsExtractor g, int x, int y, float s, String look, GamepadState state) {
        Config c = client.config;
        for (String id : StreamParts.ORDER) {
            Button b = Button.byId(id);
            boolean down = b != null && state.down(b, c.triggerThreshold);
            StreamParts.Part p = StreamParts.get(c.streamSkin, look, id, down, c.streamOpacity);
            if (p == null) continue;
            float dx = 0f, dy = 0f;
            if (b != null && b.isTrigger() && c.streamTriggers) {
                float pulled = state.trigger(b == Button.LEFT_TRIGGER ? Axis.LEFT_TRIGGER : Axis.RIGHT_TRIGGER);
                dy = Math.max(0f, Math.min(1f, pulled)) * StreamParts.TRIGGER_TRAVEL;
            }
            if (b != null && StreamLayout.isStick(b) && c.streamSticks) {
                boolean left = b == Button.LEFT_STICK;
                dx = clamp(state.axis(left ? Axis.LEFT_X : Axis.RIGHT_X)) * StreamParts.STICK_TRAVEL;
                dy = clamp(state.axis(left ? Axis.LEFT_Y : Axis.RIGHT_Y)) * StreamParts.STICK_TRAVEL;
            }
            client.glyphs.image(g, "stream/" + id + (down ? "_p" : ""), p.image, x + (p.x + dx) * s, y + (p.y + dy) * s, p.w * s, p.h * s);
        }
    }

    /** The press effect round each button pressed in the last quarter second, sized to the button. */
    private void drawPresses(GuiGraphicsExtractor g, StreamLayout layout, int x, int y, float s) {
        Canvas[] frames = StreamParts.press();
        if (frames.length == 0) return;
        long now = System.nanoTime();
        for (Button b : Button.values()) {
            long at = pressedAt[b.ordinal()];
            if (at == 0L) continue;
            long f = (now - at) / StreamParts.PRESS_FRAME_NANOS;
            if (f >= frames.length) {
                pressedAt[b.ordinal()] = 0L;
                continue;
            }
            if (f < 0) continue;
            float[] p = layout.place(b);
            float size = StreamParts.PRESS_SIZE * (p[2] / 2f / StreamParts.PRESS_RADIUS) * s;
            client.glyphs.image(g, "stream/press" + f, frames[(int) f], x + p[0] * s - size / 2f, y + p[1] * s - size / 2f, size, size);
        }
    }

    /** How far a trigger is pulled: a thin bar beside it, filling from the bottom. */
    private static void bar(GuiGraphicsExtractor g, boolean left, float cx, float cy, float size, float s, float pulled) {
        int w = Math.max(2, Math.round(2 * s)), h = Math.round(size);
        int gap = Math.max(1, Math.round(2 * s));
        int bx = left ? Math.round(cx - size / 2f) - gap - w : Math.round(cx + size / 2f) + gap;
        int by = Math.round(cy - size / 2f);
        g.fill(bx, by, bx + w, by + h, 0x90000000);
        int fill = Math.round(h * Math.max(0f, Math.min(1f, pulled)));
        if (fill > 0) g.fill(bx, by + h - fill, bx + w, by + h, Theme.ACCENT);
    }

    /** Small text centred under a button. */
    private static void small(GuiGraphicsExtractor g, Font font, String text, float cx, float top, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(cx, top);
        g.pose().scale(scale, scale);
        g.text(font, text, -font.width(text) / 2, 0, Theme.TEXT, true);
        g.pose().popMatrix();
    }

    private static float clamp(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }
}
