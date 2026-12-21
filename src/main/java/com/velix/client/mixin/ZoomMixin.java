package com.velix.client.mixin;

import com.velix.client.menu.InGameMenu;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    /** Giữ phím zoom thì thu hẹp góc nhìn còn 1/4. */
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void velix$zoom(CallbackInfoReturnable<Float> cir) {
        if (InGameMenu.zooming()) cir.setReturnValue(cir.getReturnValueF() / InGameMenu.zoomLevel());
    }
}
