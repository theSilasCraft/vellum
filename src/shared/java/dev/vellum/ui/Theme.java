package dev.vellum.ui;

/** Palette and type styles for the whole mod. */
public final class Theme {

    private Theme() {
    }

    public static final int INK = 0xFF2B2118;
    public static final int INK_SOFT = 0xFF5C4A34;
    public static final int INK_FAINT = 0xFF8B7657;
    public static final int INK_GHOST = 0x558B7657;
    public static final int PAPER = 0xFFF3E7CB;
    public static final int PAPER_WARM = 0xFFEBD9B4;
    public static final int PAPER_SHADE = 0xFFD9C49B;
    public static final int PAPER_EDGE = 0xFFC7AF84;
    public static final int GOLD = 0xFFC9A227;
    public static final int GOLD_BRIGHT = 0xFFEBCB68;
    public static final int GOLD_DIM = 0x88C9A227;
    public static final int SEAL = 0xFF94312A;
    public static final int SEAL_DEEP = 0xFF5E1A15;
    public static final int LEATHER = 0xFF3A1A16;
    public static final int LEATHER_LIGHT = 0xFF5A2C24;
    public static final int SHADOW = 0xAA080604;

    public static final int STYLE_BODY = 0;
    public static final int STYLE_MEDIUM = 1;
    public static final int STYLE_TITLE = 2;
    public static final int STYLE_DISPLAY = 3;

    private static final int[] RARITY = {
            0xFF3B3128,
            0xFF7B6A15,
            0xFF2C6B74,
            0xFF7A3F86
    };

    public static int rarity(int tier) {
        return RARITY[Math.max(0, Math.min(RARITY.length - 1, tier))];
    }

    public static String rarityName(int tier) {
        switch (Math.max(0, Math.min(3, tier))) {
            case 1:
                return "UNCOMMON";
            case 2:
                return "RARE";
            case 3:
                return "EPIC";
            default:
                return "COMMON";
        }
    }

    public static int alpha(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int scaled = Math.max(0, Math.min(255, Math.round(a * factor)));
        return (scaled << 24) | (color & 0x00FFFFFF);
    }
}
