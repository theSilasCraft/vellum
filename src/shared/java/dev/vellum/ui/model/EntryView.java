package dev.vellum.ui.model;

/** One row of the ledger, free of any game type so the UI can also be rendered offline. */
public final class EntryView {

    private final String id;
    private final String name;
    private final int tier;
    private final int chapter;
    private final int maxStack;

    public EntryView(String id, String name, int tier, int chapter, int maxStack) {
        this.id = id;
        this.name = name;
        this.tier = tier;
        this.chapter = chapter;
        this.maxStack = maxStack;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public int tier() {
        return tier;
    }

    public int chapter() {
        return chapter;
    }

    public int maxStack() {
        return maxStack;
    }
}
