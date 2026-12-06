// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.stream;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.Png;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * The built-in controllers, drawn like real pads, in five looks ({@link #FAMILIES}): Xbox, PlayStation and Nintendo
 * style, a retro pad and a cube pad, dark or white. Every look has two sticks. Each moving part is its own picture, so the overlay can light the
 * held ones, slide pulled triggers and move the sticks. The pictures come from {@code stream-<colour>-<pad>.png}
 * atlases next to this class, with a {@code .txt} file saying where each part is. They are drawn with pixelfx: the
 * sources and how to bake them again are in {@code art/stream}.
 */
public final class StreamParts {
    /** Draw order, back to front. "body" and "dpad" are not buttons; the rest are {@link Button#id}s. */
    public static final String[] ORDER = {"lt", "rt", "lb", "rb", "body", "dpad", "up", "down", "left", "right",
            "ls", "rs", "a", "b", "x", "y", "back", "start", "guide"};
    /** How far a fully pulled trigger slides into the pad, and a stick's travel, in grid units. */
    public static final float TRIGGER_TRAVEL = 3f, STICK_TRAVEL = 2.6f;
    /** The looks, and the setting that follows the pad in use. */
    public static final String[] FAMILIES = {"xbox", "playstation", "nintendo", "retro", "cube"};
    public static final String AUTO = "auto";

    /** A part's picture and where it goes on the {@link StreamLayout} grid. */
    public static final class Part {
        public final Canvas image;
        public final float x, y, w, h;

        Part(Canvas image, float x, float y, float w, float h) {
            this.image = image;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static final Map<String, Map<String, Part>> SETS = new HashMap<String, Map<String, Part>>();
    private static final Map<String, Map<String, float[]>> PLACES = new HashMap<String, Map<String, float[]>>();
    private static final Map<String, Part> FADED = new HashMap<String, Part>();
    private static Canvas[] press;

    private StreamParts() {}

    /** The drawing for a pad family: PlayStation and Nintendo have their own, everything else looks like an Xbox pad. */
    public static String family(PadType type) {
        if (type == PadType.PLAYSTATION) return "playstation";
        if (type == PadType.NINTENDO) return "nintendo";
        return "xbox";
    }

    /** The look to draw: the one picked, or the pad in use's for {@link #AUTO} (and anything unknown). */
    public static String family(String look, PadType type) {
        for (String f : FAMILIES) if (f.equals(look)) return f;
        return family(type);
    }

    private static String known(String family) {
        for (String f : FAMILIES) if (f.equals(family)) return f;
        return "xbox";
    }

    /** Every part of a built-in controller (dark or white), by id; pressed pictures end in "_p". Empty if missing. */
    public static synchronized Map<String, Part> set(String colour, String family) {
        String name = "stream-" + (StreamSkins.WHITE.equals(colour) ? "white" : "dark") + "-" + known(family);
        Map<String, Part> set = SETS.get(name);
        if (set == null) {
            Map<String, float[]> places = new HashMap<String, float[]>();
            set = load(name, places);
            SETS.put(name, set);
            if (!PLACES.containsKey(known(family))) PLACES.put(known(family), places);
        }
        return set;
    }

    /** Where a button sits on a look, {centre x, centre y, size} in grid units, as the pictures were drawn. */
    public static synchronized float[] place(String family, Button b) {
        if (!PLACES.containsKey(known(family))) set(StreamSkins.DARK, family);
        Map<String, float[]> places = PLACES.get(known(family));
        float[] p = places == null ? null : places.get(b.id);
        return p == null ? null : p.clone();
    }

    /**
     * A part at rest or held, its alpha multiplied by {@code opacity}. A held part without a pressed picture is the
     * resting one; the Xbox D-pad arms only have a held picture (at rest they are part of "dpad"). Null if none.
     */
    public static synchronized Part get(String colour, String family, String id, boolean pressed, float opacity) {
        Map<String, Part> set = set(colour, family);
        String key = pressed && set.containsKey(id + "_p") ? id + "_p" : id;
        Part p = set.get(key);
        int alpha = Math.round(Math.max(0f, Math.min(1f, opacity)) * 20f);
        if (p == null || alpha >= 20) return p;
        String fk = colour + '|' + known(family) + '|' + key + '|' + alpha;
        Part f = FADED.get(fk);
        if (f == null) {
            f = new Part(faded(p.image, alpha / 20f), p.x, p.y, p.w, p.h);
            FADED.put(fk, f);
        }
        return f;
    }

    /** The whole body picture on a {@link StreamLayout} grid at {@code k} pixels a unit, for skins to start from. */
    public static Canvas body(String colour, String family, int k) {
        Part p = set(colour, family).get("body");
        Canvas out = new Canvas(StreamLayout.W * k, StreamLayout.H * k);
        if (p == null) return out;
        float sx = (float) out.width / StreamLayout.W, sy = (float) out.height / StreamLayout.H;
        int x0 = Math.round(p.x * sx), y0 = Math.round(p.y * sy), w = Math.round(p.w * sx), h = Math.round(p.h * sy);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int dx = x0 + x, dy = y0 + y;
                if (dx < 0 || dy < 0 || dx >= out.width || dy >= out.height) continue;
                out.argb[dy * out.width + dx] = p.image.argb[(y * p.image.height / h) * p.image.width + x * p.image.width / w];
            }
        }
        return out;
    }

    /** The button press effect: a white snap, a ring easing out and a few sparks, {@link #PRESS_FRAMES} frames. */
    public static synchronized Canvas[] press() {
        if (press != null) return press;
        Canvas[] frames = new Canvas[0];
        try {
            Canvas sheet = read("stream-press.png");
            if (sheet != null) {
                frames = new Canvas[PRESS_FRAMES];
                int cols = sheet.width / PRESS_SIZE;
                for (int i = 0; i < PRESS_FRAMES; i++) frames[i] = crop(sheet, (i % cols) * PRESS_SIZE, (i / cols) * PRESS_SIZE, PRESS_SIZE, PRESS_SIZE);
            }
        } catch (IOException e) {
            Log.warn("Could not read the press effect", e);
        }
        press = frames;
        return press;
    }

    /** Press effect frames: how many, their size, and how long each shows. */
    public static final int PRESS_FRAMES = 8, PRESS_SIZE = 40;
    public static final long PRESS_FRAME_NANOS = 33_333_333L;
    /** The ring starts at this radius in the effect's pixels: matched to the button's radius when drawn. */
    public static final float PRESS_RADIUS = 6f;

    private static Map<String, Part> load(String name, Map<String, float[]> places) {
        Map<String, Part> set = new HashMap<String, Part>();
        try {
            Canvas atlas = read(name + ".png");
            InputStream in = StreamParts.class.getResourceAsStream(name + ".txt");
            if (atlas == null || in == null) {
                Log.warn("Missing stream overlay pictures " + name);
                return set;
            }
            Properties p = new Properties();
            try {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } finally {
                in.close();
            }
            float k = Float.parseFloat(p.getProperty("k", "3").trim());
            for (String id : p.stringPropertyNames()) {
                String[] v = p.getProperty(id).split(",");
                if (id.startsWith("place.") && v.length >= 3) {
                    places.put(id.substring(6), new float[]{Float.parseFloat(v[0].trim()), Float.parseFloat(v[1].trim()), Float.parseFloat(v[2].trim())});
                    continue;
                }
                if (id.indexOf('.') >= 0 || id.equals("k")) continue;
                if (v.length < 6) continue;
                int ax = Integer.parseInt(v[0].trim()), ay = Integer.parseInt(v[1].trim());
                int w = Integer.parseInt(v[2].trim()), h = Integer.parseInt(v[3].trim());
                int px = Integer.parseInt(v[4].trim()), py = Integer.parseInt(v[5].trim());
                set.put(id, new Part(crop(atlas, ax, ay, w, h), px / k, py / k, w / k, h / k));
            }
        } catch (IOException e) {
            Log.warn("Could not read stream overlay pictures " + name, e);
        } catch (RuntimeException e) {
            Log.warn("Could not read stream overlay pictures " + name, e);
        }
        return set;
    }

    private static Canvas read(String file) throws IOException {
        InputStream in = StreamParts.class.getResourceAsStream(file);
        if (in == null) return null;
        try {
            return Png.read(in);
        } finally {
            in.close();
        }
    }

    private static Canvas crop(Canvas c, int x0, int y0, int w, int h) {
        Canvas out = new Canvas(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sx = x0 + x, sy = y0 + y;
                if (sx < c.width && sy < c.height) out.argb[y * w + x] = c.argb[sy * c.width + sx];
            }
        }
        return out;
    }

    static Canvas faded(Canvas c, float a) {
        Canvas out = new Canvas(c.width, c.height);
        for (int i = 0; i < c.argb.length; i++) {
            int px = c.argb[i];
            out.argb[i] = Math.round((px >>> 24) * a) << 24 | (px & 0xFFFFFF);
        }
        return out;
    }
}
