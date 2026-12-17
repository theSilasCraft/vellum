package dev.vellum.catalog;

import dev.vellum.Vellum;
import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.EntryView;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.registry.Registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Builds the guide from the live item registry once per session. Modded items land in the last
 * chapter, so the ledger grows with the pack instead of breaking.
 */
public final class Catalog {

    private static BookModel model;

    private Catalog() {
    }

    public static BookModel model() {
        if (model == null) {
            model = build();
        }
        return model;
    }

    /**
     * Items that exist in the registry but cannot be collected in survival: technical blocks and
     * creative-only objects. Hiding them keeps the headline percentage a goal a player can reach.
     */
    private static final Set<String> NOT_COLLECTIBLE = new HashSet<String>(Arrays.asList(
            "air", "barrier", "bedrock", "light", "debug_stick", "knowledge_book",
            "command_block", "chain_command_block", "repeating_command_block",
            "structure_block", "structure_void", "jigsaw", "reinforced_deepslate",
            "end_portal", "end_portal_frame", "end_gateway", "moving_piston", "piston_head",
            "fire", "soul_fire", "nether_portal", "bubble_column", "water", "lava",
            "flowing_water", "flowing_lava", "petrified_oak_slab", "vault",
            "infested_stone", "infested_cobblestone", "infested_stone_bricks",
            "infested_mossy_stone_bricks", "infested_cracked_stone_bricks", "infested_chiseled_stone_bricks",
            "infested_deepslate"));

    static boolean collectible(String path) {
        return !NOT_COLLECTIBLE.contains(path) && !path.endsWith("_spawn_egg");
    }

    private static BookModel build() {
        for (Chapter chapter : Chapter.values()) {
            chapter.entries.clear();
        }
        Set<String> seen = new HashSet<String>();
        java.util.Iterator<?> itemIterator = ((Iterable<?>) Registry.ITEM).iterator();
        while (itemIterator.hasNext()) {
            Object next = itemIterator.next();
            if (!(next instanceof Item)) {
                continue;
            }
            Item item = (Item) next;
            Identifier id = Registry.ITEM.getId(item);
            if (id == null || !collectible(id.getPath()) || !seen.add(id.toString())) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            String name = stack.getName() == null ? "" : stack.getName().getString();
            if (name == null || name.trim().isEmpty()) {
                name = id.getPath();
            }
            Rarity rarity = stack.getRarity();
            if (rarity == null) {
                rarity = Rarity.COMMON;
            }
            boolean rare = rarity != Rarity.COMMON;
            Chapter chapter = Classifier.classify(id.getPath(), rare);
            chapter.entries.add(new EntryView(id.toString(), name, rarity.ordinal(), chapter.ordinal(),
                    Math.max(1, stack.getMaxCount())));
        }

        List<dev.vellum.ui.model.ChapterView> chapters = new ArrayList<dev.vellum.ui.model.ChapterView>();
        for (Chapter chapter : Chapter.values()) {
            chapter.entries.sort(new Comparator<EntryView>() {
                @Override
                public int compare(EntryView a, EntryView b) {
                    return a.name().toLowerCase(Locale.ROOT).compareTo(b.name().toLowerCase(Locale.ROOT));
                }
            });
            chapters.add(chapter.toView());
        }
        BookModel built = new BookModel(chapters);
        Vellum.LOG.info("Catalog built: {} entries in {} chapters", built.total(), built.size());
        return built;
    }
}
