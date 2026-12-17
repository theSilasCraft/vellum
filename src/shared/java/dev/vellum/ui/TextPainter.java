package dev.vellum.ui;

/** Draws text from the glyph atlases onto any {@link Canvas}. */
public final class TextPainter {

    private TextPainter() {
    }

    public static void draw(Canvas canvas, int style, String text, float x, float baseline,
                            float size, int color, float tracking) {
        if (text == null || text.isEmpty()) {
            return;
        }
        Fonts.ensureLoaded();
        GlyphFont font = Fonts.forStyle(style);
        if (font == null) {
            return;
        }
        Tex atlas = font.atlasTex();
        float scale = size / font.size;
        float pen = x;
        int cellPx = Math.max(1, Math.round(font.cell * scale));
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            GlyphFont.Glyph glyph = font.glyph(ch);
            if (glyph == null || ch == ' ') {
                pen += font.advance(ch) * scale + tracking;
                continue;
            }
            float gx = pen - font.pad * scale;
            float gy = baseline - (font.pad + font.ascent) * scale;
            canvas.region(atlas, Math.round(gx), Math.round(gy), cellPx, cellPx,
                    glyph.col() * (float) font.cell, glyph.row() * (float) font.cell,
                    font.cell, font.cell, color);
            pen += font.advance(ch) * scale + tracking;
        }
    }

    public static float width(int style, String text, float size, float tracking) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        Fonts.ensureLoaded();
        GlyphFont font = Fonts.forStyle(style);
        if (font == null) {
            return text.length() * size * 0.5f;
        }
        float scale = size / font.size;
        float total = 0f;
        for (int i = 0; i < text.length(); i++) {
            total += font.advance(text.charAt(i)) * scale;
            if (i < text.length() - 1) {
                total += tracking;
            }
        }
        return total;
    }

    /** Vanilla-font path used only if the atlases are missing. */
    public static void fallback(Canvas canvas, String text, float x, float baseline, float size, int color) {
        canvas.rawText(text, x, baseline, size, color);
    }

    public static float fallbackWidth(String text, float size) {
        return text.length() * size * 0.5f;
    }
}
