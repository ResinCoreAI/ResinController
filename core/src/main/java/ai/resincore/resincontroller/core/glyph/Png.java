// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.glyph;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Reads and writes PNG files as {@link Canvas}es, so skins work the same on every game version. Reads every
 * non-interlaced PNG: grey, RGB, palette, with or without alpha, 1 to 16 bits. Writes 8-bit RGBA.
 */
public final class Png {
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    /** Bigger than any skin needs; keeps a broken or hostile file from eating memory. */
    private static final int MAX_SIDE = 4096;

    private Png() {}

    public static Canvas read(Path file) throws IOException {
        InputStream in = Files.newInputStream(file);
        try {
            return read(in);
        } finally {
            in.close();
        }
    }

    public static Canvas read(InputStream raw) throws IOException {
        DataInputStream in = new DataInputStream(raw);
        byte[] sig = new byte[8];
        in.readFully(sig);
        for (int i = 0; i < 8; i++) if (sig[i] != SIGNATURE[i]) throw new IOException("Not a PNG file");
        int width = -1, height = -1, depth = 0, type = 0;
        int[] palette = null;
        byte[] paletteAlpha = null;
        int[] transparent = null;
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        while (true) {
            int length;
            try {
                length = in.readInt();
            } catch (EOFException e) {
                break;
            }
            if (length < 0 || length > (64 << 20)) throw new IOException("Bad PNG chunk");
            byte[] name = new byte[4];
            in.readFully(name);
            byte[] body = new byte[length];
            in.readFully(body);
            in.readInt(); // CRC, not checked
            String chunk = new String(name, "US-ASCII");
            if (chunk.equals("IHDR")) {
                width = int32(body, 0);
                height = int32(body, 4);
                depth = body[8] & 0xFF;
                type = body[9] & 0xFF;
                if (body[12] != 0) throw new IOException("Interlaced PNGs are not supported, save it without interlacing");
                if (width <= 0 || height <= 0 || width > MAX_SIDE || height > MAX_SIDE) throw new IOException("PNG too large");
            } else if (chunk.equals("PLTE")) {
                palette = new int[length / 3];
                for (int i = 0; i < palette.length; i++) {
                    palette[i] = 0xFF000000 | (body[i * 3] & 0xFF) << 16 | (body[i * 3 + 1] & 0xFF) << 8 | (body[i * 3 + 2] & 0xFF);
                }
            } else if (chunk.equals("tRNS")) {
                if (type == 3) {
                    paletteAlpha = body;
                } else if (type == 0 && length >= 2) {
                    transparent = new int[]{int16(body, 0)};
                } else if (type == 2 && length >= 6) {
                    transparent = new int[]{int16(body, 0), int16(body, 2), int16(body, 4)};
                }
            } else if (chunk.equals("IDAT")) {
                data.write(body);
            } else if (chunk.equals("IEND")) {
                break;
            }
        }
        if (width < 0) throw new IOException("PNG has no header");
        int channels;
        switch (type) {
            case 0: channels = 1; break;
            case 2: channels = 3; break;
            case 3: channels = 1; break;
            case 4: channels = 2; break;
            case 6: channels = 4; break;
            default: throw new IOException("Unknown PNG colour type " + type);
        }
        if (type == 3 && palette == null) throw new IOException("PNG palette missing");
        int bitsPerPixel = channels * depth;
        int stride = (width * bitsPerPixel + 7) / 8;
        int bpp = Math.max(1, bitsPerPixel / 8);
        byte[] pixels = inflate(data.toByteArray(), (stride + 1) * height);
        byte[] prev = new byte[stride], cur = new byte[stride];
        Canvas c = new Canvas(width, height);
        int pos = 0;
        for (int y = 0; y < height; y++) {
            int filter = pixels[pos++] & 0xFF;
            System.arraycopy(pixels, pos, cur, 0, stride);
            pos += stride;
            unfilter(filter, cur, prev, bpp);
            for (int x = 0; x < width; x++) c.argb[y * width + x] = pixel(cur, x, type, depth, palette, paletteAlpha, transparent);
            byte[] t = prev;
            prev = cur;
            cur = t;
        }
        return c;
    }

    private static byte[] inflate(byte[] in, int size) throws IOException {
        Inflater inf = new Inflater();
        inf.setInput(in);
        byte[] out = new byte[size];
        try {
            int n = 0;
            while (n < size && !inf.finished()) {
                int got = inf.inflate(out, n, size - n);
                if (got == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                n += got;
            }
            if (n < size) throw new IOException("PNG data is cut short");
        } catch (DataFormatException e) {
            throw new IOException("Broken PNG data", e);
        } finally {
            inf.end();
        }
        return out;
    }

    private static void unfilter(int filter, byte[] cur, byte[] prev, int bpp) throws IOException {
        for (int i = 0; i < cur.length; i++) {
            int a = i >= bpp ? cur[i - bpp] & 0xFF : 0;
            int b = prev[i] & 0xFF;
            int c = i >= bpp ? prev[i - bpp] & 0xFF : 0;
            int x = cur[i] & 0xFF;
            switch (filter) {
                case 0: break;
                case 1: x += a; break;
                case 2: x += b; break;
                case 3: x += (a + b) >> 1; break;
                case 4: x += paeth(a, b, c); break;
                default: throw new IOException("Bad PNG filter " + filter);
            }
            cur[i] = (byte) x;
        }
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
        return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
    }

    /** Sample {@code i} of a row, scaled to 0..255 (or its raw value for palette indexes). */
    private static int sample(byte[] row, int i, int depth) {
        switch (depth) {
            case 16: return row[i * 2] & 0xFF;
            case 8: return row[i] & 0xFF;
            default:
                int perByte = 8 / depth;
                int v = (row[i / perByte] >> (8 - depth * (i % perByte + 1))) & ((1 << depth) - 1);
                return v;
        }
    }

    private static int raw16(byte[] row, int i, int depth) {
        if (depth == 16) return (row[i * 2] & 0xFF) << 8 | (row[i * 2 + 1] & 0xFF);
        return sample(row, i, depth);
    }

    private static int pixel(byte[] row, int x, int type, int depth, int[] palette, byte[] paletteAlpha, int[] transparent) {
        int scale = depth < 8 ? 255 / ((1 << depth) - 1) : 1;
        switch (type) {
            case 0: {
                int raw = raw16(row, x, depth);
                int g = sample(row, x, depth) * scale;
                int a = transparent != null && transparent[0] == raw ? 0 : 255;
                return a << 24 | g << 16 | g << 8 | g;
            }
            case 2: {
                int r = sample(row, x * 3, depth), g = sample(row, x * 3 + 1, depth), b = sample(row, x * 3 + 2, depth);
                int a = 255;
                if (transparent != null && raw16(row, x * 3, depth) == transparent[0] && raw16(row, x * 3 + 1, depth) == transparent[1]
                        && raw16(row, x * 3 + 2, depth) == transparent[2]) a = 0;
                return a << 24 | r << 16 | g << 8 | b;
            }
            case 3: {
                int i = sample(row, x, depth);
                if (i >= palette.length) return 0;
                int a = paletteAlpha != null && i < paletteAlpha.length ? paletteAlpha[i] & 0xFF : 255;
                return (palette[i] & 0xFFFFFF) | a << 24;
            }
            case 4: {
                int g = sample(row, x * 2, depth), a = sample(row, x * 2 + 1, depth);
                return a << 24 | g << 16 | g << 8 | g;
            }
            default: {
                int r = sample(row, x * 4, depth), g = sample(row, x * 4 + 1, depth), b = sample(row, x * 4 + 2, depth);
                int a = sample(row, x * 4 + 3, depth);
                return a << 24 | r << 16 | g << 8 | b;
            }
        }
    }

    public static void write(Canvas c, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        OutputStream out = Files.newOutputStream(file);
        try {
            write(c, out);
        } finally {
            out.close();
        }
    }

    public static void write(Canvas c, OutputStream out) throws IOException {
        out.write(SIGNATURE);
        byte[] header = new byte[13];
        put32(header, 0, c.width);
        put32(header, 4, c.height);
        header[8] = 8;
        header[9] = 6;
        chunk(out, "IHDR", header);
        byte[] raw = new byte[(c.width * 4 + 1) * c.height];
        int p = 0;
        for (int y = 0; y < c.height; y++) {
            raw[p++] = 0;
            for (int x = 0; x < c.width; x++) {
                int argb = c.argb[y * c.width + x];
                raw[p++] = (byte) (argb >> 16);
                raw[p++] = (byte) (argb >> 8);
                raw[p++] = (byte) argb;
                raw[p++] = (byte) (argb >>> 24);
            }
        }
        Deflater def = new Deflater(Deflater.BEST_COMPRESSION);
        def.setInput(raw);
        def.finish();
        ByteArrayOutputStream z = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!def.finished()) z.write(buf, 0, def.deflate(buf));
        def.end();
        chunk(out, "IDAT", z.toByteArray());
        chunk(out, "IEND", new byte[0]);
    }

    private static void chunk(OutputStream out, String name, byte[] body) throws IOException {
        byte[] len = new byte[4];
        put32(len, 0, body.length);
        out.write(len);
        byte[] n = name.getBytes("US-ASCII");
        out.write(n);
        out.write(body);
        CRC32 crc = new CRC32();
        crc.update(n);
        crc.update(body);
        byte[] sum = new byte[4];
        put32(sum, 0, (int) crc.getValue());
        out.write(sum);
    }

    private static int int32(byte[] b, int at) {
        return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | (b[at + 3] & 0xFF);
    }

    private static int int16(byte[] b, int at) {
        return (b[at] & 0xFF) << 8 | (b[at + 1] & 0xFF);
    }

    private static void put32(byte[] b, int at, int v) {
        b[at] = (byte) (v >>> 24);
        b[at + 1] = (byte) (v >>> 16);
        b[at + 2] = (byte) (v >>> 8);
        b[at + 3] = (byte) v;
    }
}
