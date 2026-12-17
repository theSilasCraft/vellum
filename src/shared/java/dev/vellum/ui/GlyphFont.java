package dev.vellum.ui;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A high-resolution glyph atlas plus metrics. Text at 6-40 px stays crisp at every GUI scale
 * instead of turning into blocks like the vanilla bitmap font.
 *
 * <p>Parsing is game-free; each game version only supplies the resource stream.</p>
 */
public final class GlyphFont {

    private static final Gson GSON = new Gson();

    public final String name;
    public final int atlasSize;
    public final int cell;
    public final float size;
    public final float ascent;
    public final float descent;
    public final float pad;
    public final float digitAdvance;
    public final float fallbackAdvance;
    private final Glyph[] ascii = new Glyph[128];
    private final Map<Character, Glyph> extras = new HashMap<>();
    private Tex atlasTex;

    private GlyphFont(String name, int atlasSize, int cell, float size,
                      float ascent, float descent, float pad, float digitAdvance) {
        this.name = name;
        this.atlasSize = atlasSize;
        this.cell = cell;
        this.size = size;
        this.ascent = ascent;
        this.descent = descent;
        this.pad = pad;
        this.digitAdvance = digitAdvance;
        this.fallbackAdvance = size * 0.5f;
    }

    public static Optional<GlyphFont> parse(String name, Reader reader) {
        try {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            GlyphFont font = new GlyphFont(name,
                    json.get("atlasSize").getAsInt(),
                    json.get("cell").getAsInt(),
                    json.get("size").getAsFloat(),
                    json.get("ascent").getAsFloat(),
                    json.get("descent").getAsFloat(),
                    json.get("pad").getAsFloat(),
                    json.get("digitAdvance").getAsFloat());
            JsonObject glyphs = json.getAsJsonObject("glyphs");
            for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : glyphs.entrySet()) {
                String key = entry.getKey();
                if (key.isEmpty()) {
                    continue;
                }
                JsonObject glyph = entry.getValue().getAsJsonObject();
                Glyph value = new Glyph(glyph.get("col").getAsInt(), glyph.get("row").getAsInt(),
                        glyph.get("advance").getAsFloat());
                char c = key.charAt(0);
                if (c < 128) {
                    font.ascii[c] = value;
                } else {
                    font.extras.put(c, value);
                }
            }
            return Optional.of(font);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /** Cached so a text draw does not allocate a texture handle per glyph. */
    public Tex atlasTex() {
        if (atlasTex == null) {
            atlasTex = new Tex("vellum:textures/font/" + name + ".png", atlasSize, atlasSize);
        }
        return atlasTex;
    }

    public Glyph glyph(char c) {
        if (c < 128) {
            return ascii[c];
        }
        return extras.get(c);
    }

    public float advance(char c) {
        Glyph glyph = glyph(c);
        if (glyph == null) {
            return fallbackAdvance;
        }
        return isDigit(c) && digitAdvance > 0 ? digitAdvance : glyph.advance;
    }

    public static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    /** Glyph atlas cell in normalised coordinates. */
    public static final class Glyph {
        private final int col;
        private final int row;
        private final float advance;

        public Glyph(int col, int row, float advance) {
            this.col = col;
            this.row = row;
            this.advance = advance;
        }

        public int col() {
            return col;
        }

        public int row() {
            return row;
        }

        public float advance() {
            return advance;
        }
    }
}
