package dev.vellum.data;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the durability behaviour that used to be broken: no disk churn while nothing changes,
 * and a blocking flush that always leaves the newest snapshot on disk.
 */
class DiscoveryStoreTest {

    private static final Gson GSON = new Gson();

    @TempDir
    Path dir;

    @Test
    void noChangeScanWritesNothing() throws Exception {
        AtomicInteger writes = new AtomicInteger();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(dir.resolve("ledger.json"), executor, json -> writes.incrementAndGet());

        assertTrue(store.record("minecraft:stone", 1_000L), "first sighting is new");
        store.flushBlocking();
        assertEquals(1, writes.get(), "the new entry is written once");

        // 200 scans' worth of ticks with the same item: counters move in memory only.
        for (int i = 0; i < 200; i++) {
            assertFalse(store.record("minecraft:stone", 2_000L), "known item");
            store.tick();
        }
        assertEquals(1, writes.get(), "no write happens while nothing changes");

        for (int i = 0; i < 50; i++) {
            store.tick();
        }
        assertEquals(1, writes.get(), "the timer never fires without a real change");

        executor.shutdownNow();
    }

    @Test
    void newEntryTriggersExactlyOneTimedWrite() throws Exception {
        AtomicInteger writes = new AtomicInteger();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(dir.resolve("ledger.json"), executor, json -> writes.incrementAndGet());

        store.record("minecraft:diamond", 1L);
        for (int i = 0; i < 100; i++) {
            store.tick();
        }
        executor.submit(() -> { }).get();
        assertEquals(1, writes.get(), "one dirty entry, one write");

        for (int i = 0; i < 300; i++) {
            store.tick();
        }
        executor.submit(() -> { }).get();
        assertEquals(1, writes.get(), "and then silence");

        executor.shutdownNow();
    }

    @Test
    void blockingFlushWinsOverAQueuedWrite() throws Exception {
        List<String> seen = new CopyOnWriteArrayList<>();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(dir.resolve("ledger.json"), executor, json -> {
            if (seen.isEmpty()) {
                try {
                    Thread.sleep(150); // keep the first snapshot in flight
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            seen.add(json);
        });

        store.record("minecraft:coal", 1L);
        store.flush();                       // snapshot A, queued
        store.record("minecraft:diamond", 2L);
        store.flushBlocking();               // snapshot B, must arrive last

        assertEquals(2, seen.size(), "both snapshots are written");
        String last = seen.get(seen.size() - 1);
        assertTrue(last.contains("minecraft:coal"), "newest snapshot keeps the old entry");
        assertTrue(last.contains("minecraft:diamond"), "newest snapshot has the new entry");
        assertTrue(!seen.get(0).contains("minecraft:diamond"), "the queued snapshot is the older one");

        executor.shutdownNow();
    }

    @Test
    void fileWriterLeavesTheNewestSnapshotAndNoTemp() throws Exception {
        Path file = dir.resolve("config/vellum/discoveries.json");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(file, executor, null);

        store.record("minecraft:iron_ingot", 1L);
        store.flush();
        store.record("minecraft:gold_ingot", 2L);
        store.flushBlocking();

        assertTrue(Files.exists(file), "file written");
        String json = Files.readString(file, StandardCharsets.UTF_8);
        DiscoveryJson.Snapshot snapshot = DiscoveryJson.read(GSON.fromJson(json, JsonObject.class));
        assertEquals(2, snapshot.entries().size(), "both entries survive");
        assertTrue(snapshot.entries().containsKey("minecraft:iron_ingot"));
        assertTrue(snapshot.entries().containsKey("minecraft:gold_ingot"));
        try (var files = Files.list(file.getParent())) {
            assertTrue(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")),
                    "no temp file left behind");
        }

        // Reload from the same file to prove the round trip.
        DiscoveryStore reloaded = new DiscoveryStore(file, executor, null);
        reloaded.load(file);
        assertTrue(reloaded.isRecorded("minecraft:gold_ingot"));
        assertEquals(1, reloaded.seen("minecraft:gold_ingot"));

        executor.shutdownNow();
    }

    @Test
    void interruptedBlockingFlushNeverOverlapsWrites() throws Exception {
        AtomicInteger active = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(dir.resolve("ledger.json"), executor, json -> {
            int now = active.incrementAndGet();
            peak.accumulateAndGet(now, Math::max);
            try {
                Thread.sleep(120);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            active.decrementAndGet();
        });

        store.record("minecraft:coal", 1L);
        store.flush(); // slow write in flight
        Thread flusher = new Thread(store::flushBlocking, "test-flush");
        flusher.start();
        Thread.sleep(30);
        flusher.interrupt();
        flusher.join(3_000);

        assertEquals(1, peak.get(), "the interrupted flush waits for the write in flight");
        assertFalse(flusher.isAlive(), "the flush returns");
        executor.shutdownNow();
    }

    @Test
    void bookmarksAndResetArePersisted() throws Exception {
        Path file = dir.resolve("discoveries.json");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(file, executor, null);

        store.record("minecraft:bread", 5L);
        store.toggleBookmark("minecraft:bread");
        store.flushBlocking();
        assertTrue(store.isBookmarked("minecraft:bread"));

        DiscoveryStore reloaded = new DiscoveryStore(file, executor, null);
        reloaded.load(file);
        assertTrue(reloaded.isBookmarked("minecraft:bread"), "bookmark survives a restart");

        reloaded.reset();
        DiscoveryStore empty = new DiscoveryStore(file, executor, null);
        empty.load(file);
        assertFalse(empty.isRecorded("minecraft:bread"), "reset clears the ledger");
        assertFalse(empty.isBookmarked("minecraft:bread"));

        executor.shutdownNow();
    }
}
