package dev.vellum.ui;

import net.minecraft.client.MinecraftClient;

/** Draws the discovery toast over the game for Minecraft 1.9.4-1.12.2. */
public final class Hud {

    private Hud() {
    }

    public static void render(MinecraftClient client, float tickDelta) {
        if (client == null || !Toast.visible()) {
            return;
        }
        Toast.render(new GuiCanvas(client));
    }
}
