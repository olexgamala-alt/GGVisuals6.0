package dev.ggvisuals.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface CameraAccessor {
    @Accessor("position")
    Vec3 ggvisuals$position();

    @Accessor("xRot")
    float ggvisuals$xRot();

    @Accessor("yRot")
    float ggvisuals$yRot();
}
