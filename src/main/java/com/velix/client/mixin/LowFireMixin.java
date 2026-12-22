package com.velix.client.mixin;

import com.velix.client.menu.Visuals;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class LowFireMixin {
    @Unique private static MatrixStack velix$lowered;

    @ModifyVariable(method = "renderFireOverlay", at = @At("HEAD"), argsOnly = true, require = 0)
    private static MatrixStack velix$lower(MatrixStack matrices) {
        if (Visuals.lowFire()) {
            matrices.push();
            matrices.translate(0f, -Visuals.fireDrop(), 0f);
            velix$lowered = matrices;
        }
        return matrices;
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"), require = 0)
    private static void velix$restore(CallbackInfo ci) {
        if (velix$lowered != null) {
            velix$lowered.pop();
            velix$lowered = null;
        }
    }

    @ModifyConstant(method = "renderFireOverlay", constant = @Constant(floatValue = 0.9f), require = 0)
    private static float velix$alpha(float alpha) { return Visuals.fireAlpha(); }
}
