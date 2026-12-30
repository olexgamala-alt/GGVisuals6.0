package dev.ggvisuals.mixin;

import dev.ggvisuals.mc.GGVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the player's selected GG Visuals 3D cape. */
@Mixin(AbstractClientPlayer.class)
public class CapeMixin {
    private static final Identifier[] GG_CAPES = {
            Identifier.fromNamespaceAndPath("ggvisuals", "capes/gg_dark"),
            Identifier.fromNamespaceAndPath("ggvisuals", "capes/gg_crimson"),
            Identifier.fromNamespaceAndPath("ggvisuals", "capes/gg_aurora")
    };

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void ggvisuals$cape(CallbackInfoReturnable<PlayerSkin> cir) {
        if ((Object) this != Minecraft.getInstance().player) return;
        int idx = GGVisualsClient.capeIndex();
        if (idx < 0 || idx >= GG_CAPES.length) return;
        PlayerSkin orig = cir.getReturnValue();
        if (orig == null || orig.body() == null) return;
        ClientAsset.Texture capeTex = new ClientAsset.ResourceTexture(GG_CAPES[idx]);
        cir.setReturnValue(new PlayerSkin(orig.body(), capeTex, orig.elytra(), orig.model(), orig.secure()));
    }
}
