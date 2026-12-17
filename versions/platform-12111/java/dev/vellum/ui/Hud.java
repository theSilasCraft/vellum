package dev.vellum.ui;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Draws the discovery toast over the game for this game version. */
public final class Hud {

    private Hud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (!Toast.visible() || graphics == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        Toast.render(new GuiCanvas(graphics, client));
    }
}
