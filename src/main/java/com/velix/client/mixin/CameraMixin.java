package com.velix.client.mixin;

import com.velix.client.menu.Cam;
import com.velix.client.menu.Extras;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Vec3d pos;
    @Shadow private float yaw;
    @Shadow private float pitch;
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void moveBy(float f, float g, float h);
    @Shadow protected abstract float clipToSpace(float f);

    @Inject(method = "update", at = @At("TAIL"), order = 1100)
    private void velix$record(CallbackInfo ci) {
        Extras.camPos = pos;
        Extras.camYaw = yaw;
        Extras.camPitch = pitch;
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void velix$camera(CallbackInfo ci) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (!Cam.active() || c.player == null) return;
        setRotation(Cam.yaw, Cam.pitch);
        if (Cam.free) {
            Cam.fly();
            setPos(Cam.pos.x, Cam.pos.y, Cam.pos.z);
            c.chunkCullingEnabled = false;
        } else {
            var eye = c.player.getCameraPosVec(c.getRenderTickCounter().getTickProgress(false));
            setPos(eye.x, eye.y, eye.z);
            float d = Cam.distance();
            moveBy(-(Cam.throughWalls() ? d : clipToSpace(d)), 0f, 0f);
            c.chunkCullingEnabled = !Cam.throughWalls();
        }
    }
}
