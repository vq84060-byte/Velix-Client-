package com.velix.client.mixin;

import com.velix.client.menu.Cam;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class FreecamInputMixin extends Input {
    /** Đang freecam thì nhân vật đứng yên. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void velix$still(CallbackInfo ci) {
        if (Cam.free) {
            playerInput = PlayerInput.DEFAULT;
            movementVector = Vec2f.ZERO;
        }
    }
}
