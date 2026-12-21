package com.velix.client.mixin;

import com.velix.client.menu.Cam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class ScrollMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void velix$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (Cam.active() && c.currentScreen == null && c.player != null) {
            Cam.scroll(vertical);
            ci.cancel();
        }
    }
}
