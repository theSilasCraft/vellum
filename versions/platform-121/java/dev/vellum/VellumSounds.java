package dev.vellum;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Registered UI sounds. Files live in {@code assets/vellum/sounds}, catalogued by sounds.json. */
public final class VellumSounds {

    public static SoundEvent PAGE_TURN;
    public static SoundEvent BOOK_OPEN;
    public static SoundEvent BOOK_CLOSE;
    public static SoundEvent DISCOVER;
    public static SoundEvent SEAL;
    public static SoundEvent HOVER;
    public static SoundEvent CLICK;
    public static SoundEvent BOOKMARK;

    private VellumSounds() {
    }

    public static void register() {
        PAGE_TURN = register("page_turn");
        BOOK_OPEN = register("book_open");
        BOOK_CLOSE = register("book_close");
        DISCOVER = register("discover");
        SEAL = register("seal");
        HOVER = register("hover");
        CLICK = register("click");
        BOOKMARK = register("bookmark");
    }

    private static SoundEvent register(String name) {
        ResourceLocation id = Vellum.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void play(SoundEvent event, float pitch, float volume) {
        if (event == null || !VellumConfig.get().soundEnabled) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return;
        }
        client.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
}
