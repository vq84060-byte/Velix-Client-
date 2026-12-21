package com.velix.client.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Kéo thả để đổi vị trí, lăn chuột để đổi cỡ từng thành phần. */
class HudEditScreen extends VScreen {
    private String drag;
    private int offX, offY;

    HudEditScreen(Screen parent) { super(parent); }

    private String at(double mx, double my) {
        for (int i = Hud.IDS.length - 1; i >= 0; i--) {
            String id = Hud.IDS[i];
            if (!InGameMenu.isOn(id)) continue;
            int[] b = Hud.bounds(id, width, height, true);
            if (in(mx, my, b[0], b[1], b[2], b[3])) return id;
        }
        return null;
    }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        // Đọc trạng thái nút chuột trực tiếp để kéo thả chạy giống nhau trên mọi bản
        if (drag != null) {
            if (GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS) {
                int[] b = Hud.bounds(drag, width, height, true);
                Hud.move(drag, MathHelper.clamp(mx - offX, 0, Math.max(0, width - b[2])),
                        MathHelper.clamp(my - offY, 0, Math.max(0, height - b[3])), width, height);
            } else {
                drag = null;
                Hud.save();
            }
        }
        String hover = drag != null ? drag : at(mx, my);
        for (String id : Hud.IDS) {
            if (!InGameMenu.isOn(id)) continue;
            int[] b = Hud.bounds(id, width, height, true);
            g.fill(b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, id.equals(hover) ? 0x6022B8CC : 0x30FFFFFF);
            Hud.draw(g, id, true);
        }
        String help = "Kéo để di chuyển, lăn chuột để đổi cỡ";
        int w = textRenderer.getWidth(UI.t(help));
        g.drawText(textRenderer, UI.t(help), (width - w) / 2, height / 2 - 24, 0xFFFFFFFF, true);
        button(g, "Xong", width / 2 - 40, height / 2 - 8, 80, mx, my);
    }

    @Override protected boolean click(double mx, double my, int button) {
        if (button != 0) return false;
        String id = at(mx, my);
        if (id != null) {
            int[] b = Hud.bounds(id, width, height, true);
            drag = id;
            offX = (int) mx - b[0];
            offY = (int) my - b[1];
            return true;
        }
        if (in(mx, my, width / 2 - 40, height / 2 - 8, 80, 18)) { close(); return true; }
        return false;
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        String id = at(mx, my);
        if (id == null || v == 0) return false;
        Hud.set(id + ".scale", MathHelper.clamp(Hud.scale(id) + (v > 0 ? 0.1f : -0.1f), 0.5f, 3f));
        Hud.save();
        return true;
    }
}
