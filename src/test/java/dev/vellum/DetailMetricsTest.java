package dev.vellum;

import dev.vellum.ui.BookLayout;
import dev.vellum.ui.DetailMetrics;
import dev.vellum.ui.Rect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The entry card must hold its content at the smallest supported window, not just at 480x270. */
class DetailMetricsTest {

    /** Deterministic stand-in for the glyph atlas: wide enough to be pessimistic. */
    private static final DetailMetrics.Measure MEASURE = (text, size) ->
            text.length() * size * 0.52f + Math.max(0, text.length() - 1) * DetailMetrics.CHIP_TRACKING;

    private static final int[][] SIZES = {{320, 180}, {360, 200}, {480, 270}, {1146, 480}};
    private static final String[] NAMES = {
            "Diamond", "Enchanted Golden Apple", "Waxed Lightly Weathered Cut Copper Stairs", "Dirt"
    };
    private static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC"};

    @Test
    void everyBlockStaysInsideTheCard() {
        for (int[] size : SIZES) {
            BookLayout layout = new BookLayout(size[0], size[1]);
            Rect card = layout.rightPage.inset(9);
            for (String name : NAMES) {
                for (String rarity : RARITIES) {
                    for (boolean recorded : new boolean[]{true, false}) {
                        DetailMetrics m = DetailMetrics.compute(card, MEASURE, name, rarity,
                                "VIII - The End", recorded);
                        String at = name + " / " + rarity + " / " + size[0] + "x" + size[1];
                        inside(card, m.icon, "icon " + at);
                        inside(card, m.button, "button " + at);
                        inside(card, m.closeSeal, "seal " + at);
                        assertTrue(m.chipX + m.chipW <= card.right() - 8f, "chip fits " + at);
                        assertTrue(m.chipY + DetailMetrics.CHIP_H <= m.button.y - 1f, "chip above button " + at);
                        float chipText = m.chipTextWidth(MEASURE);
                        assertTrue(m.chipW >= chipText + 8f - 0.01f, "chip wide enough for its label " + at);
                        assertTrue(m.chipX + 4f + chipText <= m.chipX + m.chipW - 4f + 0.01f,
                                "drawn chip label inside the drawn chip " + at);
                        assertTrue(m.nameX >= card.x && m.nameWidth <= card.right() - 8f - m.nameX,
                                "name fits " + at);
                        if (m.showChapter) {
                            float chapterW = MEASURE.width("VIII - The End", 6.2f);
                            assertTrue(m.chapterX + chapterW <= card.right() - 8f, "chapter fits " + at);
                            assertTrue(m.chapterBaseline <= m.button.y - 1f, "chapter above button " + at);
                        }
                        if (m.statCount > 0) {
                            float last = m.statsTop + (m.statCount - 1) * m.statsStep + m.statValueDrop
                                    + m.statValueSize * 0.6f;
                            float limit = m.showProgress ? m.progress.y - 4f : m.button.y - 3f;
                            assertTrue(last <= limit, "stats above the footer " + at);
                            float valueW = MEASURE.width("20 Nov 2023", m.statValueSize);
                            assertTrue(m.statValueX + valueW <= card.right() - 8f
                                    || m.statValueDrop > 0f, "stat value fits " + at);
                        }
                        if (m.showProgress) {
                            inside(card, m.progress, "progress " + at);
                            assertTrue(m.progress.y > m.statsTop, "progress below stats " + at);
                        }
                        if (m.showNote) {
                            inside(card, m.noteArea, "note " + at);
                            assertTrue(m.noteArea.h >= 14f, "note has room " + at);
                        }
                    }
                }
            }
        }
    }

    @Test
    void compactCardStillShowsSomethingUseful() {
        BookLayout layout = new BookLayout(320, 180);
        Rect card = layout.rightPage.inset(9);
        DetailMetrics m = DetailMetrics.compute(card, MEASURE, "Diamond", "RARE", "I - Ores & Metals", true);
        assertTrue(m.compact, "320x180 uses the compact card");
        assertTrue(m.statCount >= 1, "at least one stat is shown");
        assertTrue(m.nameLines.length >= 1, "the name is always shown");
        assertTrue(m.button.h >= 13f, "the bookmark button keeps its size");
    }

    @Test
    void longNamesAreTruncatedToFit() {
        BookLayout layout = new BookLayout(320, 180);
        Rect card = layout.rightPage.inset(9);
        DetailMetrics m = DetailMetrics.compute(card, MEASURE,
                "Waxed Lightly Weathered Cut Copper Stairs", "COMMON", "III - Wood & Craft", true);
        for (String line : m.nameLines) {
            assertTrue(MEASURE.width(line, m.nameSize) <= card.w, "line fits: " + line);
        }
        assertTrue(m.nameLines.length == 1, "compact card keeps one line");
    }

    private static void inside(Rect outer, Rect inner, String what) {
        assertTrue(inner.x >= outer.x - 0.01f, what + " left");
        assertTrue(inner.y >= outer.y - 0.01f, what + " top");
        assertTrue(inner.right() <= outer.right() + 0.01f, what + " right");
        assertTrue(inner.bottom() <= outer.bottom() + 0.01f, what + " bottom");
    }
}
