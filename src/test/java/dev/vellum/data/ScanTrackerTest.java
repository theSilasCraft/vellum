package dev.vellum.data;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanTrackerTest {

    @Test
    void firstScanReportsEverything() {
        ScanTracker tracker = new ScanTracker();
        assertEquals(3, tracker.newSightings(List.of("a", "b", "c")).size());
    }

    @Test
    void unchangedScanReportsNothing() {
        ScanTracker tracker = new ScanTracker();
        tracker.newSightings(List.of("a", "b"));
        assertTrue(tracker.newSightings(List.of("b", "a")).isEmpty(), "same items, any order");
        assertTrue(tracker.newSightings(List.of("a", "b")).isEmpty(), "repeat scan");
    }

    @Test
    void onlyTheNewItemCounts() {
        ScanTracker tracker = new ScanTracker();
        tracker.newSightings(List.of("a"));
        assertEquals(List.of("b"), List.copyOf(tracker.newSightings(List.of("a", "b"))));
        assertTrue(tracker.newSightings(List.of("a", "b")).isEmpty());
    }

    @Test
    void reacquiringCountsAgain() {
        ScanTracker tracker = new ScanTracker();
        tracker.newSightings(List.of("a", "b"));
        tracker.newSightings(List.of("a"));
        assertEquals(List.of("b"), List.copyOf(tracker.newSightings(List.of("a", "b"))));
    }

    @Test
    void clearForgetsThePreviousScan() {
        ScanTracker tracker = new ScanTracker();
        tracker.newSightings(List.of("a"));
        tracker.clear();
        assertEquals(1, tracker.newSightings(List.of("a")).size());
    }
}
