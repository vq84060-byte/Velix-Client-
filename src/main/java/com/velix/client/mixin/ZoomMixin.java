package com.velix.client.mixin;

import com.velix.client.menu.Extras;
import com.velix.client.menu.InGameMenu;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    /** Giữ phím zoom thì thu hẹp góc nhìn; đồng thời ghi lại FOV cho nametag. */
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void velix$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        float fov = cir.getReturnValueF();
        if (InGameMenu.zooming()) cir.setReturnValue(fov /= InGameMenu.zoomLevel());
        if (changingFov) Extras.fov = fov;
    }
}
