package com.velix.client.menu;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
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
    static final String[] GROUPS = {"Thông tin", "Trên màn hình", "Tiện ích", "Hiệu năng", "Hình ảnh"};
    static final String ZOOM = "Zoom";
    static final String[][] MODS = {
        {"FPS", "RAM", "Tọa độ", "Hướng nhìn", "Ping", "Đồng hồ"},
        {"CPS", "Phím bấm", "Giáp", "Hiệu ứng", "Khiên", "Saturation"},
        {ZOOM, "Freelook", "Freecam", "Bản đồ", "Fullbright", "Nametag", "Totem Optimizer", "Crystal Optimizer", "Anchor Optimizer"},
        Perf.MODULES,
        Visuals.MODULES};
    private static final Set<String> ON = new HashSet<>();
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static KeyBinding menuKey;
    private static final Set<String> HELD = new HashSet<>();
    private TextFieldWidget search;

    private InGameMenu() { super(UI.t("Velix")); }

    private static Path config() { return FabricLoader.getInstance().getConfigDir().resolve("velix-modules.txt"); }

    public static boolean zooming() { return ON.contains(ZOOM) && MinecraftClient.getInstance().currentScreen == null && down(keyOf(ZOOM)); }
    public static boolean nametagsOn() { return ON.contains("Nametag"); }

    static int keyOf(String id) {
        int def = switch (id) {
            case ZOOM -> GLFW.GLFW_KEY_C;
            case "Freelook" -> GLFW.GLFW_KEY_LEFT_ALT;
            case "Freecam" -> GLFW.GLFW_KEY_F6;
            case "Bản đồ" -> GLFW.GLFW_KEY_M;
            default -> 0;
        };
        return (int) Hud.num(id + ".key", def);
    }

    private static boolean down(int code) {
        return code > 0 && GLFW.glfwGetKey(MinecraftClient.getInstance().getWindow().getHandle(), code) == GLFW.GLFW_PRESS;
    }

    private static void tickKeys(MinecraftClient c) {
        boolean cam = false;
        for (int group = 0; group < COLS; group++) {
            for (String id : MODS[group]) {
                if (!down(keyOf(id))) { HELD.remove(id); continue; }
                if (!HELD.add(id) || c.currentScreen != null || c.player == null) continue;
                if (id.equals(ZOOM) || id.equals("Freelook")) continue; // phím giữ
                if (id.equals("Freecam")) cam = true;
                else if (id.equals("Bản đồ")) { if (ON.contains(id)) c.setScreen(new MapScreen(null)); }
                else toggle(group, id);
            }
        }
        Cam.tick(down(keyOf("Freelook")), cam, ON.contains("Freelook"), ON.contains("Freecam"));
        Extras.fullbright(c, ON.contains("Fullbright"));
        WorldMap.tick(c, ON.contains("Bản đồ"));
    }
    public static float zoomLevel() { return Hud.num("zoom.level", 4); }
    static boolean isOn(String m) { return ON.contains(m); }

    public static void register() {
        try { ON.addAll(Files.readAllLines(config())); } catch (IOException ignored) {}
        Lang.load();
        Hud.load();
        Perf.restore(ON);
        Perf.register();
        Visuals.register();
        // chuyển cài đặt từ tên cũ sang tên mới
        if (ON.remove("Small Items")) { ON.add("Small Totem"); ON.add("Small Shield"); }
        if (ON.remove("Clear View")) ON.add("No Fog");
        TotemOptimizer.register();
        Addons.register();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.velix.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        if (ON.remove("Zoom (giữ C)")) ON.add(ZOOM);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tickKeys(client);
            while (menuKey.wasPressed()) if (client.currentScreen == null) client.setScreen(new ClickGui());
        });
        HudElementRegistry.addLast(Identifier.of("velix", "info"), (g, tick) -> drawHud(g));
    }

    static boolean isMenuKey(KeyInput e) { return menuKey.matchesKey(e); }

    private static int clicks(Deque<Long> times, boolean pressed) {
        long now = System.currentTimeMillis();
        if (pressed) times.add(now);
        while (!times.isEmpty() && now - times.peek() > 1000) times.poll();
        return times.size();
    }

    private static void drawHud(DrawContext g) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden) return;
        boolean l = c.options.attackKey.isPressed(), r = c.options.useKey.isPressed();
        Hud.cpsL = clicks(LEFT, l && !wasLeft);
        Hud.cpsR = clicks(RIGHT, r && !wasRight);
        wasLeft = l;
        wasRight = r;
        if (c.currentScreen instanceof HudEditScreen) return;
        if (ON.contains("Nametag")) Extras.nametags(g, c);
        if (ON.contains("Block Highlight")) Addons.highlight(g, c);
        if (ON.contains("Saturation")) Extras.saturation(g, c);
        for (String id : Hud.IDS) if (ON.contains(id)) Hud.draw(g, id, false);
    }

    private static final int COLS = 5;
    // Bố cục cửa sổ: thanh bên + lưới thẻ 2 cột
    private static final int WW = 400, WH = 262, MAIN_X = 112, MAIN_W = 278, CARD_W = 136, CARD_H = 25, GRID_TOP = 44, GRID_BOTTOM = 254;
    private static final int TEXT = 0xFFF4F4F7, SOFT = 0xFFCFCFD6, DIM = 0xFF8E8E9A, MUTED = 0xFF5C5C68;
    private static final String[] OTHER = {"Cài đặt Minecraft", "Chỉnh vị trí", "Dọn RAM", "Ngôn ngữ"};
    private static final Identifier LOGO = Identifier.of("velix", "textures/gui/logo_icon.png");
    private static int category;
    private int scroll;

    private record Card(int group, String name, int x, int y) {}

    private float scale() { return Math.min(width * 0.45f / WW, height * 0.57f / WH); } // chiếm khoảng 45% x 57% màn hình
    private float left() { return (width - WW * scale()) / 2f; }
    private float up() { return (height - WH * scale()) / 2f; }

    private List<Card> cards() {
        String q = search.getText().toLowerCase(Locale.ROOT);
        List<Card> out = new ArrayList<>();
        for (int group = 0; group < COLS; group++) {
            if (q.isEmpty() && group != category) continue;
            for (String m : MODS[group]) {
                if (!m.toLowerCase(Locale.ROOT).contains(q) && !Lang.tr(m).toLowerCase(Locale.ROOT).contains(q)) continue;
                int i = out.size();
                out.add(new Card(group, m, MAIN_X + (i % 2) * (CARD_W + 6), GRID_TOP + (i / 2) * (CARD_H + 5) - scroll));
            }
        }
        return out;
    }

    private int maxScroll() { return Math.max(0, (cards().size() + 1) / 2 * (CARD_H + 5) - 5 - (GRID_BOTTOM - GRID_TOP)); }

    @Override protected void init() {
        search = new TextFieldWidget(textRenderer, 0, 0, 84, 16, Text.literal("search"));
        addSelectableChild(search);
        search.setChangedListener(q -> scroll = 0);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void text(DrawContext g, String s, int x, int y, int color) { g.drawText(textRenderer, UI.t(s), x, y, color, false); }
    private void center(DrawContext g, String s, int cx, int y, int color) { text(g, s, cx - textRenderer.getWidth(UI.t(s)) / 2, y, color); }

    @Override public void render(DrawContext g, int mouseX, int mouseY, float dt) {
        float k = scale();
        int mx = (int) ((mouseX - left()) / k), my = (int) ((mouseY - up()) / k);
        var mat = g.getMatrices();
        mat.pushMatrix();
        mat.translate(left(), up());
        mat.scale(k, k);

        SkinScreen.round(g, -1, -1, WW + 2, WH + 2, 0x30FFFFFF);
        SkinScreen.round(g, 0, 0, WW, WH, 0xF4050505);
        SkinScreen.round(g, 6, 6, 100, WH - 12, 0xFF0D0D0D);

        g.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, 14, 12, 0f, 0f, 20, 20, 20, 20);
        text(g, "VELIX", 40, 13, TEXT);
        text(g, "CLIENT", 40, 23, DIM);

        String q = search.getText();
        SkinScreen.round(g, 14, 40, 84, 16, search.isFocused() ? 0xFF262626 : 0xFF161616);
        String shownQ = q;
        while (textRenderer.getWidth(UI.t(shownQ)) > 70) shownQ = shownQ.substring(1);
        text(g, q.isEmpty() && !search.isFocused() ? pick("Tìm...", "Search...") : shownQ + (search.isFocused() ? "|" : ""), 20, 44, q.isEmpty() ? DIM : TEXT);

        text(g, pick("Tính năng", "Features"), 16, 62, MUTED);
        for (int i = 0; i < COLS; i++) {
            int y = 73 + i * 17;
            boolean sel = q.isEmpty() && i == category;
            nav(g, GROUPS[i], y, sel, in(mx, my, 14, y, 84, 16));
        }
        text(g, pick("Khác", "Other"), 16, 162, MUTED);
        for (int i = 0; i < OTHER.length; i++) {
            int y = 173 + i * 17;
            nav(g, i == 3 ? pick("Tiếng Việt", "English") : OTHER[i], y, false, in(mx, my, 14, y, 84, 16));
        }

        List<Card> cards = cards();
        long on = cards.stream().filter(c -> ON.contains(c.name())).count();
        text(g, q.isEmpty() ? GROUPS[category] : pick("Kết quả tìm kiếm", "Search results"), MAIN_X + 2, 12, TEXT);
        String sub = q.isEmpty() && category == 3 ? Perf.ramLine() : on + "/" + cards.size() + " " + pick("đang bật", "enabled");
        text(g, sub, MAIN_X + 2, 26, DIM);

        g.enableScissor(MAIN_X, GRID_TOP, MAIN_X + MAIN_W, GRID_BOTTOM);
        for (Card c : cards) card(g, c, mx, my);
        g.disableScissor();

        if (maxScroll() > 0) {
            int view = GRID_BOTTOM - GRID_TOP, bar = view * view / (view + maxScroll());
            g.fill(WW - 6, GRID_TOP + (view - bar) * scroll / maxScroll(), WW - 4, GRID_TOP + (view - bar) * scroll / maxScroll() + bar, 0x60FFFFFF);
        }
        mat.popMatrix();
    }

    private void nav(DrawContext g, String label, int y, boolean sel, boolean hov) {
        if (sel || hov) SkinScreen.round(g, 14, y, 84, 16, sel ? 0x24FFFFFF : 0x10FFFFFF);
        if (sel) g.fill(14, y + 4, 16, y + 12, 0xFFFFFFFF);
        text(g, label, 21, y + 4, sel ? TEXT : hov ? SOFT : DIM);
    }

    private void card(DrawContext g, Card c, int mx, int my) {
        boolean on = ON.contains(c.name());
        boolean hov = my >= GRID_TOP && my < GRID_BOTTOM && in(mx, my, c.x(), c.y(), CARD_W, CARD_H);
        SkinScreen.round(g, c.x(), c.y(), CARD_W, CARD_H, on ? (hov ? 0xFF262626 : 0xFF1C1C1E) : (hov ? 0xFF161616 : 0xFF0D0D0D));
        if (on) g.fill(c.x(), c.y() + 7, c.x() + 2, c.y() + 18, 0xFFFFFFFF);
        text(g, c.name(), c.x() + 9, c.y() + 4, on ? TEXT : SOFT);
        text(g, on ? pick("Đang bật", "On") : pick("Đang tắt", "Off"), c.x() + 9, c.y() + 14, on ? SOFT : MUTED);
        // nút "+" mở cài đặt
        int px = c.x() + CARD_W - 42;
        SkinScreen.round(g, px, c.y() + 7, 11, 11, in(mx, my, px, c.y() + 7, 11, 11) ? 0xFF3A3A40 : 0xFF262626);
        g.fill(px + 3, c.y() + 12, px + 8, c.y() + 13, TEXT);
        g.fill(px + 5, c.y() + 10, px + 6, c.y() + 15, TEXT);
        // công tắc
        int sx = c.x() + CARD_W - 25;
        SkinScreen.round(g, sx, c.y() + 8, 18, 10, on ? 0xFFF4F4F7 : 0xFF2C2C30);
        SkinScreen.round(g, on ? sx + 9 : sx + 1, c.y() + 9, 8, 8, on ? 0xFF0A0A0A : DIM);
    }

    private static String pick(String vi, String en) { return Lang.tr("Cài đặt Minecraft").equals("Cài đặt Minecraft") ? vi : en; }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        double mx = (e.x() - left()) / scale(), my = (e.y() - up()) / scale();
        boolean onSearch = in(mx, my, 14, 40, 84, 16);
        setFocused(onSearch ? search : null);
        if (onSearch) return true;
        for (int i = 0; i < COLS; i++) {
            if (in(mx, my, 14, 73 + i * 17, 84, 16)) { category = i; scroll = 0; search.setText(""); return true; }
        }
        for (int i = 0; i < OTHER.length; i++) {
            if (!in(mx, my, 14, 173 + i * 17, 84, 16)) continue;
            switch (i) {
                case 0 -> client.setScreen(new OptionsScreen(this, client.options));
                case 1 -> client.setScreen(new HudEditScreen(this));
                case 2 -> Perf.cleanMemory();
                default -> Lang.cycle();
            }
            return true;
        }
        if (my < GRID_TOP || my >= GRID_BOTTOM) return false;
        for (Card c : cards()) {
            if (!in(mx, my, c.x(), c.y(), CARD_W, CARD_H)) continue;
            boolean plus = in(mx, my, c.x() + CARD_W - 42, c.y() + 7, 11, 11);
            if (e.button() == 1 || (e.button() == 0 && plus)) client.setScreen(new SettingsScreen(this, c.group(), c.name()));
            else if (e.button() == 0) toggle(c.group(), c.name());
            return true;
        }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 15)));
        return true;
    }

    private static void save() {
        try { Files.write(config(), ON); } catch (IOException ignored) {}
    }

    /** Bật/tắt một mục; nhóm "Hiệu năng" còn áp cài đặt thật vào game. */
    static void toggle(int group, String m) {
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
