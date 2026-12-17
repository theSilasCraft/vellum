package dev.vellum.ui;

/** Drawing surface. One implementation targets {@code GuiGraphics}, another AWT for previews. */
public interface Canvas {

    int width();

    int height();

    void fill(float x1, float y1, float x2, float y2, int argb);

    void gradient(float x1, float y1, float x2, float y2, int top, int bottom);

    void texture(Tex tex, float x, float y, float w, float h, int tint);

    void region(Tex tex, float x, float y, float w, float h, float u, float v, float regionW, float regionH, int tint);

    void text(String text, float x, float baseline, float size, int color, int style, float tracking);

    /** Right-aligned text: {@code x} is the right edge. */
    default void textRight(String text, float rightX, float baseline, float size, int color, int style,
                           float tracking) {
        text(text, rightX - textWidth(text, size, style, tracking), baseline, size, color, style, tracking);
    }

    /** Centred text: {@code x} is the centre. */
    default void textCenter(String text, float centerX, float baseline, float size, int color, int style,
                            float tracking) {
        text(text, centerX - textWidth(text, size, style, tracking) / 2f, baseline, size, color, style, tracking);
    }

    float textWidth(String text, float size, int style, float tracking);

    /** Vanilla font, used only when the shipped atlases are missing. */
    default void rawText(String text, float x, float baseline, float size, int color) {
    }

    /** Draws an item icon, or a quill placeholder when the id is unknown. */
    void item(String itemId, float x, float y, float size);

    void push();

    void pop();

    void translate(float x, float y);

    void scale(float sx, float sy);

    void scissor(float x, float y, float w, float h);

    void resetScissor();

}
