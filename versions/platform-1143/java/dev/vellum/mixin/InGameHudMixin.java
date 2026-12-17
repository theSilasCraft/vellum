package dev.vellum.mixin;

import dev.vellum.ui.Hud;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws Vellum's discovery receipt after the vanilla HUD on Minecraft 1.14.3. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void vellum$renderToast(float tickDelta, CallbackInfo info) {
        Hud.render(tickDelta);
    }
}
