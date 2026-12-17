package dev.vellum.mixin;

import dev.vellum.ui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the discovery toast at the end of the HUD pass. */
@Mixin(targets = "net.minecraft.class_371")
public abstract class InGameHudMixin {

    @Inject(method = "method_9420", at = @At("TAIL"))
    private void vellum$render(float tickDelta, CallbackInfo ci) {
        Hud.render();
    }
}
