package dev.vellum.ui;

/** Everything the book view needs to draw itself. Kept free of game types for previews and tests. */
public final class BookUiState {

    public int chapter;
    public String selectedId;
    public String search = "";
    public boolean searchFocused;
    public String hoverId;

    public float scroll;
    public float scrollTarget;

    public float open;
    public float turn;
    public float detail;
    public float bookmarkPulse;
    public float time;

    public boolean filtered() {
        return !search.trim().isEmpty();
    }
}
