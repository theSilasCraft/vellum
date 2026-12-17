import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders white-on-transparent glyph atlases (one cell per glyph) plus JSON metrics for Vellum.
 * The game tints the atlas at runtime, so one white atlas per weight is enough.
 *
 * <p>Run from vellum/: {@code java tools/FontForge.java}</p>
 */
public final class FontForge {

    private static final String CINZEL = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .,:;'-&!?/";

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path pngOut = Path.of("src/main/resources/assets/vellum/textures/font");
        Path jsonOut = Path.of("src/main/resources/assets/vellum/font");
        Files.createDirectories(pngOut);
        Files.createDirectories(jsonOut);

        Path src = Path.of("tools/src");
        String ascii = buildAscii();
        bake(src.resolve("Inter-Regular.ttf"), pngOut, jsonOut, "inter_regular", 96, 128, 1536, ascii);
        bake(src.resolve("Inter-Medium.ttf"), pngOut, jsonOut, "inter_medium", 96, 128, 1536, ascii);
        bake(src.resolve("Inter-SemiBold.ttf"), pngOut, jsonOut, "inter_semibold", 96, 128, 1536, ascii);
        bake(src.resolve("Cinzel-Black.ttf"), pngOut, jsonOut, "cinzel_black", 168, 256, 2048, CINZEL);
    }

    private static String buildAscii() {
        StringBuilder sb = new StringBuilder();
        for (char c = 32; c < 127; c++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private static void bake(Path fontFile, Path pngOut, Path jsonOut, String name,
                             int size, int cell, int atlasSize, String charset)
            throws IOException, FontFormatException {
        Font base = Font.createFont(Font.TRUETYPE_FONT, fontFile.toFile());
        Font font = base.deriveFont(Font.PLAIN, (float) size);
        BufferedImage probe = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(font);
        FontMetrics fm = pg.getFontMetrics();
        FontRenderContext frc = pg.getFontRenderContext();
        int ascent = fm.getAscent();
        int descent = fm.getDescent();
        int pad = 8;
        // A glyph must fit its cell with padding, or it bleeds into the neighbouring cell and the
        // atlas shows clipped letters. Shrink the bake size until it fits.
        while (ascent + descent + pad * 2 > cell && size > 32) {
            size -= 4;
            font = base.deriveFont(Font.PLAIN, (float) size);
            pg.setFont(font);
            fm = pg.getFontMetrics();
            ascent = fm.getAscent();
            descent = fm.getDescent();
        }
        pg.dispose();
        if (ascent + descent + pad * 2 > cell) {
            throw new IllegalStateException(name + " does not fit a " + cell + "px cell");
        }
        System.out.println("  fitted at " + size + "px (ascent " + ascent + ", descent " + descent + ")");

        List<Character> chars = new ArrayList<>();
        for (int i = 0; i < charset.length(); i++) {
            chars.add(charset.charAt(i));
        }
        int cols = atlasSize / cell;
        int rows = (chars.size() + cols - 1) / cols;
        if (rows * cell > atlasSize) {
            throw new IllegalStateException("atlas too small for " + name);
        }

        BufferedImage atlas = new BufferedImage(atlasSize, atlasSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.setFont(font);

        StringBuilder json = new StringBuilder(4096);
        json.append("{\n  \"atlas\": \"").append(name).append("\",\n");
        json.append("  \"atlasSize\": ").append(atlasSize).append(",\n");
        json.append("  \"cell\": ").append(cell).append(",\n");
        json.append("  \"size\": ").append(size).append(",\n");
        json.append("  \"ascent\": ").append(ascent).append(",\n");
        json.append("  \"descent\": ").append(descent).append(",\n");
        json.append("  \"pad\": ").append(pad).append(",\n");

        float digitAdvance = 0f;
        for (char c : chars) {
            if (c >= '0' && c <= '9') {
                GlyphVector gv = font.createGlyphVector(frc, String.valueOf(c));
                digitAdvance = Math.max(digitAdvance, (float) gv.getGlyphPosition(1).getX());
            }
        }
        json.append("  \"digitAdvance\": ").append(round(digitAdvance)).append(",\n  \"glyphs\": {");

        int index = 0;
        for (char c : chars) {
            int col = index % cols;
            int row = index / cols;
            int x = col * cell;
            int y = row * cell;
            g.drawString(String.valueOf(c), x + pad, y + pad + ascent);

            GlyphVector gv = font.createGlyphVector(frc, String.valueOf(c));
            float advance = (float) gv.getGlyphPosition(1).getX();
            json.append(index == 0 ? "\n" : ",\n");
            json.append("    \"").append(escape(c)).append("\": {\"col\": ").append(col)
                    .append(", \"row\": ").append(row)
                    .append(", \"advance\": ").append(round(advance)).append("}");
            index++;
        }
        json.append("\n  }\n}\n");
        g.dispose();

        ImageIO.write(atlas, "png", pngOut.resolve(name + ".png").toFile());
        Files.writeString(jsonOut.resolve(name + ".json"), json.toString(), StandardCharsets.UTF_8);
        System.out.println("font " + name + " -> " + atlasSize + "px atlas, " + chars.size()
                + " glyphs, ascent " + ascent + ", descent " + descent + ", cell " + cell);
    }

    private static String escape(char c) {
        return switch (c) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            default -> String.valueOf(c);
        };
    }

    private static String round(float value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value);
    }
}
