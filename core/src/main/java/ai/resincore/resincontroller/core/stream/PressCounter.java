// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.core.stream;

import ai.resincore.resincontroller.core.Log;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

/** Counts button presses for the stream overlay, per button and in all, kept in a file between sessions. */
public final class PressCounter {
    private static final int N = Button.values().length;

    private final long[] counts = new long[N];
    private final boolean[] was = new boolean[N];
    private boolean primed, dirty;

    /** Counts the buttons that went down since the last reading. Buttons already held on the first reading don't count. */
    public void update(GamepadState s, float triggerThreshold) {
        for (Button b : Button.values()) {
            int i = b.ordinal();
            boolean down = s.down(b, triggerThreshold);
            if (primed && down && !was[i]) {
                counts[i]++;
                dirty = true;
            }
            was[i] = down;
        }
        primed = true;
    }

    /** Forgets what is held, so a pad that comes back doesn't count the buttons it is holding. */
    public void unprime() {
        primed = false;
    }

    public long count(Button b) {
        return counts[b.ordinal()];
    }

    public long total() {
        long t = 0;
        for (long c : counts) t += c;
        return t;
    }

    public void reset() {
        for (int i = 0; i < N; i++) counts[i] = 0;
        dirty = true;
    }

    public boolean dirty() {
        return dirty;
    }

    /** 1,234 */
    public static String full(long n) {
        return String.format(Locale.ROOT, "%,d", n);
    }

    /** Short, for under a button: 999, 1.2k, 12k, 1.2M. */
    public static String brief(long n) {
        if (n < 1000) return Long.toString(n);
        if (n < 10_000) return String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace(".0k", "k");
        if (n < 1_000_000) return (n / 1000) + "k";
        if (n < 10_000_000) return String.format(Locale.ROOT, "%.1fM", n / 1_000_000.0).replace(".0M", "M");
        return (n / 1_000_000) + "M";
    }

    public void load(Path file) {
        if (!Files.isRegularFile(file)) return;
        Properties p = new Properties();
        try {
            InputStream in = Files.newInputStream(file);
            try {
                p.load(in);
            } finally {
                in.close();
            }
        } catch (IOException e) {
            Log.warn("Could not read " + file, e);
            return;
        }
        for (Button b : Button.values()) {
            try {
                counts[b.ordinal()] = Math.max(0L, Long.parseLong(p.getProperty(b.id, "0").trim()));
            } catch (NumberFormatException ignored) {
                counts[b.ordinal()] = 0L;
            }
        }
        dirty = false;
    }

    /** Writes the counts if they changed since the last load or save. */
    public void save(Path file) {
        if (!dirty) return;
        Properties p = new Properties();
        for (Button b : Button.values()) p.setProperty(b.id, Long.toString(counts[b.ordinal()]));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            OutputStream out = Files.newOutputStream(tmp);
            try {
                p.store(out, "Resin Controller button presses, for the stream overlay");
            } finally {
                out.close();
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException e) {
            Log.warn("Could not save " + file, e);
        }
    }
}
