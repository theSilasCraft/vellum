package dev.vellum;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundCategory;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.util.Identifier;

/**
 * UI sounds for 1.9.4-1.12.2. In these versions a sound is addressed by its registered id from
 * {@code sounds.json}; there is no SoundEvent object to register.
 */
public final class VellumSounds {

    public static Identifier PAGE_TURN;
    public static Identifier BOOK_OPEN;
    public static Identifier BOOK_CLOSE;
    public static Identifier DISCOVER;
    public static Identifier SEAL;
    public static Identifier HOVER;
    public static Identifier CLICK;
    public static Identifier BOOKMARK;

    private VellumSounds() {
    }

    public static void register() {
        PAGE_TURN = Vellum.id("page_turn");
        BOOK_OPEN = Vellum.id("book_open");
        BOOK_CLOSE = Vellum.id("book_close");
        DISCOVER = Vellum.id("discover");
        SEAL = Vellum.id("seal");
        HOVER = Vellum.id("hover");
        CLICK = Vellum.id("click");
        BOOKMARK = Vellum.id("bookmark");
    }

    public static void play(Identifier event, float pitch, float volume) {
        if (event == null || !VellumConfig.get().soundEnabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return;
        }
        try {
            client.getSoundManager().play(new PositionedSoundInstance(event, SoundCategory.MASTER,
                    volume, pitch, false, 0, SoundInstance.AttenuationType.NONE, 0f, 0f, 0f));
        } catch (Throwable t) {
            Vellum.LOG.warn("Could not play sound {}: {}", event, t.toString());
        }
    }
}
