package dev.vellum.data;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Turns a sequence of inventory scans into sightings: an id counts only when it appears after
 * being absent. Pure, so tests can prove a no-change scan yields nothing to record.
 */
public final class ScanTracker {

    private Set<String> last = Collections.emptySet();

    /** @return ids that are present now but were not present in the previous scan */
    public Set<String> newSightings(Collection<String> present) {
        Set<String> current = new LinkedHashSet<String>(present);
        Set<String> fresh = new LinkedHashSet<String>(current);
        fresh.removeAll(last);
        last = current;
        return fresh;
    }

    public void clear() {
        last = Collections.emptySet();
    }
}
