package com.velix.client.mixin;

import com.velix.client.menu.Visuals;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class SwingMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void velix$swing(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Visuals.swingDuration(this, cir.getReturnValueI()));
    }
}
