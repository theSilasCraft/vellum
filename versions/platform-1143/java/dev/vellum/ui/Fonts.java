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
            regular = load("inter_regular").orElse(null);
            medium = load("inter_medium").orElse(null);
            semibold = load("inter_semibold").orElse(null);
            cinzel = load("cinzel_black").orElse(null);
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

    private static Optional<GlyphFont> load(String name) {
        Identifier metrics = Vellum.id("font/" + name + ".json");
        try {
            ResourceManager manager = MinecraftClient.getInstance().getResourceManager();
            if (manager == null) {
                return Optional.empty();
            }
            Resource resource = manager.getResource(metrics);
            if (resource == null) {
                return Optional.empty();
            }
            try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                return GlyphFont.parse(name, reader);
            }
        } catch (Exception e) {
            Vellum.LOG.warn("Could not load font {}: {}", name, e.toString());
            return Optional.empty();
        }
    }

    public static boolean ready() {
        ensureLoaded();
        return loaded;
    }

    public static GlyphFont forStyle(int style) {
        ensureLoaded();
        switch (style) {
            case Theme.STYLE_DISPLAY:
                return cinzel;
            case Theme.STYLE_TITLE:
                return semibold != null ? semibold : medium;
            case Theme.STYLE_MEDIUM:
                return medium;
            default:
                return regular;
        }
    }
}
