package com.velix.client.mixin;

import com.velix.client.menu.Cam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class LookMixin {
    /** Khi freelook/freecam, chuột xoay camera chứ không xoay người. */
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void velix$look(double dx, double dy, CallbackInfo ci) {
        if (Cam.active() && (Object) this == MinecraftClient.getInstance().player) {
            Cam.turn(dx, dy);
            ci.cancel();
        }
    }
}
