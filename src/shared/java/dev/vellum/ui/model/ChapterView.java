package dev.vellum.ui.model;

import java.util.List;

/** A named chapter with its entries, already sorted. */
public final class ChapterView {

    private final int index;
    private final String roman;
    private final String title;
    private final String subtitle;
    private final List<EntryView> entries;

    public ChapterView(int index, String roman, String title, String subtitle, List<EntryView> entries) {
        this.index = index;
        this.roman = roman;
        this.title = title;
        this.subtitle = subtitle;
        this.entries = entries;
    }

    public int index() {
        return index;
    }

    public String roman() {
        return roman;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public List<EntryView> entries() {
        return entries;
    }

    public int total() {
        return entries.size();
    }

    public int found(Ledger ledger) {
        int found = 0;
        for (EntryView entry : entries) {
            if (ledger.isRecorded(entry.id())) {
                found++;
            }
        }
        return found;
    }
}
