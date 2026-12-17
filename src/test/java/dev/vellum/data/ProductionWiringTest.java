package dev.vellum.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The game builds the store with no file and calls load() once. That call must connect the path,
 * or every flush in the game is a no-op.
 */
class ProductionWiringTest {

    @TempDir
    Path dir;

    @Test
    void loadConnectsThePathAndTheFirstFlushWrites() throws Exception {
        Path file = dir.resolve("config/vellum/discoveries.json");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(null, executor, null);

        store.load(file); // first run: the file does not exist yet
        store.record("minecraft:stone", 1L);
        store.flushBlocking();

        assertTrue(Files.exists(file), "the production store writes after load()");

        DiscoveryStore reloaded = new DiscoveryStore(null, executor, null);
        reloaded.load(file);
        assertTrue(reloaded.isRecorded("minecraft:stone"), "the entry survives a reload");

        executor.shutdownNow();
    }

    @Test
    void aSecondLoadPointsAtTheNewFile() throws Exception {
        Path first = dir.resolve("a.json");
        Path second = dir.resolve("b.json");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DiscoveryStore store = new DiscoveryStore(null, executor, null);

        store.load(first);
        store.record("minecraft:coal", 1L);
        store.flushBlocking();
        store.load(second);
        store.record("minecraft:diamond", 2L);
        store.flushBlocking();

        assertTrue(Files.exists(first));
        assertTrue(Files.exists(second), "the newest load path is the one written");
        assertTrue(Files.readString(second).contains("minecraft:diamond"));

        executor.shutdownNow();
    }
}
