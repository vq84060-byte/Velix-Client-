package com.velix.client.mixin;

import com.velix.client.menu.Visuals;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.nio.ByteBuffer;

@Mixin(FogRenderer.class)
public class FogMixin {
    private static final String TARGET = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

    @ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, require = 0)
    private static Vector4f velix$color(Vector4f color) { return Visuals.fogColor(color); }

    @ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static float velix$start(float start) { return Visuals.fogStart(start); }

    @ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private static float velix$end(float end) { return Visuals.fogEnd(end); }

    @ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private static float velix$renderStart(float start) { return Visuals.farStart(start); }

    @ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, ordinal = 3, require = 0)
    private static float velix$renderEnd(float end) { return Visuals.farEnd(end); }
}
