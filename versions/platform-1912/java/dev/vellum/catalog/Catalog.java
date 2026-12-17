package dev.vellum.catalog;

import dev.vellum.Vellum;
import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Builds the guide from the live item registry once per session. Legacy Fabric edition: the item
 * registry is keyed by Identifier and lives on {@link Item#REGISTRY}.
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
     * On 1.9-1.12 every spawn egg is the single "spawn_egg" item, so it is filtered by path.
     */
    private static final Set<String> NOT_COLLECTIBLE = new HashSet<String>(Arrays.asList(
            "air", "barrier", "bedrock", "light", "debug_stick", "knowledge_book",
            "command_block", "chain_command_block", "repeating_command_block",
            "structure_block", "structure_void", "jigsaw", "reinforced_deepslate",
            "end_portal", "end_portal_frame", "end_gateway", "moving_piston", "piston_head",
            "fire", "soul_fire", "nether_portal", "bubble_column", "water", "lava",
            "flowing_water", "flowing_lava", "petrified_oak_slab", "vault",
            "infested_stone", "infested_cobblestone", "infested_stone_bricks",
            "infested_mossy_stone_bricks", "infested_cracked_stone_bricks",
            "infested_chiseled_stone_bricks", "infested_deepslate", "spawn_egg"));

    static boolean collectible(String path) {
        return !NOT_COLLECTIBLE.contains(path) && !path.endsWith("_spawn_egg");
    }

    private static BookModel build() {
        for (Chapter chapter : Chapter.values()) {
            chapter.entries.clear();
        }
        Set<String> seen = new HashSet<String>();
        for (Identifier id : Item.REGISTRY.getKeySet()) {
            if (id == null) {
                continue;
            }
            Item item = Item.REGISTRY.get(id);
            if (item == null || item == Items.AIR) {
                continue;
            }
            if (!collectible(id.getPath()) || !seen.add(id.toString())) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            String name = item.getDisplayName(stack);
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

        List<ChapterView> chapters = new ArrayList<ChapterView>();
        for (Chapter chapter : Chapter.values()) {
            Collections.sort(chapter.entries, new Comparator<EntryView>() {
                @Override
                public int compare(EntryView a, EntryView b) {
                    return a.name().toLowerCase(Locale.ROOT).compareTo(b.name().toLowerCase(Locale.ROOT));
                }
            });
            chapters.add(chapter.toView());
        }
        BookModel built = new BookModel(chapters);
        Vellum.LOG.info("Catalog built: {} entries in {} chapters",
                Integer.valueOf(built.total()), Integer.valueOf(built.size()));
        return built;
    }
}
