package dev.vellum.ui;

import net.minecraft.client.Minecraft;

/** Draws the discovery toast over the game for Minecraft 1.14.4. */
public final class Hud {

    private Hud() {
    }

    public static void render(float tickDelta) {
        if (!Toast.visible()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.screen != null || client.player == null || client.level == null) {
            return;
        }
        if (client.options != null && client.options.hideGui) {
            return;
        }
        Toast.render(new GuiCanvas(client));
    }
}
