package dev.vellum.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.vellum.Vellum;
import dev.vellum.ui.model.Ledger;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Persistent ledger. All writes go through one ordered background thread; a shutdown flush drains
 * that queue and then writes its own snapshot, so the newest state always wins.
 *
 * <p>Only a real change (new entry, bookmark, reset) marks the store dirty. Sightings update in
 * memory and ride along with the next write, so a player standing still never touches the disk.</p>
 */
public final class DiscoveryStore implements Ledger {

    /** Where a serialized snapshot goes; the game writes files, tests count calls. */
    public interface Sink {
        void write(String json);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DiscoveryStore INSTANCE = new DiscoveryStore();

    private final Map<String, Discovery> entries = new LinkedHashMap<>();
    private final Set<String> bookmarks = new LinkedHashSet<>();
    private final ExecutorService writer;
    private final Sink sink;
    private Path file;
    private final Object writeLock = new Object();

    private boolean dirty;
    private boolean countersDirty;
    private int ticksSinceSave;

    private DiscoveryStore() {
        this(null, Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Vellum-Save");
            thread.setDaemon(true);
            return thread;
        }), null);
    }

    /** Test seam: any file, any executor, any sink. */
    DiscoveryStore(Path file, ExecutorService writer, Sink sink) {
        this.file = file;
        this.writer = writer;
        this.sink = sink;
    }

    public static DiscoveryStore get() {
        return INSTANCE;
    }

    public void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("vellum").resolve("discoveries.json");
        load(path);
    }

    /** Loads from an explicit path; used by the game and by tests. */
    public void load(Path path) {
        this.file = path;
        if (!Files.exists(path)) {
            return;
        }
        try {
            String json = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            DiscoveryJson.Snapshot snapshot = DiscoveryJson.read(GSON.fromJson(json, JsonObject.class));
            entries.clear();
            entries.putAll(snapshot.entries());
            bookmarks.clear();
            bookmarks.addAll(snapshot.bookmarks());
            Vellum.LOG.info("Loaded {} recorded entries from {}", entries.size(), path);
        } catch (Exception e) {
            Vellum.LOG.warn("Could not read {}: {}", path, e.toString());
        }
    }

    @Override
    public boolean isRecorded(String id) {
        return entries.containsKey(id);
    }

    @Override
    public boolean isBookmarked(String id) {
        return bookmarks.contains(id);
    }

    @Override
    public int seen(String id) {
        Discovery discovery = entries.get(id);
        return discovery == null ? 0 : discovery.seen;
    }

    @Override
    public long firstSeen(String id) {
        Discovery discovery = entries.get(id);
        return discovery == null ? 0L : discovery.first;
    }

    /**
     * Counts one new sighting (an item that appeared after being absent).
     *
     * @return true when this is the first time the item is seen
     */
    public boolean record(String id, long now) {
        Discovery discovery = entries.get(id);
        if (discovery == null) {
            entries.put(id, new Discovery(now, 1));
            dirty = true;
            return true;
        }
        if (discovery.seen < Integer.MAX_VALUE) {
            discovery.seen++;
            countersDirty = true;
        }
        return false;
    }

    public void toggleBookmark(String id) {
        if (!bookmarks.remove(id)) {
            bookmarks.add(id);
        }
        dirty = true;
    }

    /** New entries and bookmarks are flushed on a timer; counters ride along on close. */
    public void tick() {
        if (!dirty) {
            return;
        }
        ticksSinceSave++;
        if (ticksSinceSave >= 100) {
            flush();
        }
    }

    /** Serializes on the caller thread, writes in the background, in order. */
    public void flush() {
        if ((!dirty && !countersDirty) || (file == null && sink == null)) {
            return;
        }
        String json = GSON.toJson(DiscoveryJson.write(entries, bookmarks));
        dirty = false;
        countersDirty = false;
        ticksSinceSave = 0;
        writer.submit(() -> write(json));
    }

    /** Writes the newest snapshot and waits for the queue to drain. Used on close and shutdown. */
    public void flushBlocking() {
        if (file == null && sink == null) {
            return;
        }
        String json = GSON.toJson(DiscoveryJson.write(entries, bookmarks));
        dirty = false;
        countersDirty = false;
        ticksSinceSave = 0;
        Future<?> task = writer.submit(() -> write(json));
        try {
            task.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            write(json);
        } catch (Exception e) {
            write(json);
        }
    }

    private void write(String json) {
        synchronized (writeLock) {
            if (sink != null) {
                sink.write(json);
                return;
            }
            if (file == null) {
                return;
            }
            Path temp = null;
            try {
                Files.createDirectories(file.getParent());
                temp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
                Files.write(temp, json.getBytes(StandardCharsets.UTF_8));
                try {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicUnsupported) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception e) {
                Vellum.LOG.warn("Could not save {}: {}", file, e.toString());
                if (temp != null) {
                    try {
                        Files.deleteIfExists(temp);
                    } catch (IOException ignored) {
                        // nothing else to do
                    }
                }
            }
        }
    }

    public void reset() {
        entries.clear();
        bookmarks.clear();
        dirty = true;
        flushBlocking();
    }
}
