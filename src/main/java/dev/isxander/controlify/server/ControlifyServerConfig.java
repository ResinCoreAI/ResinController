package dev.isxander.controlify.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.isxander.controlify.utils.Log;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side policies, stored in config/controlify.json as plain JSON
 * (same file and keys as before, so existing server configs keep working).
 */
public class ControlifyServerConfig {
    public static final Instance INSTANCE = new Instance();

    public boolean reachAroundPolicy = true;
    public boolean noFlyDriftPolicy = true;

    public static final class Instance {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
        private ControlifyServerConfig config = new ControlifyServerConfig();

        private Instance() {
        }

        private static Path path() {
            return FabricLoader.getInstance().getConfigDir().resolve("controlify.json");
        }

        public ControlifyServerConfig getConfig() {
            return config;
        }

        public void load() {
            Path path = path();
            if (!Files.exists(path)) return;
            try {
                ControlifyServerConfig loaded = GSON.fromJson(Files.readString(path), ControlifyServerConfig.class);
                if (loaded != null) config = loaded;
            } catch (IOException | JsonParseException e) {
                Log.LOGGER.error("Failed to read " + path + ", using defaults", e);
            }
        }

        public void save() {
            Path path = path();
            try {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(config));
            } catch (IOException e) {
                Log.LOGGER.error("Failed to write " + path, e);
            }
        }
    }
}
