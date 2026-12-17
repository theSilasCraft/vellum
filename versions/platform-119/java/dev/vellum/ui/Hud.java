package dev.vellum.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;

/** Draws the discovery toast over the game for Minecraft 1.19-1.19.2. */
public final class Hud {

    private Hud() {
    }

    public static void render(PoseStack poseStack, float tickDelta) {
        if (!Toast.visible() || poseStack == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.screen != null) {
            return;
        }
        Toast.render(new GuiCanvas(poseStack, client));
    }
}
