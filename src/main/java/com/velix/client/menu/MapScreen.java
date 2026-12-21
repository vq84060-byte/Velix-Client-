package com.velix.client.menu;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Bản đồ toàn màn hình: kéo để di chuyển, lăn chuột để phóng to/thu nhỏ. */
class MapScreen extends VScreen {
    private double cx, cz, lastX, lastY;
    private float zoom = 2;
    private boolean dragging, centered;

    MapScreen(Screen parent) { super(parent); }

    private void center() {
        cx = client.player.getX();
        cz = client.player.getZ();
    }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (client.player == null) return;
        if (!centered) { center(); centered = true; }
        if (dragging) {
            dragging = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            cx -= (mx - lastX) / zoom;
            cz -= (my - lastY) / zoom;
            lastX = mx;
            lastY = my;
        }
        g.fill(0, 0, width, height, 0xF0101018);
        var m = g.getMatrices();
        for (var r : WorldMap.REGIONS.values()) {
            double sx = width / 2.0 + (r.x * 256 - cx) * zoom, sy = height / 2.0 + (r.z * 256 - cz) * zoom;
            if (sx > width || sy > height || sx + 256 * zoom < 0 || sy + 256 * zoom < 0) continue;
            m.pushMatrix();
            m.translate((float) sx, (float) sy);
            m.scale(zoom, zoom);
            g.drawTexture(RenderPipelines.GUI_TEXTURED, WorldMap.texture(r), 0, 0, 0f, 0f, 256, 256, 256, 256, 256, 256);
            m.popMatrix();
        }
        int px = (int) (width / 2.0 + (client.player.getX() - cx) * zoom), py = (int) (height / 2.0 + (client.player.getZ() - cz) * zoom);
        double yaw = Math.toRadians(client.player.getYaw());
        g.fill(px - 3, py - 3, px + 3, py + 3, 0xFFFF3333);
        for (int i = 4; i <= 9; i++) {
            int ax = px - (int) Math.round(Math.sin(yaw) * i), ay = py + (int) Math.round(Math.cos(yaw) * i);
            g.fill(ax - 1, ay - 1, ax + 1, ay + 1, 0xFFFFFFFF);
        }
        String pos = "X " + MathHelper.floor(cx + (mx - width / 2.0) / zoom) + "  Z " + MathHelper.floor(cz + (my - height / 2.0) / zoom);
        g.drawText(textRenderer, UI.t(pos), 8, 8, 0xFFFFFFFF, true);
        button(g, "Về vị trí tôi", width / 2 - 104, height - 24, 100, mx, my);
        button(g, "Đóng", width / 2 + 4, height - 24, 100, mx, my);
    }

    @Override protected boolean click(double mx, double my, int button) {
        if (button != 0) return false;
        if (in(mx, my, width / 2 - 104, height - 24, 100, 18)) center();
        else if (in(mx, my, width / 2 + 4, height - 24, 100, 18)) close();
        else { dragging = true; lastX = (int) mx; lastY = (int) my; }
        return true;
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        zoom = MathHelper.clamp(zoom * (v > 0 ? 1.25f : 0.8f), 0.25f, 8f);
        return true;
    }
}
