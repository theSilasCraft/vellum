package dev.vellum.ui;

import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;
import dev.vellum.ui.model.Ledger;

import java.util.List;

/**
 * All book behaviour: animation, hit testing, typing and navigation. The game screen above it only
 * translates input events and draws. That keeps this class free of Minecraft types, so it is shared
 * by every supported game version and can be tested without a game.
 */
public final class BookController {

    /** The small set of sounds the book asks for. */
    public enum Sfx {
        HOVER, OPEN, CLOSE, PAGE_TURN, CLICK, BOOKMARK
    }

    /** What the screen must do for the book. */
    public interface Host {
        int width();

        int height();

        void closeScreen();

        void play(Sfx sfx, float pitch, float volume);

        void toggleBookmark(String id);

        void flush();
    }

    public static final int VIRTUAL_WIDTH = 480;
    public static final int VIRTUAL_HEIGHT = 270;

    private final BookModel model;
    private final Ledger ledger;
    private final Host host;
    private final BookUiState state = new BookUiState();

    private BookLayout layout;
    private float scale = 1f;
    private float offsetX;
    private float offsetY;
    private float lastTime;
    private long lastNanos;
    private String hoveredBefore;
    private boolean skipSlash;
    private int viewWidth = -1;
    private int viewHeight = -1;

    public BookController(BookModel model, Ledger ledger, Host host) {
        this.model = model;
        this.ledger = ledger;
        this.host = host;
        resize(VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
    }

    public BookModel model() {
        return model;
    }

    public BookUiState state() {
        return state;
    }

    public BookLayout layout() {
        return layout;
    }

    /** Lays the fixed 480x270 page out and scales it to fit the window. */
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        viewWidth = width;
        viewHeight = height;
        scale = Math.max(0.5f, Math.min(1.5f,
                Math.min(width / (float) VIRTUAL_WIDTH, height / (float) VIRTUAL_HEIGHT)));
        offsetX = (width - VIRTUAL_WIDTH * scale) / 2f;
        offsetY = (height - VIRTUAL_HEIGHT * scale) / 2f;
        layout = new BookLayout(VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
    }

    /** Advances the animation clock and paints one frame. Mouse coordinates are in screen pixels. */
    public void render(Canvas canvas, double mouseX, double mouseY) {
        int width = host.width();
        int height = host.height();
        if (layout == null || width != viewWidth || height != viewHeight) {
            resize(width, height);
        }
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0f : Math.min(0.05f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        lastTime += dt;
        state.time = lastTime;

        state.open = Ease.approach(state.open, 1f, 6.2f, dt);
        state.detail = Ease.approach(state.detail, state.selectedId != null ? 1f : 0f, 14f, dt);
        state.turn = Ease.approach(state.turn, 0f, 7.5f, dt);
        state.scroll = Ease.approach(state.scroll, state.scrollTarget, 18f, dt);
        state.bookmarkPulse = (state.bookmarkPulse + dt * 0.9f) % 1f;

        double localX = (mouseX - offsetX) / scale;
        double localY = (mouseY - offsetY) / scale;
        List<EntryView> entries = visibleEntries();
        state.hoverId = hoverAt(localX, localY, entries);
        if (state.hoverId == null) {
            hoveredBefore = null;
        } else if (!state.hoverId.equals(hoveredBefore)) {
            hoveredBefore = state.hoverId;
            host.play(Sfx.HOVER, 1.2f, 0.22f);
        }

        canvas.fill(0, 0, canvas.width(), canvas.height(), 0xFF0D0907);
        canvas.push();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        BookView.render(canvas, layout, model, ledger, state);
        canvas.pop();
    }

    // ------------------------------------------------------------------ input

    /** @return true when the book uses the click */
    public boolean click(double screenX, double screenY, int button) {
        if (layout == null || button != 0) {
            return false;
        }
        double mx = (screenX - offsetX) / scale;
        double my = (screenY - offsetY) / scale;

        if (state.open < 0.999f) {
            state.open = 1f;
            host.play(Sfx.OPEN, 1f, 0.8f);
            return true;
        }

        if (state.selectedId != null) {
            EntryView selected = find(state.selectedId);
            if (selected != null) {
                Rect card = layout.rightPage.inset(9);
                if (my < card.y + 18 && mx < card.x + 60) {
                    closeDetail();
                    return true;
                }
                Rect buttonRect = new Rect(card.x + 9f, card.bottom() - 20f, card.w - 18f, 13f);
                if (buttonRect.contains(mx, my)) {
                    host.toggleBookmark(selected.id());
                    state.bookmarkPulse = 0f;
                    host.play(Sfx.BOOKMARK, 1f, 0.6f);
                    return true;
                }
            }
            closeDetail();
            return true;
        }

        if (layout.search.contains(mx, my)) {
            state.searchFocused = true;
            return true;
        }
        int chapter = layout.chapterRowAt(mx, my, 0);
        if (chapter >= 0 && chapter < model.size()) {
            goToChapter(chapter);
            return true;
        }
        List<EntryView> entries = visibleEntries();
        int cell = layout.cellAt(mx, my, state.scroll);
        if (cell >= 0 && cell < entries.size()) {
            select(entries.get(cell));
            return true;
        }
        if (state.searchFocused) {
            state.searchFocused = false;
            return true;
        }
        return false;
    }

    /** @return true when the book uses the wheel */
    public boolean scroll(double screenX, double screenY, double scrollY) {
        if (state.selectedId != null || layout == null) {
            return true;
        }
        double mx = (screenX - offsetX) / scale;
        double my = (screenY - offsetY) / scale;
        if (layout.grid.contains(mx, my) || layout.rightPage.contains(mx, my)) {
            float max = layout.maxScroll(visibleEntries().size());
            state.scrollTarget = Math.max(0f, Math.min(max, state.scrollTarget - (float) scrollY * 24f));
            return true;
        }
        return false;
    }

    /** @return true when the book uses the key */
    public boolean key(int key) {
        if (key == Keys.ESCAPE) {
            if (state.searchFocused) {
                state.searchFocused = false;
                state.search = "";
                state.scrollTarget = 0f;
                return true;
            }
            close();
            return true;
        }
        if (state.searchFocused) {
            if (key == Keys.BACKSPACE) {
                if (!state.search.isEmpty()) {
                    state.search = state.search.substring(0, state.search.length() - 1);
                    state.scrollTarget = 0f;
                }
                return true;
            }
            if (key == Keys.ENTER || key == Keys.KP_ENTER) {
                state.searchFocused = false;
                return true;
            }
            // Every other key belongs to the text field, so typing letters never closes the book.
            return false;
        }
        if (key == Keys.V) {
            close();
            return true;
        }
        if (state.open < 0.999f && (key == Keys.ENTER || key == Keys.KP_ENTER || key == Keys.SPACE)) {
            state.open = 1f;
            host.play(Sfx.OPEN, 1f, 0.8f);
            return true;
        }
        if (key == Keys.SLASH) {
            state.searchFocused = true;
            skipSlash = true;
            return true;
        }
        if (key == Keys.UP) {
            state.scrollTarget = Math.max(0f, state.scrollTarget - (layout.cell() + BookLayout.GRID_GAP));
            return true;
        }
        if (key == Keys.DOWN) {
            float max = layout.maxScroll(visibleEntries().size());
            state.scrollTarget = Math.min(max, state.scrollTarget + layout.cell() + BookLayout.GRID_GAP);
            return true;
        }
        if (key == Keys.LEFT) {
            goToChapter(Math.max(0, state.chapter - 1));
            return true;
        }
        if (key == Keys.RIGHT) {
            goToChapter(Math.min(model.size() - 1, state.chapter + 1));
            return true;
        }
        if (key == Keys.ENTER || key == Keys.KP_ENTER) {
            List<EntryView> entries = visibleEntries();
            if (!entries.isEmpty()) {
                select(entries.get(0));
            }
            return true;
        }
        return false;
    }

    /** @return true when the book uses the typed character */
    public boolean charTyped(String typed, boolean allowed) {
        if (!state.searchFocused) {
            return false;
        }
        if (typed == null || typed.isEmpty() || !allowed) {
            return false;
        }
        if (skipSlash) {
            skipSlash = false;
            if (typed.equals("/")) {
                return true;
            }
        }
        if (state.search.length() < 40) {
            state.search = state.search + typed;
            state.scrollTarget = 0f;
            state.scroll = 0f;
        }
        return true;
    }

    /** Flushes the ledger, plays the close sound and asks the screen to go away. */
    public void close() {
        host.flush();
        host.play(Sfx.CLOSE, 1f, 0.7f);
        host.closeScreen();
    }

    // ------------------------------------------------------------------ helpers

    private void goToChapter(int chapter) {
        if (chapter == state.chapter) {
            return;
        }
        state.chapter = chapter;
        state.selectedId = null;
        state.search = "";
        state.searchFocused = false;
        state.scroll = 0f;
        state.scrollTarget = 0f;
        state.turn = 1f;
        host.play(Sfx.PAGE_TURN, 1f, 0.65f);
    }

    private void select(EntryView entry) {
        state.selectedId = entry.id();
        state.detail = 0f;
        state.searchFocused = false;
        host.play(Sfx.CLICK, 1.1f, 0.5f);
    }

    private void closeDetail() {
        state.selectedId = null;
        host.play(Sfx.CLICK, 0.9f, 0.4f);
    }

    public List<EntryView> visibleEntries() {
        ChapterView chapter = model.chapter(state.chapter);
        return state.filtered() ? model.search(state.search) : chapter.entries();
    }

    private String hoverAt(double mx, double my, List<EntryView> entries) {
        if (state.selectedId != null || layout == null) {
            return null;
        }
        int cell = layout.cellAt(mx, my, state.scroll);
        if (cell < 0 || cell >= entries.size()) {
            return null;
        }
        return entries.get(cell).id();
    }

    public EntryView find(String id) {
        if (id == null) {
            return null;
        }
        for (ChapterView chapter : model.chapters()) {
            for (EntryView entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return entry;
                }
            }
        }
        return null;
    }
}
