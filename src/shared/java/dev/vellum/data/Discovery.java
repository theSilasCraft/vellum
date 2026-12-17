package dev.vellum.data;

/** First sighting and lifetime count for one item id. */
public final class Discovery {

    public long first;
    public int seen;

    public Discovery(long first, int seen) {
        this.first = first;
        this.seen = Math.max(1, seen);
    }
}
