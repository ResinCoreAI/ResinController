// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.config;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.binding.Bindings;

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
    public float cursorSpeed = 1f;
    public float deadzone = 0.15f;
    public float triggerThreshold = 0.4f;
    public boolean invertY = false;
    /** Left-handed layout: move on the right stick, look on the left. */
    public boolean swapSticks = false;
    public boolean rumble = true;
    public float rumbleStrength = 1f;
    public GlyphStyle glyphs = GlyphStyle.AUTO;
    /** Open the on-screen keyboard by itself for chat, signs, books and clicked text fields. */
    public boolean keyboardAuto = true;
    public boolean hints = true;
    public final Bindings bindings = new Bindings();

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
        c.cursorSpeed = f(p, "cursor.speed", c.cursorSpeed, 0.2f, 3f);
        c.deadzone = f(p, "deadzone", c.deadzone, 0f, 0.6f);
        c.triggerThreshold = f(p, "trigger.threshold", c.triggerThreshold, 0.05f, 0.95f);
        c.invertY = b(p, "look.invert_y", c.invertY);
        c.swapSticks = b(p, "sticks.swap", c.swapSticks);
        c.rumble = b(p, "rumble", c.rumble);
        c.rumbleStrength = f(p, "rumble.strength", c.rumbleStrength, 0f, 1f);
        c.keyboardAuto = b(p, "keyboard.auto", c.keyboardAuto);
        c.hints = b(p, "hints", c.hints);
        try {
            c.glyphs = GlyphStyle.valueOf(p.getProperty("glyphs", c.glyphs.name()).trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            // keep AUTO
        }
        c.bindings.load(p);
        return c;
    }

    public void save(Path file) {
        Properties p = new Properties();
        p.setProperty("look.sensitivity", Float.toString(lookSensitivity));
        p.setProperty("look.vertical_ratio", Float.toString(lookVerticalRatio));
        p.setProperty("look.curve", Float.toString(lookCurve));
        p.setProperty("cursor.speed", Float.toString(cursorSpeed));
        p.setProperty("deadzone", Float.toString(deadzone));
        p.setProperty("trigger.threshold", Float.toString(triggerThreshold));
        p.setProperty("look.invert_y", Boolean.toString(invertY));
        p.setProperty("sticks.swap", Boolean.toString(swapSticks));
        p.setProperty("rumble", Boolean.toString(rumble));
        p.setProperty("rumble.strength", Float.toString(rumbleStrength));
        p.setProperty("keyboard.auto", Boolean.toString(keyboardAuto));
        p.setProperty("hints", Boolean.toString(hints));
        p.setProperty("glyphs", glyphs.name());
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
