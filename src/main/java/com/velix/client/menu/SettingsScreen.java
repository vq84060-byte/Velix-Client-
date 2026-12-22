package com.velix.client.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Cài đặt riêng của một tính năng (mở bằng chuột trái). */
class SettingsScreen extends VScreen {
    private final int group;
    private final String id;

    /** minus == null: nút bấm một chiều; ngược lại là hàng có nút - và +. */
    private record Row(Supplier<String> text, Runnable minus, Runnable action) {}
    private final List<Row> rows = new ArrayList<>();

    private boolean waiting;

    SettingsScreen(Screen parent, int group, String id) {
        super(parent);
        this.group = group;
        this.id = id;
        rows.add(new Row(() -> InGameMenu.isOn(id) ? "Trạng thái: Bật" : "Trạng thái: Tắt", null, () -> InGameMenu.toggle(group, id)));
        rows.add(new Row(this::keyText, null, () -> waiting = true));
        if (id.equals("Bản đồ")) rows.add(new Row(() -> "Mở bản đồ", null, () -> client.setScreen(new MapScreen(this))));
        if (id.equals("Nametag")) {
            step("Tầm nhìn: ", "tag.range", 64, 8, 8, 128, "%.0f");
            flag("Máu", "tag.health");
            flag("Ping", "tag.ping");
            flag("Giáp", "tag.armor");
        }
        if (id.equals("Low Fire")) {
            step("Hạ thấp: ", "fire.drop", 30, 5, 0, 50, "%.0f%%");
            step("Độ đậm: ", "fire.alpha", 90, 10, 10, 100, "%.0f%%");
        }
        if (id.equals("Swing Speed")) step("Tốc độ: ", "swing.speed", 1.5f, 0.25f, 0.5f, 3f, "%.2fx");
        if (id.equals("Hit Particles")) {
            rows.add(new Row(() -> Lang.tr("Kiểu: ") + Lang.tr(Visuals.PARTICLES[(int) Hud.num("hit.type", 0)]), null,
                    () -> Hud.set("hit.type", ((int) Hud.num("hit.type", 0) + 1) % Visuals.PARTICLES.length)));
            step("Số hạt: ", "hit.amount", 12, 2, 2, 40, "%.0f");
        }
        if (id.equals("Fireflies")) {
            step("Số lượng: ", "fly.amount", 10, 2, 2, 40, "%.0f");
            step("Bán kính: ", "fly.radius", 8, 1, 3, 20, "%.0f");
        }
        if (id.equals("Hand Aura")) {
            color("aura.color");
            step("Cỡ hạt: ", "aura.size", 30, 5, 10, 80, "%.0f");
            step("Số hạt: ", "aura.amount", 2, 1, 1, 8, "%.0f");
        }
        if (id.equals("Block Highlight")) color("block.color");
        if (id.equals("Color Grading"))
            rows.add(new Row(() -> Lang.tr("Kiểu: ") + Lang.tr(ColorGrade.NAMES[ColorGrade.preset()]), null,
                    () -> Hud.set("grade.preset", (ColorGrade.preset() + 1) % ColorGrade.NAMES.length)));
        if (id.equals("Custom Sky")) color("sky.color");
        if (id.equals("Custom Fog")) {
            color("fog.color");
            step("Tầm sương: ", "fog.distance", 64, 8, 16, 256, "%.0f");
        }
        if (id.equals("Small Totem")) step("Cỡ totem: ", "small.totem", 60, 10, 20, 100, "%.0f%%");
        if (id.equals("Small Shield")) step("Cỡ khiên: ", "small.shield", 80, 10, 20, 100, "%.0f%%");
        if (id.equals("Khiên")) {
            color("shield.ready", 5, "Sẵn sàng: ");
            color("shield.disabled", 3, "Bị vô hiệu: ");
        }
        if (Hud.has(id)) {
            step("Cỡ: ", id + ".scale", 1f, 0.1f, 0.5f, 3f, "%.1fx");
            rows.add(new Row(() -> "Đổi màu chữ", null, () -> Hud.set(id + ".color", ((int) Hud.num(id + ".color", 0) + 1) % Hud.COLORS.length)));
            if (id.equals("Giáp") || id.equals("Hiệu ứng"))
                rows.add(new Row(() -> Hud.num(id + ".horizontal", 0) == 1 ? "Bố cục: Ngang" : "Bố cục: Dọc", null,
                        () -> Hud.set(id + ".horizontal", 1 - Hud.num(id + ".horizontal", 0))));
            if (id.equals("Giáp")) {
                String[] modes = {"Độ bền: Số + thanh", "Độ bền: Chỉ thanh", "Độ bền: Chỉ số"};
                rows.add(new Row(() -> modes[(int) Hud.num("Giáp.mode", 0)], null, () -> Hud.set("Giáp.mode", ((int) Hud.num("Giáp.mode", 0) + 1) % 3)));
            }
            rows.add(new Row(() -> "Chỉnh vị trí", null, () -> client.setScreen(new HudEditScreen(this))));
            rows.add(new Row(() -> "Đặt lại mặc định", null, () -> Hud.reset(id)));
        } else if (id.equals("Freelook")) {
            step("Khoảng cách: ", "look.distance", 32, 2, 2, 64, "%.0f");
            rows.add(new Row(() -> Cam.throughWalls() ? "Xuyên tường: Bật" : "Xuyên tường: Tắt", null,
                    () -> Hud.set("look.walls", 1 - Hud.num("look.walls", 0))));
        } else if (id.equals("Freecam")) {
            step("Tốc độ: ", "cam.speed", 10, 2, 1, 100, "%.0f");
        } else if (id.equals(InGameMenu.ZOOM)) {
            step("Độ phóng: ", "zoom.level", 4, 1, 2, 10, "%.0fx");
        }
    }

    private void color(String key) { color(key, 0, "Màu: "); }

    private void color(String key, int def, String label) {
        rows.add(new Row(() -> Lang.tr(label) + Lang.tr(Visuals.COLOR_NAMES[Math.floorMod((int) Hud.num(key, def), Visuals.COLOR_NAMES.length)]), null,
                () -> Hud.set(key, ((int) Hud.num(key, def) + 1) % Visuals.COLOR_NAMES.length)));
    }

    private void flag(String name, String key) {
        rows.add(new Row(() -> Lang.tr(name) + ": " + Lang.tr(Hud.num(key, 1) == 1 ? "Bật" : "Tắt"), null,
                () -> Hud.set(key, 1 - Hud.num(key, 1))));
    }

    private String keyText() {
        if (waiting) return "Nhấn phím... (Esc: xóa)";
        int code = InGameMenu.keyOf(id);
        String name = code <= 0 ? Lang.tr("Chưa gắn")
                : net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
        return Lang.tr("Phím: ") + name;
    }

    /** Đọc phím trực tiếp từ GLFW để chạy giống nhau trên mọi bản. */
    private void capture() {
        long window = client.getWindow().getHandle();
        for (int code = GLFW.GLFW_KEY_SPACE; code <= GLFW.GLFW_KEY_LAST; code++) {
            if (GLFW.glfwGetKey(window, code) != GLFW.GLFW_PRESS) continue;
            Hud.set(id + ".key", code == GLFW.GLFW_KEY_ESCAPE ? 0 : code);
            Hud.save();
            waiting = false;
            return;
        }
    }

    @Override public boolean shouldCloseOnEsc() { return !waiting; }

    private void step(String name, String key, float def, float step, float min, float max, String format) {
        rows.add(new Row(() -> Lang.tr(name) + String.format(format, Hud.num(key, def)),
                () -> Hud.set(key, MathHelper.clamp(Hud.num(key, def) - step, min, max)),
                () -> Hud.set(key, MathHelper.clamp(Hud.num(key, def) + step, min, max))));
    }

    private int left() { return width / 2 - 90; }
    private int top() { return Math.max(30, height / 2 - (rows.size() + 1) * 11); }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (waiting) capture();
        int x = left(), y = top();
        SkinScreen.round(g, x - 8, y - 22, 196, rows.size() * 22 + 50, 0xD0101018);
        g.drawText(textRenderer, UI.t(id), x, y - 14, 0xFF3FE0F0, false);
        for (Row r : rows) {
            if (r.minus() == null) button(g, r.text().get(), x, y, 180, mx, my);
            else {
                button(g, "-", x, y, 24, mx, my);
                button(g, r.text().get(), x + 28, y, 124, -1, -1);
                button(g, "+", x + 156, y, 24, mx, my);
            }
            y += 22;
        }
        button(g, "Quay lại", x, y, 180, mx, my);
    }

    @Override protected boolean click(double mx, double my, int button) {
        int x = left(), y = top();
        for (Row r : rows) {
            boolean hit = r.minus() == null && in(mx, my, x, y, 180, 18) || r.minus() != null && in(mx, my, x + 156, y, 24, 18);
            if (hit) { r.action().run(); Hud.save(); return true; }
            if (r.minus() != null && in(mx, my, x, y, 24, 18)) { r.minus().run(); Hud.save(); return true; }
            y += 22;
        }
        if (in(mx, my, x, y, 180, 18)) { close(); return true; }
        return false;
    }
}
