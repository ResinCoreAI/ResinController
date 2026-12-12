// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.Log;
import net.minecraft.network.chat.TranslatableComponent;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Translated text that never shows raw keys. Fabric Loader on its own doesn't add mods' assets to the game's
 * resources (Fabric API does), so the English file is also read straight from the jar and used as the fallback;
 * a language file from the resources, when there is one, still wins.
 */
public final class Text {
    private static final Map<String, String> ENGLISH = load();

    private Text() {}

    private static Map<String, String> load() {
        Map<String, String> map = new HashMap<String, String>();
        try (InputStream in = Text.class.getResourceAsStream("/assets/resincontroller/lang/en_us.json")) {
            if (in == null) return map;
            // Gson 2.8.0 (1.16.5) has no static JsonParser.parseReader.
            JsonObject json = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, com.google.gson.JsonElement> e : json.entrySet()) map.put(e.getKey(), e.getValue().getAsString());
        } catch (Exception e) {
            Log.warn("Could not read the built-in English text", e);
        }
        return map;
    }

    public static MutableComponent tr(String key, Object... args) {
        String fallback = ENGLISH.get(key);
        // Before 1.19.4 there is no translatable text with a fallback. A key the game doesn't know is shown as the key
        // itself, with its %s filled in, so the English text works as a key of its own.
        if (fallback == null || Language.getInstance().has(key)) return new TranslatableComponent(key, args);
        return new TranslatableComponent(fallback, args);
    }
}
