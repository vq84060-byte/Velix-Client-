package com.velix.client.mixin;

import com.velix.client.menu.InGameMenu;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class NametagMixin {
    /** Bật nametag Velix thì ẩn tên gốc của người chơi để không bị chồng. */
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void velix$hide(LivingEntity e, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (e instanceof PlayerEntity && InGameMenu.nametagsOn()) cir.setReturnValue(false);
    }
}
