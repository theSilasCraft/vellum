package dev.vellum;

import dev.vellum.catalog.Catalog;
import dev.vellum.catalog.Chapter;
import dev.vellum.catalog.Classifier;
import dev.vellum.data.DiscoveryStore;
import dev.vellum.data.ScanTracker;
import dev.vellum.ui.BookScreen;
import dev.vellum.ui.Hud;
import dev.vellum.ui.Toast;
import net.fabricmc.api.ClientModInitializer;
import net.legacyfabric.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.legacyfabric.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.legacyfabric.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Vellum - a collector's field guide. Every item the player picks up is written into a parchment
 * ledger for good, sorted into ten chapters. Legacy Fabric edition for Minecraft 1.9.4-1.12.2.
 */
public final class Vellum implements ClientModInitializer {

    public static final String MOD_ID = "vellum";
    public static final Logger LOG = LoggerFactory.getLogger("Vellum");

    public static KeyBinding openBook;

    private static int ticks;
    private static final ScanTracker SCAN_TRACKER = new ScanTracker();

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        VellumConfig.get().load();
        VellumSounds.register();
        DiscoveryStore.get().load();

        openBook = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.vellum.open", 47, "key.categories.vellum"));
        HudRenderCallback.EVENT.register(Hud::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            DiscoveryStore.get().flushBlocking();
            Toast.clear();
            SCAN_TRACKER.clear();
            ticks = 0;
        });

        LOG.info("Vellum loaded: field guide, glyph atlases and {} chapters", Chapter.values().length);
    }

    /** Called from the client tick mixin. */
    public static void onClientTick(MinecraftClient client) {
        if (client == null) {
            return;
        }
        Toast.tick(client.currentScreen != null);
        DiscoveryStore.get().tick();

        if (openBook != null) {
            while (openBook.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new BookScreen());
                }
            }
        }

        if (client.player == null || client.world == null) {
            return;
        }
        if (!VellumConfig.get().recordInCreative && client.player.isCreative()) {
            return;
        }

        ticks++;
        if (ticks % Math.max(1, VellumConfig.get().scanIntervalTicks) != 0) {
            return;
        }
        scanInventory(client);
    }

    /** Called when the game shuts down. */
    public static void onClientStopping() {
        VellumConfig.get().save();
        DiscoveryStore.get().flushBlocking();
    }

    /**
     * Reads every inventory slot once per scan. A sighting counts only when an item appears after
     * being absent, so "seen" means something and a still inventory writes nothing.
     */
    private static void scanInventory(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }
        PlayerInventory inventory = player.inventory;
        Map<String, ItemStack> stacks = new LinkedHashMap<String, ItemStack>();
        int size = inventory.getInvSize();
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getInvStack(slot);
            if (stack == null || stack.count <= 0 || stack.getItem() == null) {
                continue;
            }
            Identifier key = Item.REGISTRY.getIdentifier(stack.getItem());
            if (key != null) {
                String id = key.toString();
                if (!stacks.containsKey(id)) {
                    stacks.put(id, stack);
                }
            }
        }

        Set<String> fresh = SCAN_TRACKER.newSightings(stacks.keySet());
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
                String name = stack.getItem().getDisplayName(stack);
                if (name == null || name.trim().isEmpty()) {
                    name = new Identifier(id).getPath();
                }
                lastName = name;
                lastChapter = Classifier.classify(new Identifier(id).getPath(), rarity != Rarity.COMMON);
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
