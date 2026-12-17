package dev.vellum.ui;

/** Axis-aligned rectangle in GUI units. Plain data so layouts can be tested without the game. */
public final class Rect {

    public final float x;
    public final float y;
    public final float w;
    public final float h;

    public Rect(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public float right() {
        return x + w;
    }

    public float bottom() {
        return y + h;
    }

    public float cx() {
        return x + w / 2f;
    }

    public float cy() {
        return y + h / 2f;
    }

    public Rect inset(float amount) {
        return inset(amount, amount);
    }

    public Rect inset(float dx, float dy) {
        return new Rect(x + dx, y + dy, Math.max(0, w - dx * 2), Math.max(0, h - dy * 2));
    }

    public Rect move(float dx, float dy) {
        return new Rect(x + dx, y + dy, w, h);
    }

    public Rect withHeight(float height) {
        return new Rect(x, y, w, height);
    }

    public boolean contains(double px, double py) {
        return px >= x && px < right() && py >= y && py < bottom();
    }
}
