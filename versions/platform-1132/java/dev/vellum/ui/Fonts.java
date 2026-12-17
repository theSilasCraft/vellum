package dev.vellum.ui;

import dev.vellum.Vellum;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Lazily loaded atlas set. A missing atlas never hides the UI: text drops back to the vanilla
 * font and the mod keeps working.
 */
public final class Fonts {

    public static GlyphFont regular;
    public static GlyphFont medium;
    public static GlyphFont semibold;
    public static GlyphFont cinzel;

    private static boolean loaded;
    private static boolean failed;

    private Fonts() {
    }

    public static void ensureLoaded() {
        if (loaded || failed) {
            return;
        }
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.getResourceManager() == null) {
                return;
            }
            regular = load(client.getResourceManager(), "inter_regular");
            medium = load(client.getResourceManager(), "inter_medium");
            semibold = load(client.getResourceManager(), "inter_semibold");
            cinzel = load(client.getResourceManager(), "cinzel_black");
            loaded = regular != null && medium != null && semibold != null && cinzel != null;
            if (!loaded) {
                failed = true;
                Vellum.LOG.warn("Font atlases unavailable; using the vanilla font");
            }
        } catch (Throwable t) {
            failed = true;
            Vellum.LOG.warn("Font loading failed", t);
        }
    }

    private static GlyphFont load(ResourceManager manager, String name) {
        Identifier metrics = Vellum.id("font/" + name + ".json");
        try {
            Resource resource = manager.getResource(metrics);
            if (resource == null) {
                return null;
            }
            try (Resource closeable = resource;
                 InputStreamReader reader = new InputStreamReader(closeable.getInputStream(), StandardCharsets.UTF_8)) {
                Optional<GlyphFont> parsed = GlyphFont.parse(name, reader);
                return parsed.isPresent() ? parsed.get() : null;
            }
        } catch (Exception e) {
            Vellum.LOG.warn("Could not load font {}: {}", name, e.toString());
            return null;
        }
    }

    public static boolean ready() {
        ensureLoaded();
        return loaded;
    }

    public static GlyphFont forStyle(int style) {
        ensureLoaded();
        if (style == Theme.STYLE_DISPLAY) {
            return cinzel;
        }
        if (style == Theme.STYLE_TITLE) {
            return semibold != null ? semibold : medium;
        }
        if (style == Theme.STYLE_MEDIUM) {
            return medium;
        }
        return regular;
    }
}
