package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.Identifier;

/** Chỉnh màu thế giới bằng post effect, không ảnh hưởng HUD và menu. */
public final class ColorGrade {
    static final String[] NAMES = {"Rực rỡ", "Ấm", "Lạnh", "Đen trắng"};

    private ColorGrade() {}

    static int preset() { return Math.floorMod((int) Hud.num("grade.preset", 0), NAMES.length); }

    public static void render(ObjectAllocator pool) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.world == null || !InGameMenu.isOn("Color Grading")) return;
        PostEffectProcessor effect = c.getShaderLoader().loadPostEffect(
                Identifier.of("velix", "grade_" + preset()), DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) effect.render(c.getFramebuffer(), pool);
    }
}
