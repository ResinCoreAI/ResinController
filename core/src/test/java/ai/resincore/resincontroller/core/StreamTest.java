// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.glyph.Canvas;
import ai.resincore.resincontroller.core.glyph.GlyphAtlas;
import ai.resincore.resincontroller.core.glyph.Png;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadType;
import ai.resincore.resincontroller.core.stream.PressCounter;
import ai.resincore.resincontroller.core.stream.StreamLayout;
import ai.resincore.resincontroller.core.stream.StreamSkins;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class StreamTest {
    @Test
    void pngRoundTrip() throws Exception {
        Canvas c = new Canvas(5, 3);
        for (int i = 0; i < c.argb.length; i++) c.argb[i] = (i * 40) << 24 | i * 0x0F0A05;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Png.write(c, out);
        Canvas back = Png.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(5, back.width);
        assertEquals(3, back.height);
        assertArrayEquals(c.argb, back.argb);
    }

    @Test
    void pngRejectsJunk() {
        assertThrows(java.io.IOException.class, () -> Png.read(new ByteArrayInputStream(new byte[]{1, 2, 3, 4, 5, 6, 7, 8})));
    }

    @Test
    void counterCountsPressesNotHolds() {
        PressCounter c = new PressCounter();
        GamepadState s = new GamepadState();
        s.set(Button.A, true);
        c.update(s, 0.4f); // held when first seen: not a press
        assertEquals(0, c.count(Button.A));
        c.update(s, 0.4f);
        assertEquals(0, c.count(Button.A));
        s.set(Button.A, false);
        c.update(s, 0.4f);
        s.set(Button.A, true);
        c.update(s, 0.4f);
        s.setTrigger(Axis.RIGHT_TRIGGER, 0.5f);
        c.update(s, 0.4f);
        assertEquals(1, c.count(Button.A));
        assertEquals(1, c.count(Button.RIGHT_TRIGGER));
        assertEquals(2, c.total());
        assertTrue(c.dirty());
        c.reset();
        assertEquals(0, c.total());
    }

    @Test
    void counterSavesAndLoads(@TempDir Path dir) {
        PressCounter c = new PressCounter();
        GamepadState s = new GamepadState();
        c.update(s, 0.4f);
        for (int i = 0; i < 3; i++) {
            s.set(Button.B, true);
            c.update(s, 0.4f);
            s.set(Button.B, false);
            c.update(s, 0.4f);
        }
        Path f = dir.resolve("counter.properties");
        c.save(f);
        assertFalse(c.dirty());
        PressCounter back = new PressCounter();
        back.load(f);
        assertEquals(3, back.count(Button.B));
        assertEquals(3, back.total());
    }

    @Test
    void counterText() {
        assertEquals("999", PressCounter.brief(999));
        assertEquals("1k", PressCounter.brief(1000));
        assertEquals("1.2k", PressCounter.brief(1234));
        assertEquals("45k", PressCounter.brief(45_678));
        assertEquals("1.5M", PressCounter.brief(1_500_000));
        assertEquals("1,234,567", PressCounter.full(1_234_567));
    }

    @Test
    void layoutHasEveryButtonInside() {
        for (PadType t : PadType.values()) {
            StreamLayout l = StreamLayout.standard(t);
            for (Button b : Button.values()) {
                float[] p = l.place(b);
                assertNotNull(p, b.id);
                assertTrue(p[0] - p[2] / 2 >= 0 && p[0] + p[2] / 2 <= StreamLayout.W, b.id);
                assertTrue(p[1] - p[2] / 2 >= 0 && p[1] + p[2] / 2 <= StreamLayout.H, b.id);
            }
        }
    }

    @Test
    void layoutFileMovesButtons() {
        Properties p = new Properties();
        p.setProperty("a", "10, 20, 12");
        p.setProperty("b", "15,25");
        p.setProperty("x", "junk");
        StreamLayout l = StreamLayout.standard(PadType.XBOX).with(p);
        assertArrayEquals(new float[]{10, 20, 12}, l.place(Button.A));
        assertEquals(15, l.place(Button.B)[0]);
        assertEquals(StreamLayout.standard(PadType.XBOX).place(Button.B)[2], l.place(Button.B)[2]);
        assertArrayEquals(StreamLayout.standard(PadType.XBOX).place(Button.X), l.place(Button.X));
    }

    @Test
    void skinsFromFolders(@TempDir Path dir) throws Exception {
        StreamSkins skins = new StreamSkins(dir.resolve("skins"));
        assertEquals(3, skins.bodyNames().size());
        skins.writeExamples();
        assertTrue(Files.isRegularFile(dir.resolve("skins/README.txt")));
        assertTrue(skins.bodyNames().contains("example-controller"));
        assertTrue(skins.buttonNames().contains("example-buttons"));
        assertFalse(skins.buttonNames().contains("example-controller"));

        Canvas body = skins.body("example-controller", PadType.XBOX, 1f);
        assertEquals(StreamLayout.W * StreamSkins.RES, body.width);
        assertNotNull(skins.button("example-buttons", Button.A, true));
        assertNull(skins.button("auto", Button.A, false));
        assertNull(skins.body(StreamSkins.NONE, PadType.XBOX, 1f));
        // The example layout file says where things already are.
        assertArrayEquals(StreamLayout.standard(PadType.XBOX).place(Button.RIGHT_STICK),
                skins.layout("example-controller", PadType.XBOX).place(Button.RIGHT_STICK));
        // Half opacity halves alpha.
        Canvas half = skins.body(StreamSkins.DARK, PadType.XBOX, 0.5f);
        Canvas full = skins.body(StreamSkins.DARK, PadType.XBOX, 1f);
        int i = (40 * StreamSkins.RES) * full.width + 60 * StreamSkins.RES;
        assertEquals(255, full.argb[i] >>> 24);
        assertEquals(128, half.argb[i] >>> 24, 1);
    }

    @Test
    void skinNamesStayInTheFolder() {
        assertTrue(StreamSkins.safeName("My skin_2"));
        assertFalse(StreamSkins.safeName(".."));
        assertFalse(StreamSkins.safeName("../x"));
        assertFalse(StreamSkins.safeName("a/b"));
        assertFalse(StreamSkins.safeName("C:x"));
    }

    @Test
    void streamSettingsStartOffAndRoundTrip(@TempDir Path dir) {
        Config c = new Config();
        assertFalse(c.streamOverlay);
        assertFalse(c.streamCounter);
        assertFalse(c.streamMenus);
        c.streamOverlay = true;
        c.streamSkin = "my skin";
        c.streamScale = 2f;
        Path f = dir.resolve("c.properties");
        c.save(f);
        Config back = Config.load(f);
        assertTrue(back.streamOverlay);
        assertEquals("my skin", back.streamSkin);
        assertEquals(2f, back.streamScale);
    }

    /** Pictures of the overlay, to look at: core/build/stream-*.png. */
    @Test
    void preview() throws Exception {
        StreamSkins skins = new StreamSkins(Paths.get("build/no-skins"));
        String[] bodies = {StreamSkins.DARK, StreamSkins.WHITE};
        PadType[] types = {PadType.XBOX, PadType.PLAYSTATION};
        int k = StreamSkins.RES, w = StreamLayout.W * k, h = StreamLayout.H * k;
        Canvas sheet = new Canvas(w * 2, h * 2);
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                StreamLayout l = StreamLayout.standard(types[col]);
                Canvas body = skins.body(bodies[row], types[col], 1f);
                blit(sheet, body, col * w, row * h, w, h);
                for (Button b : Button.values()) {
                    float[] p = l.place(b);
                    boolean pressed = b == Button.A || b == Button.RIGHT_TRIGGER || b == Button.DPAD_LEFT;
                    Canvas g = GlyphAtlas.glyph(b, types[col], pressed);
                    int s = Math.round(p[2] * k);
                    blit(sheet, g, col * w + Math.round((p[0] - p[2] / 2) * k), row * h + Math.round((p[1] - p[2] / 2) * k), s, s);
                }
            }
        }
        Files.createDirectories(Paths.get("build"));
        Png.write(sheet, Paths.get("build/stream-preview.png"));
        new StreamSkins(Paths.get("build/stream-skins")).writeExamples();
    }

    /** Nearest-neighbour scaled, alpha over. */
    private static void blit(Canvas dst, Canvas src, int x0, int y0, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int dx = x0 + x, dy = y0 + y;
                if (dx < 0 || dy < 0 || dx >= dst.width || dy >= dst.height) continue;
                int s = src.argb[(y * src.height / h) * src.width + x * src.width / w];
                float a = (s >>> 24) / 255f;
                if (a <= 0) continue;
                int d = dst.argb[dy * dst.width + dx];
                int r = Math.round(((s >> 16) & 255) * a + ((d >> 16) & 255) * (1 - a));
                int g = Math.round(((s >> 8) & 255) * a + ((d >> 8) & 255) * (1 - a));
                int bl = Math.round((s & 255) * a + (d & 255) * (1 - a));
                int da = Math.round(255 * (a + ((d >>> 24) / 255f) * (1 - a)));
                dst.argb[dy * dst.width + dx] = da << 24 | r << 16 | g << 8 | bl;
            }
        }
    }
}
