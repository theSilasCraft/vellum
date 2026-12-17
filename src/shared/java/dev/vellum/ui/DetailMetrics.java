package dev.vellum.ui;

/**
 * Geometry for the entry card. Pure maths with an injected text measure, so a test can assert
 * that every block stays inside the card at any size — including the 320x180 floor.
 */
public final class DetailMetrics {

    public interface Measure {
        float width(String text, float size);
    }

    public final Rect card;
    public final boolean compact;

    public final Rect icon;
    public final Rect closeSeal;
    public final float backBaseline;

    public final float nameX;
    public final float nameBaseline;
    public final float nameSize;
    public final float nameStep;
    public final String[] nameLines;
    public final float nameWidth;

    public final float chipX;
    public final float chipY;
    public final float chipW;
    public final String chipText;

    public final boolean showChapter;
    public final float chapterX;
    public final float chapterBaseline;

    public final float statsX;
    public final float statsTop;
    public final float statsStep;
    public final float statValueX;
    public final float statValueDrop;
    public final float statValueSize;
    public final int statCount;

    public final boolean showNote;
    public final Rect noteArea;
    public final float noteTop;

    public final boolean showProgress;
    public final Rect progress;
    public final Rect button;

    public static final float CHIP_H = 10f;
    public static final float CHIP_TEXT_SIZE = 6.2f;
    public static final float CHIP_TRACKING = 0.1f;

    private DetailMetrics(Builder b) {
        this.card = b.card;
        this.compact = b.compact;
        this.icon = b.icon;
        this.closeSeal = b.closeSeal;
        this.backBaseline = b.backBaseline;
        this.nameX = b.nameX;
        this.nameBaseline = b.nameBaseline;
        this.nameSize = b.nameSize;
        this.nameStep = b.nameStep;
        this.nameLines = b.nameLines;
        this.nameWidth = b.nameWidth;
        this.chipX = b.chipX;
        this.chipY = b.chipY;
        this.chipW = b.chipW;
        this.chipText = b.chipText;
        this.showChapter = b.showChapter;
        this.chapterX = b.chapterX;
        this.chapterBaseline = b.chapterBaseline;
        this.statsX = b.statsX;
        this.statsTop = b.statsTop;
        this.statsStep = b.statsStep;
        this.statValueX = b.statValueX;
        this.statValueDrop = b.statValueDrop;
        this.statValueSize = b.statValueSize;
        this.statCount = b.statCount;
        this.showNote = b.showNote;
        this.noteArea = b.noteArea;
        this.noteTop = b.noteTop;
        this.showProgress = b.showProgress;
        this.progress = b.progress;
        this.button = b.button;
    }

    public static DetailMetrics compute(Rect card, Measure measure, String name, String rarity,
                                        String chapterLabel, boolean recorded) {
        Builder b = new Builder();
        b.card = card;
        b.compact = card.h < 178f || card.w < 132f;

        float pad = 9f;

        b.icon = new Rect(card.x + pad, card.y + (b.compact ? 18f : 20f),
                clamp(card.h * 0.2f, 22f, 46f), clamp(card.h * 0.2f, 22f, 46f));
        b.closeSeal = new Rect(card.right() - 18f, card.y + 5f, 12f, 12f);
        b.backBaseline = card.y + 13f;

        b.nameSize = b.compact ? 8.8f : 10.6f;
        b.nameX = b.icon.right() + 8f;
        float textW = Math.max(20f, card.right() - pad - b.nameX);
        String[] wrapped = wrap(measure, name, b.nameSize, textW);
        int maxLines = b.compact ? 1 : 2;
        if (wrapped.length > maxLines) {
            String[] cut = new String[maxLines];
            System.arraycopy(wrapped, 0, cut, 0, maxLines);
            cut[maxLines - 1] = fit(measure, cut[maxLines - 1], b.nameSize, textW);
            wrapped = cut;
        }
        b.nameLines = wrapped;
        b.nameBaseline = card.y + (b.compact ? 24f : 31f);
        b.nameStep = b.nameSize * 1.06f;
        b.nameWidth = 0;
        for (String line : wrapped) {
            b.nameWidth = Math.max(b.nameWidth, measure.width(line, b.nameSize));
        }

        b.chipX = b.nameX;
        b.chipY = b.nameBaseline + wrapped.length * b.nameStep - 4.5f;
        b.chipText = rarity;
        b.chipW = Math.max(18f, measure.width(rarity, CHIP_TEXT_SIZE) + 8f);
        b.chapterX = b.chipX + b.chipW + 5f;
        b.chapterBaseline = b.chipY + 7.2f;
        b.showChapter = measure.width(chapterLabel, 6.2f) <= card.right() - pad - b.chapterX;
        boolean chapterBelow = false;
        if (!b.showChapter && measure.width(chapterLabel, 6.2f) <= card.w - pad * 2f) {
            b.showChapter = true;
            chapterBelow = true;
            b.chapterX = card.x + pad;
            b.chapterBaseline = Math.max(b.chipY + CHIP_H + 7.5f, b.icon.bottom() + 9f);
        }

        b.button = new Rect(card.x + pad, card.bottom() - 20f, card.w - pad * 2f, 13f);
        boolean roomForProgress = !b.compact && card.h >= 190f;
        b.showProgress = roomForProgress;
        b.progress = new Rect(card.x + pad, card.bottom() - 33f, card.w - pad * 2f, 2f);

        float textBottom = b.showChapter && chapterBelow ? b.chapterBaseline : b.chipY + CHIP_H;
        float contentTop = Math.max(b.icon.bottom(), textBottom) + (b.compact ? 8f : 12f);
        b.statsX = card.x + pad;
        b.statsTop = contentTop;
        b.statsStep = b.compact ? 10f : 11f;
        b.statValueX = b.statsX + (b.compact ? 0f : 48f);
        b.statValueDrop = b.compact ? 8f : 0f;
        b.statValueSize = b.compact ? 6.4f : 6.2f;
        b.statCount = b.compact ? 1 : 3;

        float bottomLimit = b.showProgress ? b.progress.y - 6f : b.button.y - 6f;
        while (b.statCount > 0 && b.statsTop + (b.statCount - 1) * b.statsStep
                + b.statValueDrop + b.statValueSize * 0.6f + 4f > bottomLimit) {
            b.statCount--;
        }

        float afterStats = b.statCount == 0 ? b.statsTop
                : b.statsTop + (b.statCount - 1) * b.statsStep + b.statValueDrop + b.statValueSize * 0.6f + 4f;
        b.noteTop = afterStats + 6f;
        b.noteArea = new Rect(card.x + pad, b.noteTop - 7f, card.w - pad * 2f,
                Math.max(0, bottomLimit - (b.noteTop - 7f)));
        b.showNote = !b.compact && b.noteArea.h >= 14f;

        return new DetailMetrics(b);
    }

    /** Trims with an ellipsis until the line fits. */
    static String fit(Measure measure, String text, float size, float maxWidth) {
        String candidate = text + "..";
        if (measure.width(candidate, size) <= maxWidth) {
            return candidate;
        }
        String cut = text;
        while (cut.length() > 1 && measure.width(cut + "..", size) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut.trim().isEmpty() ? "." : cut + "..";
    }

    /** Width of the chip label exactly as the view draws it. */
    public float chipTextWidth(Measure measure) {
        return measure.width(chipText, CHIP_TEXT_SIZE);
    }

    static String[] wrap(Measure measure, String text, float size, float maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && measure.width(candidate, size) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        lines.add(line.toString());
        return lines.toArray(new String[0]);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static final class Builder {
        Rect card;
        boolean compact;
        Rect icon;
        Rect closeSeal;
        float backBaseline;
        float nameX;
        float nameBaseline;
        float nameSize;
        float nameStep;
        String[] nameLines;
        float nameWidth;
        float chipX;
        float chipY;
        float chipW;
        String chipText;
        boolean showChapter;
        float chapterX;
        float chapterBaseline;
        float statsX;
        float statsTop;
        float statsStep;
        float statValueX;
        float statValueDrop;
        float statValueSize;
        int statCount;
        boolean showNote;
        Rect noteArea;
        float noteTop;
        boolean showProgress;
        Rect progress;
        Rect button;
    }
}
