// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.config;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.binding.Bindings;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Settings, stored as a plain properties file in the game's config folder. */
public final class Config {
    /** Camera speed multiplier; 1 turns 300 degrees a second sideways at full tilt. */
    public float lookSensitivity = 1f;
    /** Vertical camera speed relative to horizontal. */
    public float lookVerticalRatio = 0.65f;
    /** Response curve exponent for the camera stick; higher is finer near the centre. */
    public float lookCurve = 2f;
    /**
     * How the controller moves around menus. Off (the default): the sticks and D-pad jump between buttons, slots and
     * list rows, and a frame shows which one is selected. On: a free pointer, like a mouse.
     */
    public boolean pointer = false;
    public float cursorSpeed = 1f;
    public float deadzone = 0.15f;
    public float triggerThreshold = 0.4f;
    public boolean invertY = false;
    /** Left-handed layout: move on the right stick, look on the left. */
    public boolean swapSticks = false;
    /** Sneak and sprint: false holds them while the button is down, true switches them on and off with a press. */
    public boolean sneakToggle = false, sprintToggle = false;
    public boolean rumble = true;
    public float rumbleStrength = 1f;
    public GlyphStyle glyphs = GlyphStyle.AUTO;
    /** Open the on-screen keyboard by itself for chat, signs, books and clicked text fields. */
    public boolean keyboardAuto = true;
    /** On-screen keyboard language: "auto" follows the Windows input language (or the game's), else a layout id. */
    public String keyboardLanguage = "auto";
    public boolean hints = true;
    /** While playing, a short list of what the buttons do right now (Break, Place, Jump...). */
    public boolean guide = true;
    public GuideLayout guideLayout = GuideLayout.SPLIT;
    /** Size of the guide; 1 is the normal size. */
    public float guideScale = 1f;
    /** How solid the guide's background is, 0 (none) to 1. */
    public float guideOpacity = 0.6f;
    /** Show what each button does next to it; off leaves only the button icons. */
    public boolean guideLabels = true;
    /** Hide the guide a few seconds after what it says last changed. */
    public boolean guideAutoHide = false;
    /** Where the two panels sit: 0 against the left (top) edge, 1 against the right (bottom) edge. */
    public float guideLeftX = 0f, guideLeftY = 0.45f, guideRightX = 1f, guideRightY = 0.45f;
    /** Stream overlay: a live picture of the controller for streams and videos. Everything about it starts off. */
    public boolean streamOverlay = false;
    /** Also over menus and inventories, not only while playing. */
    public boolean streamMenus = false;
    /** Sticks move on the picture, and the triggers show how far they are pulled. */
    public boolean streamSticks = true, streamTriggers = true;
    /** A small burst round each button as it is pressed. */
    public boolean streamPressFx = false;
    /** A count of button presses under the picture, and on each button. */
    public boolean streamCounter = false, streamCounterEach = false;
    /** Controller and button skins: built-in names or skin folder names (see StreamSkins). */
    public String streamSkin = "dark", streamButtons = "auto";
    /** The built-in controller's look: "auto" follows the pad, or one of StreamParts.FAMILIES. */
    public String streamLook = "auto";
    public float streamScale = 1f, streamOpacity = 1f;
    /** Where the overlay sits: 0 against the left (top) edge, 1 against the right (bottom) edge. */
    public float streamX = 1f, streamY = 1f;
    public final Bindings bindings = new Bindings();

    /** Puts the guide back where it starts: both sides, normal size, half-way down. */
    public void resetGuidePlace() {
        guideLayout = GuideLayout.SPLIT;
        guideScale = 1f;
        guideLeftX = 0f;
        guideLeftY = 0.45f;
        guideRightX = 1f;
        guideRightY = 0.45f;
    }

    /** Puts the stream overlay back where it starts: bottom right, normal size. */
    public void resetStreamPlace() {
        streamScale = 1f;
        streamX = 1f;
        streamY = 1f;
    }

    public static Config load(Path file) {
        Config c = new Config();
        if (!Files.isRegularFile(file)) return c;
        Properties p = new Properties();
        InputStream in = null;
        try {
            in = Files.newInputStream(file);
            p.load(in);
        } catch (IOException e) {
            Log.warn("Could not read " + file + ", using defaults", e);
            return c;
        } finally {
            close(in);
        }
        c.lookSensitivity = f(p, "look.sensitivity", c.lookSensitivity, 0.1f, 3f);
        c.lookVerticalRatio = f(p, "look.vertical_ratio", c.lookVerticalRatio, 0.2f, 1.5f);
        c.lookCurve = f(p, "look.curve", c.lookCurve, 1f, 3f);
        c.pointer = b(p, "menus.pointer", c.pointer);
        c.cursorSpeed = f(p, "cursor.speed", c.cursorSpeed, 0.2f, 3f);
        c.deadzone = f(p, "deadzone", c.deadzone, 0f, 0.6f);
        c.triggerThreshold = f(p, "trigger.threshold", c.triggerThreshold, 0.05f, 0.95f);
        c.invertY = b(p, "look.invert_y", c.invertY);
        c.swapSticks = b(p, "sticks.swap", c.swapSticks);
        c.sneakToggle = b(p, "sneak.toggle", c.sneakToggle);
        c.sprintToggle = b(p, "sprint.toggle", c.sprintToggle);
        c.rumble = b(p, "rumble", c.rumble);
        c.rumbleStrength = f(p, "rumble.strength", c.rumbleStrength, 0f, 1f);
        c.keyboardAuto = b(p, "keyboard.auto", c.keyboardAuto);
        String lang = p.getProperty("keyboard.language", c.keyboardLanguage).trim().toLowerCase(java.util.Locale.ROOT);
        c.keyboardLanguage = KeyboardLayout.byId(lang) != null ? lang : "auto";
        c.hints = b(p, "hints", c.hints);
        c.guide = b(p, "guide", c.guide);
        try {
            c.guideLayout = GuideLayout.valueOf(p.getProperty("guide.layout", c.guideLayout.name()).trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            // keep SPLIT
        }
        c.guideScale = f(p, "guide.scale", c.guideScale, 0.5f, 2f);
        c.guideOpacity = f(p, "guide.opacity", c.guideOpacity, 0f, 1f);
        c.guideLabels = b(p, "guide.labels", c.guideLabels);
        c.guideAutoHide = b(p, "guide.autohide", c.guideAutoHide);
        c.guideLeftX = f(p, "guide.left.x", c.guideLeftX, 0f, 1f);
        c.guideLeftY = f(p, "guide.left.y", c.guideLeftY, 0f, 1f);
        c.guideRightX = f(p, "guide.right.x", c.guideRightX, 0f, 1f);
        c.guideRightY = f(p, "guide.right.y", c.guideRightY, 0f, 1f);
        try {
            c.glyphs = GlyphStyle.valueOf(p.getProperty("glyphs", c.glyphs.name()).trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            // keep AUTO
        }
        c.streamOverlay = b(p, "stream", c.streamOverlay);
        c.streamMenus = b(p, "stream.menus", c.streamMenus);
        c.streamSticks = b(p, "stream.sticks", c.streamSticks);
        c.streamTriggers = b(p, "stream.triggers", c.streamTriggers);
        c.streamPressFx = b(p, "stream.fx", c.streamPressFx);
        c.streamCounter = b(p, "stream.counter", c.streamCounter);
        c.streamCounterEach = b(p, "stream.counter.each", c.streamCounterEach);
        c.streamSkin = name(p, "stream.skin", c.streamSkin);
        c.streamLook = name(p, "stream.look", c.streamLook);
        c.streamButtons = name(p, "stream.buttons", c.streamButtons);
        c.streamScale = f(p, "stream.scale", c.streamScale, 0.5f, 4f);
        c.streamOpacity = f(p, "stream.opacity", c.streamOpacity, 0f, 1f);
        c.streamX = f(p, "stream.x", c.streamX, 0f, 1f);
        c.streamY = f(p, "stream.y", c.streamY, 0f, 1f);
        c.bindings.load(p);
        return c;
    }

    public void save(Path file) {
        Properties p = new Properties();
        p.setProperty("look.sensitivity", Float.toString(lookSensitivity));
        p.setProperty("look.vertical_ratio", Float.toString(lookVerticalRatio));
        p.setProperty("look.curve", Float.toString(lookCurve));
        p.setProperty("menus.pointer", Boolean.toString(pointer));
        p.setProperty("cursor.speed", Float.toString(cursorSpeed));
        p.setProperty("deadzone", Float.toString(deadzone));
        p.setProperty("trigger.threshold", Float.toString(triggerThreshold));
        p.setProperty("look.invert_y", Boolean.toString(invertY));
        p.setProperty("sticks.swap", Boolean.toString(swapSticks));
        p.setProperty("sneak.toggle", Boolean.toString(sneakToggle));
        p.setProperty("sprint.toggle", Boolean.toString(sprintToggle));
        p.setProperty("rumble", Boolean.toString(rumble));
        p.setProperty("rumble.strength", Float.toString(rumbleStrength));
        p.setProperty("keyboard.auto", Boolean.toString(keyboardAuto));
        p.setProperty("keyboard.language", keyboardLanguage);
        p.setProperty("hints", Boolean.toString(hints));
        p.setProperty("guide", Boolean.toString(guide));
        p.setProperty("guide.layout", guideLayout.name());
        p.setProperty("guide.scale", Float.toString(guideScale));
        p.setProperty("guide.opacity", Float.toString(guideOpacity));
        p.setProperty("guide.labels", Boolean.toString(guideLabels));
        p.setProperty("guide.autohide", Boolean.toString(guideAutoHide));
        p.setProperty("guide.left.x", Float.toString(guideLeftX));
        p.setProperty("guide.left.y", Float.toString(guideLeftY));
        p.setProperty("guide.right.x", Float.toString(guideRightX));
        p.setProperty("guide.right.y", Float.toString(guideRightY));
        p.setProperty("glyphs", glyphs.name());
        p.setProperty("stream", Boolean.toString(streamOverlay));
        p.setProperty("stream.menus", Boolean.toString(streamMenus));
        p.setProperty("stream.sticks", Boolean.toString(streamSticks));
        p.setProperty("stream.triggers", Boolean.toString(streamTriggers));
        p.setProperty("stream.fx", Boolean.toString(streamPressFx));
        p.setProperty("stream.counter", Boolean.toString(streamCounter));
        p.setProperty("stream.counter.each", Boolean.toString(streamCounterEach));
        p.setProperty("stream.skin", streamSkin);
        p.setProperty("stream.look", streamLook);
        p.setProperty("stream.buttons", streamButtons);
        p.setProperty("stream.scale", Float.toString(streamScale));
        p.setProperty("stream.opacity", Float.toString(streamOpacity));
        p.setProperty("stream.x", Float.toString(streamX));
        p.setProperty("stream.y", Float.toString(streamY));
        bindings.save(p);
        OutputStream out = null;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            out = Files.newOutputStream(tmp);
            p.store(out, "Resin Controller settings. Buttons: a b x y lb rb lt rt back start guide ls rs up down left right none");
            out.close();
            out = null;
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Log.warn("Could not save " + file, e);
        } finally {
            close(out);
        }
    }

    private static float f(Properties p, String key, float def, float min, float max) {
        try {
            float v = Float.parseFloat(p.getProperty(key, Float.toString(def)).trim());
            return Float.isNaN(v) ? def : Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** A skin name: kept only if it can't point outside the skins folder. */
    private static String name(Properties p, String key, String def) {
        String v = p.getProperty(key, def).trim();
        return ai.resincore.resincontroller.core.stream.StreamSkins.safeName(v) ? v : def;
    }

    private static boolean b(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static void close(java.io.Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException ignored) {
            // nothing to do
        }
    }
}
