package dev.vellum.mixin;

import dev.vellum.ui.Hud;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the discovery toast after the vanilla HUD on Minecraft 1.14.4. */
@Mixin(Gui.class)
public abstract class InGameHudMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void vellum$render(float tickDelta, CallbackInfo info) {
        Hud.render(tickDelta);
    }
}
