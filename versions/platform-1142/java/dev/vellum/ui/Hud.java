package dev.vellum.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.options.GameOptions;

/** Draws the discovery toast over the game for Minecraft 1.14.x. */
public final class Hud {

    private Hud() {
    }

    public static void render(float tickDelta) {
        if (!Toast.visible()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null) {
            return;
        }
        GameOptions options = client.options;
        if (options != null && options.hudHidden) {
            return;
        }
        Toast.render(new GuiCanvas(client));
    }
}
