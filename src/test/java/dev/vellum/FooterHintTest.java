package dev.vellum;

import dev.vellum.ui.BookLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hint line sits below the book. At 360x200 its baseline used to land at y=202, two pixels
 * off screen. It must be hidden whenever it cannot fit, and shown only when it can.
 */
class FooterHintTest {

    private static final float HINT_BASELINE = 6f;
    private static final float DESCENDER = 2f;

    @Test
    void hintIsHiddenAtTheSmallSizes() {
        for (int[] size : new int[][]{{320, 180}, {360, 200}, {360, 220}}) {
            BookLayout l = new BookLayout(size[0], size[1]);
            assertFalse(l.showsHint(), "hint hidden at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void hintIsShownOnlyWhenItsBaselineFits() {
        for (int[] size : new int[][]{{480, 270}, {640, 360}, {1146, 480}}) {
            BookLayout l = new BookLayout(size[0], size[1]);
            assertTrue(l.showsHint(), "hint shown at " + size[0] + "x" + size[1]);
            assertTrue(l.footer.y + HINT_BASELINE + DESCENDER <= l.height,
                    "hint baseline inside the screen at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void hoverNameStaysOnScreenAtTheSmallSizes() {
        for (int[] size : new int[][]{{320, 180}, {360, 200}}) {
            BookLayout l = new BookLayout(size[0], size[1]);
            assertTrue(l.footerTextBaseline() + DESCENDER <= l.height,
                    "hover name inside the screen at " + size[0] + "x" + size[1]);
            assertTrue(l.footerTextBaseline() >= l.book.y,
                    "hover name not above the book at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void shownImpliesInside() {
        for (int h = 120; h <= 600; h += 10) {
            BookLayout l = new BookLayout(480, h);
            if (l.showsHint()) {
                assertTrue(l.footer.y + HINT_BASELINE + DESCENDER <= l.height,
                        "shown hint fits at height " + h);
            }
        }
    }
}
