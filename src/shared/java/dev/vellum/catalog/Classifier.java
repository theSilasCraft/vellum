package dev.vellum.catalog;

import java.util.Locale;
import java.util.Set;

/**
 * Puts an item into exactly one chapter. Pure text rules, so the mapping can be unit tested and
 * does not depend on client state. Specific subjects win over materials: an ancient debris is a
 * Nether find before it is an ore.
 */
public final class Classifier {

    private Classifier() {
    }

    private static Set<String> set(String... values) {
        return java.util.Collections.unmodifiableSet(
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList(values)));
    }

    private static final Set<String> RELIC_IDS = set(
            "nether_star", "totem_of_undying", "elytra", "trident", "heart_of_the_sea",
            "echo_shard", "enchanted_golden_apple", "dragon_egg", "beacon", "conduit",
            "netherite_ingot", "netherite_scrap", "recovery_compass", "respawn_anchor",
            "golden_apple", "golden_carrot", "experience_bottle", "end_crystal",
            "heavy_core", "mace", "ominous_bottle", "music_disc", "disc_fragment_5",
            "sniffer_egg", "trial_key", "ominous_trial_key", "breeze_rod", "wind_charge",
            "bogged_spawn_egg");

    private static final Set<String> ARCANA = set(
            "book", "writable_book", "written_book", "knowledge_book", "enchanted_book",
            "brewing_stand", "cauldron", "glass_bottle", "potion", "splash_potion", "lingering_potion",
            "experience_bottle", "ender_pearl", "ender_eye", "enchanting_table", "bookshelf",
            "chiseled_bookshelf", "sculk", "sculk_sensor", "calibrated_sculk_sensor", "sculk_shrieker",
            "sculk_catalyst", "sculk_vein", "amethyst_shard", "amethyst_cluster", "budding_amethyst",
            "spyglass", "compass", "clock", "map", "filled_map", "recovery_compass", "brush");

    private static final Set<String> FAUNA = set(
            "leather", "rabbit_hide", "feather", "egg", "honeycomb", "honey_bottle", "milk_bucket",
            "beef", "porkchop", "chicken", "mutton", "rabbit", "cod", "salmon", "tropical_fish",
            "pufferfish", "rotten_flesh", "spider_eye", "fermented_spider_eye", "bone", "bone_meal",
            "ink_sac", "glow_ink_sac", "string", "slime_ball", "magma_cream", "blaze_powder",
            "ghast_tear", "turtle_scute", "armadillo_scute");

    private static final Set<String> WOOD = set(
            "stick", "bowl", "crafting_table", "chest", "barrel", "ladder", "scaffolding",
            "fletching_table", "cartography_table", "smithing_table", "loom", "lectern",
            "composter", "beehive", "note_block", "jukebox", "bookshelf", "chiseled_bookshelf",
            "torch", "soul_torch", "campfire", "soul_campfire", "sign", "hanging_sign",
            "crafting_table", "paper", "bamboo", "charcoal", "coal");

    private static final Set<String> STONE = set(
            "gravel", "sand", "red_sand", "clay", "clay_ball", "brick", "nether_brick",
            "mud", "packed_mud", "mud_brick", "snow", "snowball", "ice", "blue_ice",
            "packed_ice", "dripstone_block", "pointed_dripstone", "flint", "obsidian",
            "crying_obsidian", "bedrock", "tuff", "calcite", "magma_block", "sponge",
            "sea_lantern", "prismarine", "prismarine_shard", "prismarine_crystals");

    private static final Set<String> NETHER = set(
            "netherrack", "nether_wart", "nether_wart_block", "netherite_scrap", "ancient_debris",
            "blaze_rod", "blaze_powder", "ghast_tear", "soul_sand", "soul_soil", "glowstone",
            "glowstone_dust", "shroomlight", "crimson_fungus", "warped_fungus",
            "crimson_nylium", "warped_nylium", "nether_brick", "magma_block", "gilded_blackstone",
            "piglin_banner_pattern", "respawn_anchor", "quartz", "nether_quartz_ore");

    private static final Set<String> END = set(
            "end_stone", "end_stone_brick", "end_crystal", "ender_pearl", "ender_eye",
            "chorus_fruit", "popped_chorus_fruit", "chorus_flower", "purpur_block",
            "purpur_pillar", "shulker_shell", "elytra", "dragon_breath", "dragon_egg",
            "end_rod", "end_portal_frame", "shulker_box", "endermite_spawn_egg");

    private static final Set<String> FLORA = set(
            "wheat", "wheat_seeds", "carrot", "potato", "beetroot", "beetroot_seeds",
            "melon", "melon_slice", "melon_seeds", "pumpkin", "pumpkin_seeds", "sugar_cane",
            "sweet_berries", "glow_berries", "brown_mushroom", "red_mushroom", "mushroom_stew",
            "kelp", "dried_kelp", "dried_kelp_block", "seagrass", "sea_pickle",
            "vine", "lily_pad", "cactus", "dead_bush", "fern", "large_fern", "tall_grass",
            "short_grass", "cocoa_beans", "nether_wart", "chorus_fruit", "bamboo",
            "oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling",
            "acacia_sapling", "dark_oak_sapling", "cherry_sapling", "pale_oak_sapling",
            "mangrove_propagule", "azalea", "flowering_azalea", "moss_block", "moss_carpet",
            "pink_petals", "spore_blossom", "big_dripleaf", "small_dripleaf", "glow_lichen",
            "poppy", "dandelion", "blue_orchid", "allium", "azure_bluet", "oxeye_daisy",
            "cornflower", "lily_of_the_valley", "wither_rose", "sunflower", "lilac",
            "rose_bush", "peony", "torchflower", "pitcher_plant", "closed_eyeblossom",
            "open_eyeblossom", "cactus_flower", "short_dry_grass", "tall_dry_grass",
            "bush", "firefly_bush", "leaf_litter", "wildflowers");

    private static final String[] METAL_TOKENS = {
            "iron", "gold", "copper", "netherite", "ingot", "nugget", "ore", "raw_", "scrap",
            "anvil", "rail", "chain", "cauldron", "bucket", "shears", "flint_and_steel",
            "minecart", "hopper", "piston", "observer", "lever", "button", "pressure_plate"
    };

    private static final String[] STONE_TOKENS = {
            "stone", "cobble", "deepslate", "diorite", "granite", "andesite", "tuff", "calcite",
            "basalt", "blackstone", "dirt", "sand", "gravel", "clay", "terracotta", "brick",
            "glass", "quartz", "sandstone", "prismarine", "purpur", "mud", "snow", "ice",
            "obsidian", "bedrock", "ochre_froglight", "verdant_froglight", "pearlescent_froglight"
    };

    private static final String[] WOOD_TOKENS = {
            "planks", "_log", "_wood", "stem", "hyphae", "stripped_", "slab", "stairs", "fence",
            "door", "trapdoor", "sign", "boat", "raft", "roots", "bamboo", "mangrove",
            "_planks", "barrel", "chest", "table", "shelf"
    };

    private static final String[] FAUNA_TOKENS = {
            "spawn_egg", "horse_armor", "leather", "pearl", "shell", "tear", "scale", "hide",
            "feather", "wool", "carpet", "banner", "bed", "lead", "saddle", "hay_block",
            "apple", "bread", "cookie", "cake", "pie", "stew", "soup", "juice", "chop",
            "beef", "pork", "chicken", "mutton", "rabbit", "fish", "cod", "salmon", "honey",
            "egg", "bone", "flesh", "eye", "web", "string", "arrow", "bow", "crossbow"
    };

    private static final String[] ARCANE_TOKENS = {
            "redstone", "glowstone", "amethyst", "lapis", "experience", "enchanted", "potion",
            "brewing", "book", "scroll", "rune", "crystal", "wand", "totem", "shard", "dust",
            "gunpowder", "spider_eye", "fermented", "sugar", "blaze", "ghast", "sculk",
            "echo", "resonance", "chorus", "ender", "end_", "dragon", "shulker", "phantom"
    };

    private static final String[] NETHER_TOKENS = {
            "nether", "crimson", "warped", "soul_", "blaze", "ghast", "magma", "basalt",
            "blackstone", "piglin", "hoglin", "strider", "quartz", "glowstone", "ancient_debris"
    };

    private static final String[] TOOL_TOKENS = {
            "sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings",
            "boots", "_tier", "smithing_template", "banner_pattern", "dye", "pottery_sherd",
            "armor_trim", "disc_", "music_disc"
    };

    public static Chapter classify(String id, boolean rare) {
        String path = id.toLowerCase(Locale.ROOT);
        if (path.startsWith("minecraft:")) {
            path = path.substring("minecraft:".length());
        }
        if (isRelic(path, rare)) {
            return Chapter.RELICS;
        }
        boolean nether = containsAny(path, NETHER_TOKENS) || NETHER.contains(path);
        if (nether) {
            return Chapter.NETHER;
        }
        boolean end = END.contains(path) || path.contains("end_") || path.contains("shulker")
                || path.contains("chorus") || path.contains("purpur") || path.contains("dragon");
        if (end) {
            return Chapter.END;
        }
        if (hasPrefixOrIs(path, "_ore") || path.endsWith("_ore") || path.contains("raw_")
                || path.contains("_ingot") || path.contains("_nugget") || path.contains("netherite")) {
            return Chapter.METALS;
        }
        if (isAnyOf(path, "iron", "gold", "copper", "coal", "charcoal", "diamond", "emerald")) {
            return Chapter.METALS;
        }
        if (path.contains("amethyst") || path.contains("sculk") || path.contains("experience")
                || path.contains("enchanted") || path.contains("potion") || path.contains("book")
                || path.contains("redstone") || path.contains("lapis") || path.contains("glowstone")) {
            return Chapter.ARCANE;
        }
        if (FLORA.contains(path) || path.endsWith("_seeds") || path.contains("sapling")
                || path.contains("leaves") || path.contains("flower") || path.endsWith("_tulip")
                || path.contains("mushroom") || path.contains("coral") || path.contains("_grass")
                || path.contains("_fern") || path.contains("azalea") || path.contains("moss")) {
            return Chapter.FLORA;
        }
        if (FAUNA.contains(path) || containsAny(path, new String[]{"spawn_egg", "_wool", "_carpet",
                "raw_", "_meat", "cooked_", "horse_armor", "wolf_armor", "harness"})
                || isFoodWord(path)) {
            return Chapter.FAUNA;
        }
        if (WOOD.contains(path) || containsAny(path, WOOD_TOKENS)) {
            return Chapter.WOOD;
        }
        if (STONE.contains(path) || containsAny(path, STONE_TOKENS)) {
            return Chapter.STONE;
        }
        if (containsAny(path, METAL_TOKENS)) {
            return Chapter.METALS;
        }
        if (containsAny(path, ARCANE_TOKENS)) {
            return Chapter.ARCANE;
        }
        if (containsAny(path, FAUNA_TOKENS)) {
            return Chapter.FAUNA;
        }
        return Chapter.CURIOS;
    }

    private static boolean isRelic(String path, boolean rare) {
        if (RELIC_IDS.contains(path)) {
            return true;
        }
        if (path.startsWith("music_disc_") || path.startsWith("disc_fragment")) {
            return true;
        }
        return rare && (path.contains("template") || path.contains("sherd"));
    }

    private static boolean isFoodWord(String path) {
        return path.endsWith("_apple") || path.endsWith("_pie") || path.endsWith("_stew")
                || path.endsWith("_soup") || path.equals("bread") || path.equals("cookie")
                || path.equals("cake");
    }

    private static boolean hasPrefixOrIs(String path, String token) {
        return path.startsWith(token) || path.equals(token.substring(1));
    }

    private static boolean isAnyOf(String path, String... tokens) {
        for (String token : tokens) {
            if (path.equals(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsAny(String path, String... tokens) {
        for (String token : tokens) {
            if (path.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
