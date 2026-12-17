package dev.vellum;

import dev.vellum.ui.BookLayout;
import dev.vellum.ui.Rect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The book must stay readable and inside the window at every size players actually use. */
class BookLayoutTest {

    private static final int[][] SIZES = {
            {320, 180},   // 1280x720 at GUI scale 4
            {427, 240},   // 1280x720 at GUI scale 3
            {480, 270},   // 1920x1080 at GUI scale 4
            {640, 360},   // 1920x1080 at GUI scale 3
            {573, 322},   // 3440x1440 at GUI scale 6
            {1146, 480}   // 3440x1440 at GUI scale 3
    };

    @Test
    void bookFitsInsideTheWindow() {
        for (int[] size : SIZES) {
            BookLayout l = new BookLayout(size[0], size[1]);
            String at = size[0] + "x" + size[1];
            assertTrue(l.book.x >= 0, "book left at " + at);
            assertTrue(l.book.y >= 0, "book top at " + at);
            assertTrue(l.book.right() <= size[0], "book right at " + at);
            assertTrue(l.book.bottom() <= size[1], "book bottom at " + at);
            assertTrue(l.leftPage.x >= l.book.x, "left page start at " + at);
            assertTrue(l.rightPage.right() <= l.book.right(), "right page end at " + at);
            assertTrue(l.leftPage.w > 50, "left page width at " + at);
            assertEquals(l.leftPage.w, l.rightPage.w, 0.01, "pages match at " + at);
        }
    }

    @Test
    void pagesAreSideBySideWithAGutter() {
        BookLayout l = new BookLayout(640, 360);
        assertTrue(l.rightPage.x > l.leftPage.right(), "gutter exists");
        assertTrue(l.rightPage.x - l.leftPage.right() < 14f, "gutter is a spine, not a gap");
    }

    @Test
    void gridAndRowsStayUsable() {
        for (int[] size : SIZES) {
            BookLayout l = new BookLayout(size[0], size[1]);
            String at = size[0] + "x" + size[1];
            assertTrue(l.columns() >= 3 && l.columns() <= 12, "columns at " + at);
            assertTrue(l.rows() >= 1, "rows at " + at);
            assertTrue(l.grid.w > 30, "grid width at " + at);
            assertTrue(l.grid.h > 10, "grid height at " + at);
            assertTrue(l.search.bottom() <= l.rightPage.bottom(), "search above page edge at " + at);
            Rect first = l.cellRect(0, 0);
            assertTrue(first.x >= l.grid.x - 0.01, "cell left at " + at);
            assertTrue(first.right() <= l.grid.right() + 0.01, "cell right at " + at);
        }
    }

    @Test
    void chapterRowsHitTest() {
        BookLayout l = new BookLayout(480, 270);
        assertTrue(l.chapterRowAt(l.chapterList.cx(), l.chapterList.y + 2, 0) == 0, "first row");
        int last = l.chapterRowAt(l.chapterList.cx(),
                l.chapterList.y + l.chapterRowHeight() * 9 + 2, 0);
        assertTrue(last == 9 || last == -1, "last row or clipped");
        assertEquals(-1, l.chapterRowAt(2, 2, 0), "outside the list");
    }

    @Test
    void scrollingStopsAtTheLastRow() {
        BookLayout l = new BookLayout(640, 360);
        int entries = 120;
        float max = l.maxScroll(entries);
        assertTrue(max >= 0);
        Rect last = l.cellRect(entries - 1, max);
        assertTrue(last.bottom() <= l.grid.bottom() + l.cell() + 0.5f, "last item reachable");
        assertTrue(l.maxScroll(l.pageSize()) == 0f, "single page does not scroll");
    }
}
