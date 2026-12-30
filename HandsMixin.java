package dev.ggvisuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ggvisuals.mc.GGVisualsClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Per-hand position, pivot-centered scale, and custom swing animations. */
@Mixin(ItemInHandRenderer.class)
public class HandsMixin {
    private boolean ggvisuals$shouldApply(InteractionHand hand) {
        var app = GGVisualsClient.app;
        if (app == null || !app.on("hands")) return false;
        int mode = app.choice("hands", "hand"); // 0 = Both, 1 = Right (main), 2 = Left (offhand)
        if (mode == 1) return hand == InteractionHand.MAIN_HAND;
        if (mode == 2) return hand == InteractionHand.OFF_HAND;
        return true;
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void ggvisuals$beforeArm(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                     float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose,
                                     SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (!ggvisuals$shouldApply(hand)) return;
        var app = GGVisualsClient.app;
        pose.pushPose();
        float side = hand == InteractionHand.OFF_HAND ? -1f : 1f;
        float x = app.value("hands", "x") / 200f;
        float y = app.value("hands", "y") / 200f;
        float k = app.value("hands", "scale") / 100f;
        float px = side * 0.56f;
        float py = -0.52f;
        float pz = -0.72f;
        pose.translate(x * side + px, y + py, pz);

        // Custom swing animations (purely visual)
        int swing = app.choice("hands", "swing");
        if (swing > 0 && swingProgress > 0.001f) {
            float s = (float) Math.sin(Math.sqrt(swingProgress) * Math.PI);
            switch (swing) {
                case 1 -> { // Smooth
                    pose.mulPose(Axis.YP.rotationDegrees(side * -18f * s));
                    pose.mulPose(Axis.XP.rotationDegrees(-28f * s));
                    pose.translate(0f, 0.05f * s, -0.06f * s);
                }
                case 2 -> { // Slide
                    pose.translate(side * -0.18f * s, 0.04f * s, -0.12f * s);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 25f * s));
                }
                case 3 -> { // Spin
                    pose.mulPose(Axis.XP.rotationDegrees(-360f * swingProgress));
                    pose.translate(0f, 0.06f * s, 0f);
                }
                case 4 -> { // Punch
                    pose.translate(0f, 0.03f * s, -0.22f * s);
                    pose.mulPose(Axis.XP.rotationDegrees(-18f * s));
                }
                case 5 -> { // Tilt
                    pose.mulPose(Axis.YP.rotationDegrees(side * 38f * s));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * -42f * s));
                    pose.mulPose(Axis.XP.rotationDegrees(-35f * s));
                }
                default -> { }
            }
        }

        pose.scale(k, k, k);
        pose.translate(-px, -py, -pz);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void ggvisuals$afterArm(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                    float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose,
                                    SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (!ggvisuals$shouldApply(hand)) return;
        pose.popPose();
    }
}
