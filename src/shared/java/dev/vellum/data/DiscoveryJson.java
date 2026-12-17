package dev.vellum.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure JSON codec for the discovery store. Kept apart from the store itself so it can be unit
 * tested without a game instance.
 */
public final class DiscoveryJson {

    public static final int VERSION = 1;

    private DiscoveryJson() {
    }

    public static final class Snapshot {
        private final Map<String, Discovery> entries;
        private final Set<String> bookmarks;

        public Snapshot(Map<String, Discovery> entries, Set<String> bookmarks) {
            this.entries = entries;
            this.bookmarks = bookmarks;
        }

        public Map<String, Discovery> entries() {
            return entries;
        }

        public Set<String> bookmarks() {
            return bookmarks;
        }
    }

    public static JsonObject write(Map<String, Discovery> entries, Set<String> bookmarks) {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);
        JsonObject items = new JsonObject();
        for (Map.Entry<String, Discovery> entry : entries.entrySet()) {
            JsonObject node = new JsonObject();
            node.addProperty("first", entry.getValue().first);
            node.addProperty("seen", entry.getValue().seen);
            items.add(entry.getKey(), node);
        }
        root.add("entries", items);
        JsonArray marks = new JsonArray();
        for (String mark : bookmarks) {
            marks.add(new com.google.gson.JsonPrimitive(mark));
        }
        root.add("bookmarks", marks);
        return root;
    }

    public static Snapshot read(JsonObject root) {
        Map<String, Discovery> entries = new LinkedHashMap<>();
        Set<String> bookmarks = new LinkedHashSet<>();
        if (root == null) {
            return new Snapshot(entries, bookmarks);
        }
        JsonElement itemsNode = root.get("entries");
        if (itemsNode != null && itemsNode.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : itemsNode.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                if (value == null || !value.isJsonObject()) {
                    continue;
                }
                JsonObject node = value.getAsJsonObject();
                long first = node.has("first") ? node.get("first").getAsLong() : 0L;
                int seen = node.has("seen") ? node.get("seen").getAsInt() : 1;
                entries.put(entry.getKey(), new Discovery(first, seen));
            }
        }
        JsonElement marksNode = root.get("bookmarks");
        if (marksNode != null && marksNode.isJsonArray()) {
            for (JsonElement mark : marksNode.getAsJsonArray()) {
                if (mark.isJsonPrimitive()) {
                    bookmarks.add(mark.getAsString());
                }
            }
        }
        return new Snapshot(entries, bookmarks);
    }
}
