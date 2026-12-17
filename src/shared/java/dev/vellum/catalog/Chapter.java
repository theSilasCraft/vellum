package dev.vellum.catalog;

import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;

import java.util.ArrayList;
import java.util.List;

/** The ten chapters of the field guide, in reading order. */
public enum Chapter {

    METALS("Ores & Metals", "what the deep gives"),
    STONE("Stone & Earth", "the bones of the world"),
    WOOD("Wood & Craft", "grown and shaped"),
    FLORA("Flora", "green and patient"),
    FAUNA("Fauna & Provisions", "what walks and feeds"),
    ARCANE("Arcana", "light, glyphs and dust"),
    NETHER("The Nether", "heat and ash"),
    END("The End", "beyond the void"),
    RELICS("Relics & Rarities", "rare beyond reason"),
    CURIOS("Curios & Oddities", "everything else");

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    public final String title;
    public final String subtitle;

    Chapter(String title, String subtitle) {
        this.title = title;
        this.subtitle = subtitle;
    }

    public String roman() {
        return ROMAN[ordinal()];
    }

    public List<EntryView> entries = new ArrayList<>();

    public ChapterView toView() {
        return new ChapterView(ordinal(), roman(), title, subtitle,
                java.util.Collections.unmodifiableList(new ArrayList<>(entries)));
    }
}
