package dev.vellum.mixin;

import dev.vellum.ui.BookScreen;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fixed V key to open the guide; 1.13.2 has no Fabric keybinding API without Fabric API. */
@Mixin(targets = "net.minecraft.class_4110")
public abstract class KeyboardMixin {

    @Inject(method = "method_18182", at = @At("HEAD"), cancellable = true)
    private void vellum$openBook(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS || key != GLFW.GLFW_KEY_V) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.currentScreen != null || client.player == null) {
            return;
        }
        client.setScreen(new BookScreen());
        ci.cancel();
    }
}
