package dev.vellum;

import dev.vellum.catalog.Chapter;
import dev.vellum.catalog.Classifier;
import dev.vellum.data.DiscoveryStore;
import dev.vellum.data.ScanTracker;
import dev.vellum.ui.BookScreen;
import dev.vellum.ui.Toast;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.registry.Registry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Vellum - a collector's field guide. Every item the player picks up is written into a parchment
 * ledger for good, sorted into ten chapters. Minecraft 1.13.2 build on Legacy Fabric with no
 * Fabric API: tick, HUD and key hooks come from mixins in {@code dev.vellum.mixin}.
 */
public final class Vellum implements ClientModInitializer {

    public static final String MOD_ID = "vellum";
    public static final Logger LOG = LogManager.getLogger("Vellum");

    private int ticks;
    private boolean wasInWorld;
    private final ScanTracker scanTracker = new ScanTracker();

    private static Vellum active;

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        active = this;
        VellumConfig.get().load();
        VellumSounds.register();
        DiscoveryStore.get().load();
        LOG.info("Vellum loaded: field guide, glyph atlases and {} chapters", Chapter.values().length);
    }

    /** Called from the client tick mixin. */
    public static void onClientTick() {
        if (active != null) {
            active.tick();
        }
    }

    /** Called from the client stop mixin. */
    public static void onShutdown() {
        VellumConfig.get().save();
        DiscoveryStore.get().flushBlocking();
        Toast.clear();
    }

    private void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        Toast.tick(client.currentScreen != null);
        DiscoveryStore.get().tick();

        if (client.player == null || client.world == null) {
            if (wasInWorld) {
                wasInWorld = false;
                DiscoveryStore.get().flushBlocking();
                Toast.clear();
                scanTracker.clear();
            }
            return;
        }
        wasInWorld = true;
        if (!VellumConfig.get().recordInCreative && client.player.isCreative()) {
            return;
        }

        ticks++;
        if (ticks % Math.max(1, VellumConfig.get().scanIntervalTicks) != 0) {
            return;
        }
        scanInventory(client);
    }

    /**
     * Reads every inventory slot once per scan. A sighting counts only when an item appears after
     * being absent, so "seen" means something and a still inventory writes nothing.
     */
    private void scanInventory(MinecraftClient client) {
        PlayerInventory inventory = client.player.inventory;
        Map<String, ItemStack> stacks = new LinkedHashMap<String, ItemStack>();
        int size = inventory.getInvSize();
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getInvStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();
            Identifier key = Registry.ITEM.getId(item);
            if (key != null) {
                stacks.put(key.toString(), stack);
            }
        }

        Set<String> fresh = scanTracker.newSightings(stacks.keySet());
        int newEntries = 0;
        String lastId = null;
        int lastTier = 0;
        String lastName = "";
        Chapter lastChapter = null;

        for (String id : fresh) {
            ItemStack stack = stacks.get(id);
            if (stack == null) {
                continue;
            }
            Rarity rarity = stack.getRarity();
            if (rarity == null) {
                rarity = Rarity.COMMON;
            }
            if (DiscoveryStore.get().record(id, System.currentTimeMillis())) {
                newEntries++;
                lastId = id;
                lastTier = rarity.ordinal();
                lastChapter = Classifier.classify(new Identifier(id).getPath(), rarity != Rarity.COMMON);
                if (stack.getName() != null) {
                    lastName = stack.getName().getString();
                } else {
                    lastName = id;
                }
            }
        }

        if (newEntries == 1 && lastId != null) {
            Toast.push(lastId, lastName, lastChapter == null ? "" : lastChapter.title, lastTier);
            VellumSounds.play(VellumSounds.DISCOVER, 1f, 0.6f);
        } else if (newEntries > 1) {
            Toast.summary(newEntries);
            VellumSounds.play(VellumSounds.DISCOVER, 0.9f, 0.5f);
        }
    }

}
