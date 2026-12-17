package dev.vellum;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.Sound;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

/** Registered UI sounds. Files live in {@code assets/vellum/sounds}, catalogued by sounds.json. */
public final class VellumSounds {

    public static Sound PAGE_TURN;
    public static Sound BOOK_OPEN;
    public static Sound BOOK_CLOSE;
    public static Sound DISCOVER;
    public static Sound SEAL;
    public static Sound HOVER;
    public static Sound CLICK;
    public static Sound BOOKMARK;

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

    private static Sound register(String name) {
        Identifier id = Vellum.id(name);
        Sound sound = new Sound(id);
        try {
            Registry.SOUND_EVENT.add(id, sound);
        } catch (Throwable t) {
            Vellum.LOG.warn("Could not register sound {}: {}", id, t.toString());
        }
        return sound;
    }

    public static void play(Sound event, float pitch, float volume) {
        if (event == null || !VellumConfig.get().soundEnabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return;
        }
        try {
            client.getSoundManager().play(PositionedSoundInstance.method_14699(event, pitch, volume));
        } catch (Throwable t) {
            Vellum.LOG.warn("Could not play sound: {}", t.toString());
        }
    }
}
