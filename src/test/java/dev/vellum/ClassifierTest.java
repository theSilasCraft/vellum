package dev.vellum;

import dev.vellum.catalog.Chapter;
import dev.vellum.catalog.Classifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassifierTest {

    private static Chapter of(String path) {
        return Classifier.classify(path, false);
    }

    private static Chapter rare(String path) {
        return Classifier.classify(path, true);
    }

    @Test
    void oresAndMetals() {
        assertEquals(Chapter.METALS, of("iron_ore"));
        assertEquals(Chapter.METALS, of("deepslate_diamond_ore"));
        assertEquals(Chapter.METALS, of("gold_ingot"));
        assertEquals(Chapter.METALS, of("diamond"));
        assertEquals(Chapter.METALS, of("iron_nugget"));
    }

    @Test
    void stoneAndWood() {
        assertEquals(Chapter.STONE, of("cobblestone"));
        assertEquals(Chapter.STONE, of("deepslate_tiles"));
        assertEquals(Chapter.STONE, of("glass"));
        assertEquals(Chapter.WOOD, of("oak_planks"));
        assertEquals(Chapter.WOOD, of("birch_log"));
        assertEquals(Chapter.WOOD, of("crafting_table"));
        assertEquals(Chapter.WOOD, of("torch"));
    }

    @Test
    void floraAndFauna() {
        assertEquals(Chapter.FLORA, of("wheat"));
        assertEquals(Chapter.FLORA, of("poppy"));
        assertEquals(Chapter.FLORA, of("oak_leaves"));
        assertEquals(Chapter.FLORA, of("bamboo"));
        assertEquals(Chapter.FAUNA, of("cooked_beef"));
        assertEquals(Chapter.FAUNA, of("white_wool"));
        assertEquals(Chapter.FAUNA, of("chicken_spawn_egg"));
        assertEquals(Chapter.FAUNA, of("apple"));
    }

    @Test
    void dimensionsWinOverMaterial() {
        assertEquals(Chapter.NETHER, of("ancient_debris"));
        assertEquals(Chapter.NETHER, of("blaze_rod"));
        assertEquals(Chapter.NETHER, of("crimson_planks"));
        assertEquals(Chapter.END, of("ender_pearl"));
        assertEquals(Chapter.END, of("purpur_block"));
        assertEquals(Chapter.END, of("chorus_fruit"));
    }

    @Test
    void raritiesAndOddities() {
        assertEquals(Chapter.RELICS, of("nether_star"));
        assertEquals(Chapter.RELICS, of("elytra"));
        assertEquals(Chapter.RELICS, of("music_disc_cat"));
        assertEquals(Chapter.RELICS, rare("ward_armor_trim_smithing_template"));
        assertEquals(Chapter.ARCANE, of("enchanted_book"));
        assertEquals(Chapter.ARCANE, of("redstone"));
        assertEquals(Chapter.CURIOS, of("mysterious_trinket"));
    }

    @Test
    void everyItemGetsExactlyOneChapter() {
        String[] ids = {"stone", "oak_log", "wheat", "beef", "redstone", "netherrack",
                "end_stone", "diamond", "elytra", "unknown_thing"};
        for (String id : ids) {
            Chapter chapter = of(id);
            assertEquals(chapter, Classifier.classify(id, false), id);
        }
    }
}
