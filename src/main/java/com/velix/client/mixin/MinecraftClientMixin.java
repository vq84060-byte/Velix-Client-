package com.velix.client.mixin;

import com.velix.client.menu.VelixTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    /** Mọi chỗ mở màn hình chính của Minecraft đều được thay bằng màn hình Velix. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen velix$swapTitle(Screen s) {
        return s != null && s.getClass() == TitleScreen.class && !com.velix.client.VelixState.vanilla ? new VelixTitleScreen() : s;
    }
}
