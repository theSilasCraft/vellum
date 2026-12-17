package dev.vellum.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;

/** Draws the discovery toast over the game for Minecraft 1.16.x. */
public final class Hud {

    private Hud() {
    }

    public static void render(PoseStack poseStack, float tickDelta) {
        if (!Toast.visible() || poseStack == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.screen != null || client.player == null || client.level == null) {
            return;
        }
        if (client.options != null && client.options.hideGui) {
            return;
        }
        Toast.render(new GuiCanvas(poseStack, client));
    }
}
