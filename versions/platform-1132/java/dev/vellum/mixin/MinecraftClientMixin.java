package dev.vellum.mixin;

import dev.vellum.Vellum;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client tick and shutdown hooks; Minecraft 1.13.2 has no Fabric API on Legacy Fabric. */
@Mixin(targets = "net.minecraft.class_1600")
public abstract class MinecraftClientMixin {

    @Inject(method = "method_2954", at = @At("TAIL"))
    private void vellum$tick(CallbackInfo ci) {
        Vellum.onClientTick();
    }

    @Inject(method = "method_2947", at = @At("HEAD"))
    private void vellum$stop(CallbackInfo ci) {
        Vellum.onShutdown();
    }
}
