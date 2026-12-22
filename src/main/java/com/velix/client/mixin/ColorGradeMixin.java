package com.velix.client.mixin;

import com.velix.client.menu.ColorGrade;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.memory.ObjectPool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class ColorGradeMixin {
    @Shadow @Final private ObjectPool pool;

    @Inject(method = "renderWorld", at = @At("RETURN"), require = 0)
    private void velix$grade(CallbackInfo ci) { ColorGrade.render(pool); }
}
