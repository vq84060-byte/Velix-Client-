package com.velix.client.mixin;

import com.velix.client.menu.Extras;
import net.minecraft.client.render.item.model.special.ShieldModelRenderer;
import net.minecraft.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Đổi màu khiên trên tay theo trạng thái (ý tưởng từ Shield Status của Walksy, MIT). */
@Mixin(ShieldModelRenderer.class)
public class ShieldMixin {
    @Unique private boolean velix$firstPerson;

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemDisplayContext velix$context(ItemDisplayContext context) {
        velix$firstPerson = context.isFirstPerson();
        return context;
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModelPart(Lnet/minecraft/client/model/ModelPart;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IILnet/minecraft/client/texture/Sprite;ZZILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;I)V"), index = 8, require = 0)
    private int velix$tint(int color) {
        return velix$firstPerson ? Extras.shieldTint(color) : color;
    }
}
