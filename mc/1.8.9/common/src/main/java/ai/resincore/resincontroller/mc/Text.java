// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.resources.I18n;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.Map;

/**
 * Translated text that never shows raw keys. The English strings are read straight from the jar (Legacy Fabric without
 * its API doesn't load mods' language files); a translation from a resource pack, when the game has one, still wins.
 */
public final class Text {
    private static final Map<String, String> ENGLISH = load();

    private Text() {}

    private static Map<String, String> load() {
        Map<String, String> map = new HashMap<String, String>();
        InputStream in = Text.class.getResourceAsStream("/assets/resincontroller/lang/en_us.json");
        if (in == null) return map;
        try {
            JsonObject json = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : json.entrySet()) map.put(e.getKey(), e.getValue().getAsString());
        } catch (Exception e) {
            Log.warn("Could not read the built-in English text", e);
        } finally {
            try {
                in.close();
            } catch (Exception ignored) {
                // nothing to do
            }
        }
        return map;
    }

    public static String tr(String key, Object... args) {
        String s = I18n.format(key, args);
        if (!s.equals(key)) return s;
        String fallback = ENGLISH.get(key);
        if (fallback == null) return key;
        try {
            return String.format(fallback, args);
        } catch (IllegalFormatException e) {
            return fallback;
        }
    }
}
