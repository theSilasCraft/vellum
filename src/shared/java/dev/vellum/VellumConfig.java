package dev.vellum;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Small JSON config. Every read has a safe default, so a broken file never blocks the book. */
public final class VellumConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final VellumConfig INSTANCE = new VellumConfig();

    public boolean toastEnabled = true;
    public boolean soundEnabled = true;
    public boolean recordInCreative = true;
    public int scanIntervalTicks = 10;

    private Path file;

    private VellumConfig() {
    }

    public static VellumConfig get() {
        return INSTANCE;
    }

    public void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("vellum").resolve("config.json");
        if (!Files.exists(file)) {
            return;
        }
        try {
            JsonObject json = GSON.fromJson(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), JsonObject.class);
            if (json != null) {
                toastEnabled = read(json, "toastEnabled", toastEnabled);
                soundEnabled = read(json, "soundEnabled", soundEnabled);
                recordInCreative = read(json, "recordInCreative", recordInCreative);
                scanIntervalTicks = Math.max(1, Math.min(200, json.has("scanIntervalTicks")
                        ? json.get("scanIntervalTicks").getAsInt() : scanIntervalTicks));
            }
        } catch (Exception e) {
            Vellum.LOG.warn("Could not read config: {}", e.toString());
        }
    }

    private static boolean read(JsonObject json, String key, boolean fallback) {
        return json.has(key) ? json.get(key).getAsBoolean() : fallback;
    }

    public void save() {
        if (file == null) {
            return;
        }
        JsonObject json = new JsonObject();
        json.addProperty("toastEnabled", toastEnabled);
        json.addProperty("soundEnabled", soundEnabled);
        json.addProperty("recordInCreative", recordInCreative);
        json.addProperty("scanIntervalTicks", scanIntervalTicks);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, GSON.toJson(json).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Vellum.LOG.warn("Could not save config: {}", e.toString());
        }
    }
}
