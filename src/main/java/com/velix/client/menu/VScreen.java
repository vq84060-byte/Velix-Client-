package com.velix.client.menu;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Nền chung cho màn hình cài đặt: gom xử lý chuột và vẽ nút. */
abstract class VScreen extends Screen {
    protected final Screen parent;

    VScreen(Screen parent) {
        super(UI.t("Velix"));
        this.parent = parent;
    }

    protected abstract boolean click(double x, double y, int button);

    @Override public boolean mouseClicked(Click e, boolean dbl) { return click(e.x(), e.y(), e.button()); }

    protected static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    protected void button(DrawContext g, String s, int x, int y, int w, int mx, int my) {
        SkinScreen.round(g, x, y, w, 18, in(mx, my, x, y, w, 18) ? 0x70FFFFFF : 0xB0101018);
        g.drawText(textRenderer, UI.t(s), x + (w - textRenderer.getWidth(UI.t(s))) / 2, y + 5, 0xFFFFFFFF, false);
    }

    @Override public void close() {
        Hud.save();
        client.setScreen(parent);
    }

    @Override public boolean shouldPause() { return false; }
}
