package dev.vellum.catalog;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The headline percentage is only honest if every catalogued item can be obtained in survival. */
class CatalogFilterTest {

    @Test
    void creativeOnlyItemsAreExcluded() {
        assertFalse(Catalog.collectible("zombie_spawn_egg"));
        assertFalse(Catalog.collectible("creeper_spawn_egg"));
        assertFalse(Catalog.collectible("barrier"));
        assertFalse(Catalog.collectible("bedrock"));
        assertFalse(Catalog.collectible("command_block"));
        assertFalse(Catalog.collectible("structure_void"));
        assertFalse(Catalog.collectible("debug_stick"));
        assertFalse(Catalog.collectible("knowledge_book"));
        assertFalse(Catalog.collectible("end_portal_frame"));
        assertFalse(Catalog.collectible("vault"));
        assertFalse(Catalog.collectible("petrified_oak_slab"));
        assertFalse(Catalog.collectible("infested_deepslate"));
        assertFalse(Catalog.collectible("light"));
    }

    @Test
    void survivalItemsStay() {
        assertTrue(Catalog.collectible("diamond"));
        assertTrue(Catalog.collectible("oak_stairs"));
        assertTrue(Catalog.collectible("elytra"));
        assertTrue(Catalog.collectible("nether_star"));
        assertTrue(Catalog.collectible("enchanted_golden_apple"));
        assertTrue(Catalog.collectible("spawner"), "silk touch makes a spawner collectible");
        assertTrue(Catalog.collectible("trial_spawner"), "silk touch makes a trial spawner collectible");
        assertTrue(Catalog.collectible("budding_amethyst"), "silk touch makes budding amethyst collectible");
    }

    @Test
    void theDenyListHasNoDuplicates() {
        assertDoesNotThrow(() -> Catalog.collectible("stone"));
    }
}
