package dev.ggvisuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ggvisuals.mc.GGVisualsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public class FrameMixin {
    @Inject(method = "flipFrame", at = @At("HEAD"))
    private static void ggvisuals$overlay(CallbackInfo ci) {
        GGVisualsClient.renderFrame();
    }
}
