package dev.vellum.ui;

/** A texture and its pixel size. The id is the full resource path the game expects. */
public final class Tex {

    public static final Tex PARCHMENT = new Tex("vellum:textures/gui/parchment.png", 512, 512);
    public static final Tex COVER = new Tex("vellum:textures/gui/cover.png", 512, 704);
    public static final Tex SEAL = new Tex("vellum:textures/gui/seal.png", 256, 256);
    public static final Tex FOIL = new Tex("vellum:textures/gui/foil.png", 512, 512);
    public static final Tex VIGNETTE = new Tex("vellum:textures/gui/vignette.png", 256, 256);
    public static final Tex GLOW = new Tex("vellum:textures/gui/glow.png", 256, 256);
    public static final Tex ORNAMENT = new Tex("vellum:textures/gui/ornament.png", 256, 96);
    public static final Tex SHADOW = new Tex("vellum:textures/gui/shadow.png", 128, 128);

    private final String id;
    private final int w;
    private final int h;

    public Tex(String id, int w, int h) {
        this.id = id;
        this.w = w;
        this.h = h;
    }

    public String id() {
        return id;
    }

    public int w() {
        return w;
    }

    public int h() {
        return h;
    }
}
