package com.velix.client.mixin;

import com.velix.client.menu.Visuals;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class SmallItemsMixin {
    @Unique private ItemStack velix$stack;
    @Unique private MatrixStack velix$scaled;

    @ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemStack velix$remember(ItemStack stack) {
        velix$stack = stack;
        return stack;
    }

    @ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, require = 0)
    private MatrixStack velix$shrink(MatrixStack matrices) {
        float size = velix$stack == null ? 1f : Visuals.itemSize(velix$stack);
        if (size != 1f) {
            matrices.push();
            matrices.scale(size, size, size);
            velix$scaled = matrices;
        }
        velix$stack = null;
        return matrices;
    }

    @Inject(method = "renderItem", at = @At("RETURN"), require = 0)
    private void velix$restore(CallbackInfo ci) {
        if (velix$scaled != null) {
            velix$scaled.pop();
            velix$scaled = null;
        }
    }
}
