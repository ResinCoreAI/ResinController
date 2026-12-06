// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.stream;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.GlyphAtlas;
import ai.resincore.resincontroller.core.glyph.Png;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.PadType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import static ai.resincore.resincontroller.core.glyph.Canvas.circle;
import static ai.resincore.resincontroller.core.glyph.Canvas.ring;
import static ai.resincore.resincontroller.core.glyph.Canvas.roundRect;
import static ai.resincore.resincontroller.core.glyph.Canvas.union;

/**
 * Skins for the stream overlay. Built in: a dark and a white controller (or none, buttons only), and the button
 * glyphs of each pad family. Custom skins are folders in the skins folder: {@code controller.png} for the controller,
 * {@code a.png}, {@code a_pressed.png}... for buttons, and {@code layout.properties} to move buttons. A folder can
 * hold any of them; buttons it has no picture for keep the glyphs.
 */
public final class StreamSkins {
    public static final String DARK = "dark", WHITE = "white", NONE = "none";
    /** Button skins that follow the pad, or one pad family. */
    public static final String AUTO = "auto";
    /** Pixels per grid unit in the built-in controller pictures. */
    public static final int RES = 4;

    private final Path dir;
    private final Map<String, Canvas> bodies = new HashMap<String, Canvas>();
    private final Map<String, Canvas[][]> buttons = new HashMap<String, Canvas[][]>();
    private final Map<String, Properties> layouts = new HashMap<String, Properties>();

    public StreamSkins(Path dir) {
        this.dir = dir;
    }

    public Path dir() {
        return dir;
    }

    /** Forgets loaded pictures, so files changed on disk are read again. */
    public void reload() {
        bodies.clear();
        buttons.clear();
        layouts.clear();
    }

    /** Controller skins: built in, then each folder with a controller.png. */
    public List<String> bodyNames() {
        List<String> out = new ArrayList<String>();
        out.add(DARK);
        out.add(WHITE);
        out.add(NONE);
        for (String f : folders()) if (Files.isRegularFile(dir.resolve(f).resolve("controller.png"))) out.add(f);
        return out;
    }

    /** Button skins: built in (auto and each pad family), then each folder with a picture for any button. */
    public List<String> buttonNames() {
        List<String> out = new ArrayList<String>();
        out.add(AUTO);
        for (PadType t : PadType.values()) out.add(t.name().toLowerCase(Locale.ROOT));
        for (String f : folders()) {
            for (Button b : Button.values()) {
                if (Files.isRegularFile(dir.resolve(f).resolve(b.id + ".png"))) {
                    out.add(f);
                    break;
                }
            }
        }
        return out;
    }

    public static boolean builtInBody(String name) {
        return DARK.equals(name) || WHITE.equals(name) || NONE.equals(name);
    }

    public static boolean builtInButtons(String name) {
        if (AUTO.equals(name)) return true;
        for (PadType t : PadType.values()) if (t.name().toLowerCase(Locale.ROOT).equals(name)) return true;
        return false;
    }

    /** The pad family a button skin draws glyphs for: its own, or the pad in use's for auto and custom skins. */
    public static PadType glyphType(String buttonSkin, PadType pad) {
        for (PadType t : PadType.values()) if (t.name().toLowerCase(Locale.ROOT).equals(buttonSkin)) return t;
        return pad;
    }

    private List<String> folders() {
        List<String> out = new ArrayList<String>();
        if (!Files.isDirectory(dir)) return out;
        try {
            DirectoryStream<Path> ds = Files.newDirectoryStream(dir);
            try {
                for (Path p : ds) {
                    String name = p.getFileName().toString();
                    if (Files.isDirectory(p) && safeName(name) && !builtInBody(name) && !builtInButtons(name)) out.add(name);
                }
            } finally {
                ds.close();
            }
        } catch (IOException e) {
            Log.warn("Could not list " + dir, e);
        }
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    /** Folder names that can't climb out of the skins folder. */
    public static boolean safeName(String s) {
        if (s == null || s.isEmpty() || s.length() > 64 || s.startsWith(".")) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '-' || c == '_' || c == ' ' || c == '.')) return false;
        }
        return true;
    }

    /** Where the buttons go for a controller skin: the standard places, moved by the skin's layout file if it has one. */
    public StreamLayout layout(String body, PadType type) {
        StreamLayout standard = StreamLayout.standard(type);
        if (builtInBody(body) || !safeName(body)) return standard;
        Properties p = layouts.get(body);
        if (p == null) {
            p = new Properties();
            Path f = dir.resolve(body).resolve("layout.properties");
            if (Files.isRegularFile(f)) {
                try {
                    InputStream in = Files.newInputStream(f);
                    try {
                        p.load(in);
                    } finally {
                        in.close();
                    }
                } catch (IOException e) {
                    Log.warn("Could not read " + f, e);
                }
            }
            layouts.put(body, p);
        }
        return standard.with(p);
    }

    /**
     * The controller picture, its alpha multiplied by {@code opacity}: built in at {@link #RES} pixels to a grid unit,
     * or the skin's controller.png. Null for none, or when the file can't be read.
     */
    public Canvas body(String name, PadType type, float opacity) {
        if (NONE.equals(name)) return null;
        int alpha = Math.round(Math.max(0f, Math.min(1f, opacity)) * 20f);
        String key = name + '|' + (builtInBody(name) ? type.name() : "") + '|' + alpha;
        if (bodies.containsKey(key)) return bodies.get(key);
        Canvas c;
        if (DARK.equals(name) || WHITE.equals(name)) {
            c = drawBody(StreamLayout.standard(type), WHITE.equals(name) ? WHITE_COLORS : DARK_COLORS);
        } else {
            c = load(safeName(name) ? dir.resolve(name).resolve("controller.png") : null);
        }
        if (c != null && alpha < 20) c = faded(c, alpha / 20f);
        bodies.put(key, c);
        return c;
    }

    /** A custom picture for a button at rest or pressed, or null to use the glyph. */
    public Canvas button(String skin, Button b, boolean pressed) {
        if (builtInButtons(skin) || !safeName(skin)) return null;
        Canvas[][] set = buttons.get(skin);
        if (set == null) {
            set = new Canvas[Button.values().length][2];
            Path folder = dir.resolve(skin);
            for (Button each : Button.values()) {
                set[each.ordinal()][0] = load(folder.resolve(each.id + ".png"));
                set[each.ordinal()][1] = load(folder.resolve(each.id + "_pressed.png"));
                if (set[each.ordinal()][1] == null && set[each.ordinal()][0] != null) set[each.ordinal()][1] = lit(set[each.ordinal()][0]);
            }
            buttons.put(skin, set);
        }
        return set[b.ordinal()][pressed ? 1 : 0];
    }

    private static Canvas load(Path f) {
        if (f == null || !Files.isRegularFile(f)) return null;
        try {
            return Png.read(f);
        } catch (IOException e) {
            Log.warn("Could not read skin picture " + f, e);
            return null;
        } catch (RuntimeException e) {
            Log.warn("Could not read skin picture " + f, e);
            return null;
        }
    }

    /** A button picture lit up in the accent colour, for skins without a _pressed picture. */
    static Canvas lit(Canvas c) {
        Canvas out = new Canvas(c.width, c.height);
        int ar = 0x8A, ag = 0xB4, ab = 0xF8;
        for (int i = 0; i < c.argb.length; i++) {
            int px = c.argb[i];
            int r = ((px >> 16) & 255) * 55 / 100 + ar * 45 / 100;
            int g = ((px >> 8) & 255) * 55 / 100 + ag * 45 / 100;
            int b = (px & 255) * 55 / 100 + ab * 45 / 100;
            out.argb[i] = (px & 0xFF000000) | r << 16 | g << 8 | b;
        }
        return out;
    }

    private static Canvas faded(Canvas c, float a) {
        Canvas out = new Canvas(c.width, c.height);
        for (int i = 0; i < c.argb.length; i++) {
            int px = c.argb[i];
            out.argb[i] = Math.round((px >>> 24) * a) << 24 | (px & 0xFFFFFF);
        }
        return out;
    }

    // Built-in controller pictures.

    /** outline, body, light, shade, well, well rim */
    private static final int[] DARK_COLORS = {0xFF0B0C0F, 0xFF2A2E36, 0xFF343943, 0xFF22252C, 0xFF15171B, 0xFF3D434E};
    private static final int[] WHITE_COLORS = {0xFF8E96A3, 0xFFEEF0F3, 0xFFFBFCFD, 0xFFDDE1E7, 0xFFC5CAD3, 0xFFFFFFFF};

    /** The controller's outline in grid units. */
    public static Canvas.Shape silhouette() {
        return union(roundRect(6, 24, 114, 58, 16), circle(26, 62, 16), circle(94, 62, 16),
                roundRect(10, 22, 44, 34, 7), roundRect(76, 22, 110, 34, 7));
    }

    static Canvas drawBody(StreamLayout l, int[] col) {
        final int k = RES;
        Canvas c = new Canvas(StreamLayout.W * k, StreamLayout.H * k);
        final Canvas.Shape body = silhouette();
        c.fill(scaled(shifted(body, 1.2f, 1.6f), k), 0x50000000);
        c.fill(scaled(grown(body, 1.1f), k), col[0]);
        c.fill(scaled(body, k), col[1]);
        c.fill(scaled(new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                return y < 33 && body.in(x, y + 1.5f) && body.in(x, y);
            }
        }, k), col[2]);
        c.fill(scaled(new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                return y > 64 && body.in(x, y);
            }
        }, k), col[3]);
        for (Button b : new Button[]{Button.LEFT_STICK, Button.RIGHT_STICK}) {
            float[] p = l.place(b);
            float r = p[2] / 2f + 1.5f;
            c.fill(scaled(circle(p[0], p[1], r), k), col[4]);
            c.fill(scaled(ring(p[0], p[1], r, 0.6f), k), col[5]);
        }
        float[] up = l.place(Button.DPAD_UP), down = l.place(Button.DPAD_DOWN);
        float[] left = l.place(Button.DPAD_LEFT), right = l.place(Button.DPAD_RIGHT);
        float arm = up[2] / 2f + 1f;
        c.fill(scaled(union(roundRect(up[0] - arm, up[1] - arm, down[0] + arm, down[1] + arm, 2.5f),
                roundRect(left[0] - arm, left[1] - arm, right[0] + arm, right[1] + arm, 2.5f)), k), col[4]);
        for (Button b : new Button[]{Button.A, Button.B, Button.X, Button.Y}) {
            float[] p = l.place(b);
            c.fill(scaled(circle(p[0], p[1], p[2] / 2f + 1f), k), (col[4] & 0xFFFFFF) | 0x70000000);
        }
        return c;
    }

    private static Canvas.Shape scaled(final Canvas.Shape s, final float k) {
        return new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                return s.in(x / k, y / k);
            }
        };
    }

    private static Canvas.Shape shifted(final Canvas.Shape s, final float dx, final float dy) {
        return new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                return s.in(x - dx, y - dy);
            }
        };
    }

    private static Canvas.Shape grown(final Canvas.Shape s, final float d) {
        final float e = d * 0.7071f;
        return new Canvas.Shape() {
            @Override
            public boolean in(float x, float y) {
                return s.in(x, y) || s.in(x + d, y) || s.in(x - d, y) || s.in(x, y + d) || s.in(x, y - d)
                        || s.in(x + e, y + e) || s.in(x - e, y + e) || s.in(x + e, y - e) || s.in(x - e, y - e);
            }
        };
    }

    // Examples to start a custom skin from.

    /** Makes the skins folder with a read-me and two example skins to copy, unless they are already there. */
    public void writeExamples() {
        try {
            Files.createDirectories(dir);
            Path readme = dir.resolve("README.txt");
            if (!Files.exists(readme)) Files.write(readme, README.getBytes(StandardCharsets.UTF_8));
            Path controller = dir.resolve("example-controller");
            if (!Files.exists(controller)) {
                StreamLayout l = StreamLayout.standard(PadType.XBOX);
                Png.write(drawBody(l, WHITE_COLORS), controller.resolve("controller.png"));
                String layout = "# Where each button goes on a " + StreamLayout.W + " x " + StreamLayout.H
                        + " grid: centre x, centre y, size.\n# Delete the lines you don't change.\n" + l.describe();
                Files.write(controller.resolve("layout.properties"), layout.getBytes(StandardCharsets.UTF_8));
            }
            Path buttons = dir.resolve("example-buttons");
            if (!Files.exists(buttons)) {
                for (Button b : Button.values()) {
                    Png.write(GlyphAtlas.glyph(b, PadType.XBOX, false), buttons.resolve(b.id + ".png"));
                    Png.write(GlyphAtlas.glyph(b, PadType.XBOX, true), buttons.resolve(b.id + "_pressed.png"));
                }
            }
        } catch (IOException e) {
            Log.warn("Could not make the examples in " + dir, e);
        }
    }

    /** Opens a folder in the system's file manager. */
    public static void open(Path folder) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String path = folder.toAbsolutePath().toString();
        String[] cmd = os.contains("win") ? new String[]{"explorer", path}
                : os.contains("mac") ? new String[]{"open", path} : new String[]{"xdg-open", path};
        try {
            new ProcessBuilder(cmd).start();
        } catch (IOException e) {
            Log.warn("Could not open " + path, e);
        }
    }

    private static final String README = ""
            + "Resin Controller stream overlay skins\r\n"
            + "======================================\r\n\r\n"
            + "Each folder here is a skin. Pick it in Controller settings > Stream overlay.\r\n"
            + "A folder can be a controller skin, a button skin, or both.\r\n\r\n"
            + "Controller skin\r\n"
            + "  controller.png      The controller picture. Best at " + StreamLayout.W * RES + " x " + StreamLayout.H * RES
            + " (any size with the same shape works).\r\n"
            + "  layout.properties   Optional. Moves buttons: a = 90, 46, 9 (centre x, centre y, size)\r\n"
            + "                      on a " + StreamLayout.W + " x " + StreamLayout.H + " grid.\r\n\r\n"
            + "Button skin\r\n"
            + "  a.png, a_pressed.png, b.png ...   A picture per button, square, at rest and pressed.\r\n"
            + "  Names: a b x y lb rb lt rt back start guide ls rs up down left right\r\n"
            + "  Buttons without a picture keep the normal glyphs. Without a _pressed picture the\r\n"
            + "  normal one is shown lit up.\r\n\r\n"
            + "Start from example-controller and example-buttons: copy one, rename it, edit the PNGs.\r\n"
            + "After changing files, open the Stream overlay screen again to reload them.\r\n";
}
