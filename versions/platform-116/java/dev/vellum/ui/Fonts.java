package dev.vellum.ui;

import dev.vellum.Vellum;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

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
            if (Minecraft.getInstance().getResourceManager() == null) {
                return;
            }
            regular = load("inter_regular");
            medium = load("inter_medium");
            semibold = load("inter_semibold");
            cinzel = load("cinzel_black");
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

    private static GlyphFont load(String name) {
        ResourceLocation metrics = Vellum.id("font/" + name + ".json");
        try {
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(metrics);
            if (resource == null) {
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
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
