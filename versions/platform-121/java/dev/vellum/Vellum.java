package dev.vellum;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.catalog.Catalog;
import dev.vellum.catalog.Classifier;
import dev.vellum.catalog.Chapter;
import dev.vellum.data.DiscoveryStore;
import dev.vellum.data.ScanTracker;
import dev.vellum.ui.BookScreen;
import dev.vellum.ui.Hud;
import dev.vellum.ui.Toast;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vellum - a collector's field guide. Every item the player picks up is written into a parchment
 * ledger for good, sorted into ten chapters.
 */
public final class Vellum implements ClientModInitializer {

    public static final String MOD_ID = "vellum";
    public static final Logger LOG = LoggerFactory.getLogger("Vellum");

    public static KeyMapping openBook;

    private int ticks;
    private final ScanTracker scanTracker = new ScanTracker();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        VellumConfig.get().load();
        VellumSounds.register();
        DiscoveryStore.get().load();

        openBook = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vellum.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V,
                "key.categories.vellum"));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            VellumConfig.get().save();
            DiscoveryStore.get().flushBlocking();
        }, "Vellum-Shutdown"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> Hud.render(graphics));
        dev.vellum.command.VellumCommands.register();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            DiscoveryStore.get().flushBlocking();
            Toast.clear();
            scanTracker.clear();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            VellumConfig.get().save();
            DiscoveryStore.get().flushBlocking();
        });

        LOG.info("Vellum loaded: field guide, glyph atlases and {} chapters", Chapter.values().length);
    }

    private void onTick(Minecraft client) {
        Toast.tick(client.screen != null);
        DiscoveryStore.get().tick();

        if (openBook != null) {
            while (openBook.consumeClick()) {
                if (client.screen == null && client.player != null) {
                    client.setScreen(new BookScreen());
                }
            }
        }

        if (client.player == null || client.level == null) {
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

    /**
     * Reads every inventory slot once per scan. A sighting counts only when an item appears after
     * being absent, so "seen" means something and a still inventory writes nothing.
     */
    private void scanInventory(Minecraft client) {
        var inventory = client.player.getInventory();
        java.util.Map<String, ItemStack> stacks = new java.util.LinkedHashMap<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (key != null) {
                stacks.putIfAbsent(key.toString(), stack);
            }
        }

        java.util.Set<String> fresh = scanTracker.newSightings(stacks.keySet());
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
            if (DiscoveryStore.get().record(id, System.currentTimeMillis())) {
                newEntries++;
                lastId = id;
                lastTier = rarity.ordinal();
                lastName = stack.getHoverName().getString();
                ResourceLocation key = ResourceLocation.tryParse(id);
                lastChapter = Classifier.classify(key == null ? id : key.getPath(), rarity != Rarity.COMMON);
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
