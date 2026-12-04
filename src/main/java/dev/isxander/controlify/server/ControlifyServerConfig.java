package dev.isxander.controlify.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.isxander.controlify.platform.main.PlatformMainUtil;
import dev.isxander.controlify.utils.CUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side policies, stored in config/controlify.json as plain JSON
 * (same file and keys as before, so existing server configs keep working).
 */
public class ControlifyServerConfig {
    public static final Handler HANDLER = new Handler();

    public boolean reachAroundPolicy = true;
    public boolean noFlyDriftPolicy = true;
    public boolean enforceKeyboardLikeMovement = false;

    public static final class Handler {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
        private ControlifyServerConfig instance = new ControlifyServerConfig();

        private Handler() {
        }

        private static Path path() {
            return PlatformMainUtil.getConfigDir().resolve("controlify.json");
        }

        public ControlifyServerConfig instance() {
            return instance;
        }

        public void load() {
            Path path = path();
            if (!Files.exists(path)) return;
            try {
                ControlifyServerConfig loaded = GSON.fromJson(Files.readString(path), ControlifyServerConfig.class);
                if (loaded != null) instance = loaded;
            } catch (IOException | JsonParseException e) {
                CUtil.LOGGER.error("Failed to read " + path + ", using defaults", e);
            }
        }

        public void save() {
            Path path = path();
            try {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(instance));
            } catch (IOException e) {
                CUtil.LOGGER.error("Failed to write " + path, e);
            }
        }
    }
}
