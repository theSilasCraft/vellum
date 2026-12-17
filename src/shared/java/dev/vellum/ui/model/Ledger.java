package dev.vellum.ui.model;

/** Read-only view of what the player has already recorded. */
public interface Ledger {

    boolean isRecorded(String id);

    boolean isBookmarked(String id);

    int seen(String id);

    long firstSeen(String id);
}
