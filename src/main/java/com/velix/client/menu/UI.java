package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Chữ dùng phông Montserrat thay cho phông Minecraft. */
final class UI {
    private UI() {}
    /** Chọn bản phông đúng với GUI scale để nét chữ không bị răng cưa. */
    static Text t(String s) {
        int k = Math.max(1, Math.min(6, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()));
        return Text.literal(Lang.tr(s)).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("velix", "ui" + k))));
    }
}
