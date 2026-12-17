package dev.vellum.mixin;

import dev.vellum.Vellum;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Legacy Fabric API 1.13.5 has no client tick or client stopping event, so hook them here. */
@Mixin(targets = "net.minecraft.class_1600")
public abstract class MinecraftClientMixin {

    @Inject(method = "method_2954", at = @At("TAIL"))
    private void vellum$tick(CallbackInfo ci) {
        Vellum.onClientTick((MinecraftClient) (Object) this);
    }

    @Inject(method = "method_2947", at = @At("HEAD"))
    private void vellum$stop(CallbackInfo ci) {
        Vellum.onClientStopping();
    }
}
