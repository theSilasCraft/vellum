package dev.vellum.ui.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The whole field guide: chapters in reading order, every entry once. */
public final class BookModel {

    private final List<ChapterView> chapters;
    private final int total;

    public BookModel(List<ChapterView> chapters) {
        this.chapters = Collections.unmodifiableList(new ArrayList<ChapterView>(chapters));
        int sum = 0;
        for (ChapterView chapter : this.chapters) {
            sum += chapter.total();
        }
        this.total = sum;
    }

    public List<ChapterView> chapters() {
        return chapters;
    }

    public ChapterView chapter(int index) {
        if (chapters.isEmpty()) {
            return new ChapterView(0, "I", "The Empty Ledger", "nothing recorded",
                    Collections.<EntryView>emptyList());
        }
        return chapters.get(Math.max(0, Math.min(chapters.size() - 1, index)));
    }

    public int size() {
        return chapters.size();
    }

    public int total() {
        return total;
    }

    public int found(Ledger ledger) {
        int found = 0;
        for (ChapterView chapter : chapters) {
            found += chapter.found(ledger);
        }
        return found;
    }

    private String cachedQuery;
    private List<EntryView> cachedHits = Collections.emptyList();

    /** Case-insensitive search across every chapter, in chapter order. Memoised: the UI asks per frame. */
    public List<EntryView> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        if (needle.equals(cachedQuery)) {
            return cachedHits;
        }
        List<EntryView> hits = new ArrayList<EntryView>();
        for (ChapterView chapter : chapters) {
            for (EntryView entry : chapter.entries()) {
                if (needle.isEmpty() || entry.name().toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                    hits.add(entry);
                }
            }
        }
        cachedQuery = needle;
        cachedHits = Collections.unmodifiableList(hits);
        return cachedHits;
    }
}
