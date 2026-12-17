package dev.vellum.ui;

import net.minecraft.client.MinecraftClient;

/** Draws the discovery toast over the game for Minecraft 1.13.2. */
public final class Hud {

    private Hud() {
    }

    public static void render() {
        if (!Toast.visible()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.field_19944 == null) {
            return;
        }
        Toast.render(new GuiCanvas(client));
    }
}
