package dev.vellum;

import dev.vellum.ui.BookLayout;
import dev.vellum.ui.Rect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A chapter that cannot be clicked is a chapter that does not exist for the player. */
class ChapterReachTest {

    private static final int[][] SIZES = {{320, 180}, {360, 200}, {427, 240}, {480, 270}, {640, 360}, {1146, 480}};

    @Test
    void everyChapterRowIsInsideTheListAndHitTestable() {
        for (int[] size : SIZES) {
            BookLayout l = new BookLayout(size[0], size[1]);
            String at = size[0] + "x" + size[1];
            assertTrue(l.chapterList.h >= l.chapterRowHeight() * 10f - 0.5f,
                    "ten rows fit at " + at);
            for (int i = 0; i < 10; i++) {
                Rect row = l.chapterRow(i, 0);
                assertEquals(i, l.chapterRowAt(row.cx(), row.cy(), 0), "chapter " + i + " at " + at);
                assertTrue(row.y >= l.chapterList.y - 0.01f, "row " + i + " top at " + at);
                assertTrue(row.bottom() <= l.chapterList.bottom() + 0.01f, "row " + i + " bottom at " + at);
                assertTrue(row.h > 4f, "row " + i + " is thick enough at " + at);
            }
        }
    }

    @Test
    void clickingOutsideTheListStaysUnhandled() {
        BookLayout l = new BookLayout(320, 180);
        assertEquals(-1, l.chapterRowAt(2, 2, 0));
        assertEquals(-1, l.chapterRowAt(l.chapterList.cx(), l.chapterList.bottom() + 10, 0));
    }
}
