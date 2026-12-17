package dev.vellum;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.vellum.data.Discovery;
import dev.vellum.data.DiscoveryJson;
import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;
import dev.vellum.ui.model.Ledger;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscoveryJsonTest {

    private static final Gson GSON = new Gson();

    @Test
    void roundTripsThroughText() {
        Map<String, Discovery> entries = new LinkedHashMap<>();
        entries.put("minecraft:diamond", new Discovery(1_700_000_000_000L, 7));
        entries.put("minecraft:oak_log", new Discovery(1_700_000_100_000L, 1));
        Set<String> marks = new LinkedHashSet<>(List.of("minecraft:diamond"));

        String json = GSON.toJson(DiscoveryJson.write(entries, marks));
        DiscoveryJson.Snapshot back = DiscoveryJson.read(GSON.fromJson(json, JsonObject.class));

        assertEquals(2, back.entries().size());
        assertEquals(1_700_000_000_000L, back.entries().get("minecraft:diamond").first);
        assertEquals(7, back.entries().get("minecraft:diamond").seen);
        assertEquals(1, back.entries().get("minecraft:oak_log").seen);
        assertEquals(Set.of("minecraft:diamond"), back.bookmarks());
    }

    @Test
    void missingOrBrokenNodesReadAsEmpty() {
        DiscoveryJson.Snapshot empty = DiscoveryJson.read(null);
        assertTrue(empty.entries().isEmpty());
        assertTrue(empty.bookmarks().isEmpty());

        JsonObject junk = GSON.fromJson("{\"entries\":{\"x\":5,\"y\":{\"seen\":2}},\"bookmarks\":\"nope\"}",
                JsonObject.class);
        DiscoveryJson.Snapshot back = DiscoveryJson.read(junk);
        assertEquals(1, back.entries().size());
        assertEquals(2, back.entries().get("y").seen);
        assertTrue(back.bookmarks().isEmpty());
    }

    @Test
    void bookModelSearchAndLedgerCounts() {
        EntryView diamond = new EntryView("minecraft:diamond", "Diamond", 0, 0, 64);
        EntryView emerald = new EntryView("minecraft:emerald", "Emerald", 0, 0, 64);
        EntryView bread = new EntryView("minecraft:bread", "Bread", 0, 1, 64);
        BookModel model = new BookModel(List.of(
                new ChapterView(0, "I", "Ores", "deep", List.of(diamond, emerald)),
                new ChapterView(1, "II", "Provisions", "food", List.of(bread))));

        Ledger ledger = new Ledger() {
            @Override
            public boolean isRecorded(String id) {
                return id.endsWith("diamond");
            }

            @Override
            public boolean isBookmarked(String id) {
                return false;
            }

            @Override
            public int seen(String id) {
                return 1;
            }

            @Override
            public long firstSeen(String id) {
                return 1L;
            }
        };

        assertEquals(3, model.total());
        assertEquals(1, model.found(ledger));
        assertEquals(1, model.chapter(0).found(ledger));
        assertEquals(0, model.chapter(1).found(ledger));
        assertFalse(model.search("emerald").isEmpty());
        assertEquals(1, model.search("EM").size());
        assertEquals(3, model.search("").size());
        assertTrue(model.search("zzz").isEmpty());
    }
}
