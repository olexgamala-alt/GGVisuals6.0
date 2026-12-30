package dev.ggvisuals.mixin;

import dev.ggvisuals.mc.GGVisualsClient;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stretched resolution via horizontal projection scaling. */
@Mixin(GameRenderer.class)
public class StretchMixin {
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"), cancellable = true, require = 0)
    private void ggvisuals$stretch(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        float sx = GGVisualsClient.stretchFactor();
        if (sx == 1.0f) return;
        Matrix4f m = new Matrix4f(cir.getReturnValue());
        m.scale(sx, 1.0f, 1.0f);
        cir.setReturnValue(m);
    }
}
