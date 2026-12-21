package com.velix.client.menu;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** ClickGUI Velix (Shift phải) và các thành phần hiện trên màn hình. */
public class InGameMenu extends Screen {
    private static final String[] GROUPS = {"Thông tin", "Trên màn hình", "Tiện ích", "Hiệu năng"};
    private static final String[][] MODS = {
        {"FPS", "RAM", "Tọa độ", "Hướng nhìn", "Ping", "Đồng hồ"},
        {"CPS", "Phím bấm", "Giáp", "Hiệu ứng"},
        {"Zoom (giữ C)"},
        Perf.MODULES};
    private static final Set<String> ON = new HashSet<>();
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static KeyBinding menuKey, zoomKey;
    private TextFieldWidget search;

    private InGameMenu() { super(UI.t("Velix")); }

    private static Path config() { return FabricLoader.getInstance().getConfigDir().resolve("velix-modules.txt"); }

    public static boolean zooming() { return zoomKey != null && zoomKey.isPressed() && ON.contains(MODS[2][0]); }

    public static void register() {
        try { ON.addAll(Files.readAllLines(config())); } catch (IOException ignored) {}
        Lang.load();
        Perf.restore(ON);
        Perf.register();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.velix.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.velix.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) if (client.currentScreen == null) client.setScreen(new InGameMenu());
        });
        HudElementRegistry.addLast(Identifier.of("velix", "info"), (g, tick) -> drawHud(g));
    }

    private static int clicks(Deque<Long> times, boolean pressed) {
        long now = System.currentTimeMillis();
        if (pressed) times.add(now);
        while (!times.isEmpty() && now - times.peek() > 1000) times.poll();
        return times.size();
    }

    private static void label(DrawContext g, String s, int x, int y) {
        var f = MinecraftClient.getInstance().textRenderer;
        SkinScreen.round(g, x, y, f.getWidth(UI.t(s)) + 10, 14, 0x90101018);
        g.drawText(f, UI.t(s), x + 5, y + 3, 0xFFFFFFFF, false);
    }

    private static void key(DrawContext g, String s, int x, int y, int w, boolean down) {
        var f = MinecraftClient.getInstance().textRenderer;
        SkinScreen.round(g, x, y, w, 18, down ? 0xC022B8CC : 0x90101018);
        g.drawText(f, UI.t(s), x + (w - f.getWidth(UI.t(s))) / 2, y + 5, 0xFFFFFFFF, false);
    }

    private static void drawHud(DrawContext g) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden) return;
        boolean l = c.options.attackKey.isPressed(), r = c.options.useKey.isPressed();
        int cpsL = clicks(LEFT, l && !wasLeft), cpsR = clicks(RIGHT, r && !wasRight);
        wasLeft = l;
        wasRight = r;

        List<String> lines = new ArrayList<>();
        if (ON.contains("FPS")) lines.add(c.getCurrentFps() + " FPS");
        if (ON.contains("RAM")) lines.add(Perf.ramShort());
        if (ON.contains("Tọa độ")) lines.add("XYZ " + c.player.getBlockPos().getX() + " " + c.player.getBlockPos().getY() + " " + c.player.getBlockPos().getZ());
        if (ON.contains("Hướng nhìn")) lines.add("Hướng " + c.player.getHorizontalFacing().asString());
        if (ON.contains("Ping") && c.getNetworkHandler() != null) {
            var entry = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
            if (entry != null) lines.add(entry.getLatency() + " ms");
        }
        if (ON.contains("Đồng hồ")) lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (ON.contains("CPS")) lines.add(cpsL + " | " + cpsR + " CPS");
        int y = 6;
        for (String s : lines) { label(g, s, 6, y); y += 16; }

        if (ON.contains("Phím bấm")) {
            var o = c.options;
            key(g, "W", 26, y + 2, 18, o.forwardKey.isPressed());
            key(g, "A", 6, y + 22, 18, o.leftKey.isPressed());
            key(g, "S", 26, y + 22, 18, o.backKey.isPressed());
            key(g, "D", 46, y + 22, 18, o.rightKey.isPressed());
            key(g, "Space", 6, y + 42, 58, o.jumpKey.isPressed());
        }
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
        if (ON.contains("Giáp")) {
            int ay = h / 2;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var stack = c.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                g.drawItem(stack, w - 22, ay);
                if (stack.isDamageable()) {
                    String left = String.valueOf(stack.getMaxDamage() - stack.getDamage());
                    g.drawText(c.textRenderer, UI.t(left), w - 26 - c.textRenderer.getWidth(UI.t(left)), ay + 4, 0xFFFFFFFF, true);
                }
                ay += 18;
            }
        }
        if (ON.contains("Hiệu ứng")) {
            int ey = 56;
            for (var effect : c.player.getStatusEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : sec / 60 + ":" + String.format("%02d", sec % 60);
                String s = effect.getEffectType().value().getName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time;
                label(g, s, w - c.textRenderer.getWidth(UI.t(s)) - 16, ey);
                ey += 16;
            }
        }
    }

    private static final int COLS = 4;
    private int colW() { return Math.min(116, (width - 24) / COLS); }
    private int colX(int i) { return (width - colW() * COLS - 6 * (COLS - 1)) / 2 + i * (colW() + 6); }
    private int top() { return Math.max(34, height / 2 - 90); }
    /** Vị trí hàng nút dưới cùng: nằm dưới cột dài nhất. */
    private int btnY() { return top() + 24 + Arrays.stream(MODS).mapToInt(a -> a.length).max().orElse(0) * 20 + 6; }
    private int btn1X() { return width / 2 - 108; }
    private int btn2X() { return width / 2 + 28; }

    private List<String> shown(int group) {
        String q = search.getText().toLowerCase(Locale.ROOT);
        return Arrays.stream(MODS[group]).filter(m -> m.toLowerCase(Locale.ROOT).contains(q) || Lang.tr(m).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    @Override protected void init() {
        search = new TextFieldWidget(textRenderer, width / 2 - 80, top() - 24, 160, 16, Text.literal("search"));
        addSelectableChild(search);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        int w = colW(), y = top();
        SkinScreen.round(g, width / 2 - 80, y - 24, 160, 16, 0x90101018);
        String q = search.getText();
        g.drawText(textRenderer, UI.t(q.isEmpty() && !search.isFocused() ? "Tìm tính năng..." : q + (search.isFocused() ? "|" : "")), width / 2 - 73, y - 20, 0xFFE0E0EA, false);
        for (int i = 0; i < COLS; i++) {
            int x = colX(i);
            List<String> mods = shown(i);
            SkinScreen.round(g, x, y, w, 24 + mods.size() * 20, 0xB0101018);
            g.drawText(textRenderer, UI.t(GROUPS[i]), x + 8, y + 7, 0xFF3FE0F0, false);
            int ry = y + 22;
            for (String m : mods) {
                boolean on = ON.contains(m), hov = in(mx, my, x + 4, ry, w - 8, 18);
                SkinScreen.round(g, x + 4, ry, w - 8, 18, on ? (hov ? 0xD030CCE0 : 0xB022B8CC) : (hov ? 0x50FFFFFF : 0x20FFFFFF));
                g.drawText(textRenderer, UI.t(m), x + 10, ry + 5, 0xFFFFFFFF, false);
                ry += 20;
            }
        }
        int by = btnY();
        SkinScreen.round(g, btn1X(), by, 130, 18, in(mx, my, btn1X(), by, 130, 18) ? 0x70FFFFFF : 0xB0101018);
        g.drawText(textRenderer, UI.t("Cài đặt Minecraft"), btn1X() + 65 - textRenderer.getWidth(UI.t("Cài đặt Minecraft")) / 2, by + 5, 0xFFFFFFFF, false);
        SkinScreen.round(g, btn2X(), by, 80, 18, in(mx, my, btn2X(), by, 80, 18) ? 0x70FFFFFF : 0xB0101018);
        g.drawText(textRenderer, UI.t("Dọn RAM"), btn2X() + 40 - textRenderer.getWidth(UI.t("Dọn RAM")) / 2, by + 5, 0xFFFFFFFF, false);
        int ly = by + 22, lx = width / 2 - 75;
        SkinScreen.round(g, lx, ly, 150, 18, in(mx, my, lx, ly, 150, 18) ? 0x70FFFFFF : 0xB0101018);
        g.drawText(textRenderer, UI.t(Lang.buttonLabel()), lx + 75 - textRenderer.getWidth(UI.t(Lang.buttonLabel())) / 2, ly + 5, 0xFFFFFFFF, false);
        String ram = Perf.ramLine();
        g.drawText(textRenderer, UI.t(ram), width / 2 - textRenderer.getWidth(UI.t(ram)) / 2, ly + 26, 0xFFC0C0D0, false);
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        double mx = e.x(), my = e.y();
        boolean onSearch = in(mx, my, width / 2 - 80, top() - 24, 160, 16);
        setFocused(onSearch ? search : null);
        if (onSearch) return true;
        for (int i = 0; i < COLS; i++) {
            int ry = top() + 22;
            for (String m : shown(i)) {
                if (in(mx, my, colX(i) + 4, ry, colW() - 8, 18)) {
                    toggle(i, m);
                    return true;
                }
                ry += 20;
            }
        }
        if (in(mx, my, btn1X(), btnY(), 130, 18)) { client.setScreen(new OptionsScreen(this, client.options)); return true; }
        if (in(mx, my, btn2X(), btnY(), 80, 18)) { Perf.cleanMemory(); return true; }
        if (in(mx, my, width / 2 - 75, btnY() + 22, 150, 18)) { Lang.cycle(); return true; }
        return false;
    }

    private static void save() {
        try { Files.write(config(), ON); } catch (IOException ignored) {}
    }

    /** Bật/tắt một mục; nhóm "Hiệu năng" còn áp cài đặt thật vào game. */
    private static void toggle(int group, String m) {
        boolean on = !ON.contains(m);
        if (group == 3 && m.equals(Perf.PRESET)) {
            Perf.applyPreset(on, ON, InGameMenu::save);
            Perf.restore(ON);
            return;
        }
        if (on) ON.add(m); else ON.remove(m);
        if (group == 3) {
            Perf.apply(m, on);
            if (!on) ON.remove(Perf.PRESET); // tắt một mục con thì mục chủ không còn "bật đủ"
            Perf.restore(ON);
        }
        save();
    }

    @Override public boolean keyPressed(KeyInput e) {
        if (!search.isFocused() && menuKey.matchesKey(e)) { close(); return true; }
        return super.keyPressed(e);
    }

    @Override public boolean shouldPause() { return false; }
}
