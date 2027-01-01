package dev.ggvisuals.mixin;

import dev.ggvisuals.mc.GGVisualsClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Smooth hold-to-zoom FOV scaling. */
@Mixin(GameRenderer.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void ggvisuals$zoom(Camera camera, float partialTick, boolean useSetting,
                                CallbackInfoReturnable<Float> cir) {
        if (!useSetting) return;
        float mult = GGVisualsClient.zoomMultiplier();
        if (mult < 0.999f) {
            cir.setReturnValue(cir.getReturnValue() * mult);
        }
    }
}
