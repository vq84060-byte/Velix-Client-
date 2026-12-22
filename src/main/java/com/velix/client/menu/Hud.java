package com.velix.client.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Các thành phần trên màn hình: mỗi mục có vị trí, cỡ, màu riêng (lưu ở config/velix-hud.properties). */
final class Hud {
    private Hud() {}

    static final String[] IDS = {"FPS", "RAM", "Tọa độ", "Hướng nhìn", "Ping", "Đồng hồ", "CPS", "Phím bấm", "Giáp", "Hiệu ứng", "Music HUD", "Totem Counter", "Khiên"};
    static final int[] COLORS = {0xFFFFFFFF, 0xFF3FE0F0, 0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00, 0xFFFF5555, 0xFFFF77CC, 0xFFAA88FF};
    static int cpsL, cpsR;

    private static final Properties P = new Properties();

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("velix-hud.properties"); }

    static void load() {
        try (Reader r = Files.newBufferedReader(file())) { P.load(r); } catch (Exception ignored) {}
    }

    static void save() {
        try (Writer w = Files.newBufferedWriter(file())) { P.store(w, "Velix HUD"); } catch (Exception ignored) {}
    }

    static float num(String key, float def) {
        try { return Float.parseFloat(P.getProperty(key, "")); } catch (NumberFormatException e) { return def; }
    }

    static void set(String key, float v) { P.setProperty(key, String.valueOf(v)); }

    static boolean has(String id) { return Arrays.asList(IDS).contains(id); }
    static float scale(String id) { return num(id + ".scale", 1f); }
    static int color(String id) { return COLORS[Math.floorMod((int) num(id + ".color", 0), COLORS.length)]; }

    static void reset(String id) {
        for (String k : new String[]{".x", ".y", ".scale", ".color", ".horizontal", ".mode"}) P.remove(id + k);
        save();
    }

    /** Lưu vị trí theo tỉ lệ màn hình để đổi cỡ cửa sổ vẫn đúng chỗ. */
    static void move(String id, int x, int y, int sw, int sh) {
        set(id + ".x", (float) x / sw);
        set(id + ".y", (float) y / sh);
    }

    /** Khung {x, y, rộng, cao} trên màn hình. */
    static int[] bounds(String id, int sw, int sh, boolean sample) {
        int[] size = paint(null, id, sample);
        float s = scale(id);
        int w = Math.round(size[0] * s), h = Math.round(size[1] * s);
        float fx = num(id + ".x", -1), fy = num(id + ".y", -1);
        int x, y;
        if (fx >= 0 && fy >= 0) {
            x = Math.round(fx * sw);
            y = Math.round(fy * sh);
        } else if (id.equals("Giáp")) {
            x = sw - w - 4;
            y = sh / 2;
        } else if (id.equals("Hiệu ứng")) {
            x = sw - w - 6;
            y = 56;
        } else if (id.equals("Khiên")) {
            x = 6;
            y = sh - 90;
        } else {
            int i = Arrays.asList(IDS).indexOf(id);
            x = 6;
            y = 6 + Math.min(i, 7) * 16;
        }
        return new int[]{Math.max(0, Math.min(x, sw - w)), Math.max(0, Math.min(y, sh - h)), w, h};
    }

    static void draw(DrawContext g, String id, boolean sample) {
        int[] b = bounds(id, g.getScaledWindowWidth(), g.getScaledWindowHeight(), sample);
        var m = g.getMatrices();
        m.pushMatrix();
        m.translate(b[0], b[1]);
        m.scale(scale(id), scale(id));
        paint(g, id, sample);
        m.popMatrix();
    }

    private static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(UI.t(s)); }

    private static int[] label(DrawContext g, String s, int x, int y, int color) {
        int w = width(s) + 10;
        if (g != null) {
            SkinScreen.round(g, x, y, w, 14, 0x90101018);
            g.drawText(MinecraftClient.getInstance().textRenderer, UI.t(s), x + 5, y + 3, color, false);
        }
        return new int[]{w, 14};
    }

    private static void key(DrawContext g, String s, int x, int y, int w, boolean down, int color) {
        SkinScreen.round(g, x, y, w, 18, down ? 0xC022B8CC : 0x90101018);
        g.drawText(MinecraftClient.getInstance().textRenderer, UI.t(s), x + (w - width(s)) / 2, y + 5, color, false);
    }

    /** Vẽ tại gốc (0,0) nếu g khác null, luôn trả về {rộng, cao}. */
    private static int[] paint(DrawContext g, String id, boolean sample) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null) return new int[]{0, 0};
        int color = color(id);
        var pos = c.player.getBlockPos();
        switch (id) {
            case "FPS": return label(g, c.getCurrentFps() + " FPS", 0, 0, color);
            case "RAM": return label(g, Perf.ramShort(), 0, 0, color);
            case "Tọa độ": return label(g, "XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ(), 0, 0, color);
            case "Hướng nhìn": return label(g, "Hướng " + c.player.getHorizontalFacing().asString(), 0, 0, color);
            case "Đồng hồ": return label(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, color);
            case "CPS": return label(g, cpsL + " | " + cpsR + " CPS", 0, 0, color);
            case "Ping": {
                var net = c.getNetworkHandler();
                var entry = net == null ? null : net.getPlayerListEntry(c.player.getUuid());
                return label(g, (entry == null ? 0 : entry.getLatency()) + " ms", 0, 0, color);
            }
            case "Phím bấm": {
                if (g != null) {
                    var o = c.options;
                    key(g, "W", 20, 0, 18, o.forwardKey.isPressed(), color);
                    key(g, "A", 0, 20, 18, o.leftKey.isPressed(), color);
                    key(g, "S", 20, 20, 18, o.backKey.isPressed(), color);
                    key(g, "D", 40, 20, 18, o.rightKey.isPressed(), color);
                    key(g, "Space", 0, 40, 58, o.jumpKey.isPressed(), color);
                }
                return new int[]{58, 58};
            }
            case "Totem Counter": {
                int[] size = label(g, Totems.line(c), 18, 1, color);
                if (g != null) g.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
                return new int[]{size[0] + 18, 16};
            }
            case "Music HUD": return label(g, Music.line(), 0, 0, color);
            case "Khiên": return label(g, Extras.shield(c), 0, 0, color);
            case "Giáp": return armor(g, c, color, sample);
            case "Hiệu ứng": return effects(g, c, color, sample);
            default: return new int[]{0, 0};
        }
    }

    /** mode: 0 = số + thanh độ bền, 1 = chỉ thanh, 2 = chỉ số. */
    private static int[] armor(DrawContext g, MinecraftClient c, int color, boolean sample) {
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = c.player.getEquippedStack(slot);
            if (!s.isEmpty()) items.add(s);
        }
        if (items.isEmpty() && sample) {
            for (var item : new net.minecraft.item.Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS})
                items.add(new ItemStack(item));
        }
        boolean horizontal = num("Giáp.horizontal", 0) == 1;
        int mode = (int) num("Giáp.mode", 0);
        int i = 0;
        for (ItemStack s : items) {
            int x = horizontal ? i * 26 : (mode == 1 ? 0 : 28);
            int y = horizontal ? 0 : i * 19;
            i++;
            if (g == null) continue;
            g.drawItem(s, horizontal ? x + 5 : x, y);
            if (!s.isDamageable()) continue;
            int left = s.getMaxDamage() - s.getDamage();
            if (mode != 2) {
                float r = (float) left / s.getMaxDamage();
                int bx = horizontal ? x + 6 : x + 1;
                int bar = r > 0.5f ? 0xFF55FF55 : r > 0.2f ? 0xFFFFFF55 : 0xFFFF5555;
                g.fill(bx, y + 16, bx + 14, y + 18, 0xFF000000);
                g.fill(bx, y + 16, bx + Math.max(1, Math.round(14 * r)), y + 17, bar);
            }
            if (mode != 1) {
                String n = String.valueOf(left);
                int tx = horizontal ? x + 13 - width(n) / 2 : x - 3 - width(n);
                g.drawText(c.textRenderer, UI.t(n), tx, horizontal ? y + 20 : y + 4, color, true);
            }
        }
        int n = items.size();
        if (horizontal) return new int[]{n * 26, mode == 1 ? 18 : 30};
        return new int[]{mode == 1 ? 16 : 44, n * 19};
    }

    private static int[] effects(DrawContext g, MinecraftClient c, int color, boolean sample) {
        List<String> lines = new ArrayList<>();
        for (var effect : c.player.getStatusEffects()) {
            if (!effect.shouldShowIcon()) continue;
            int sec = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞" : sec / 60 + ":" + String.format("%02d", sec % 60);
            lines.add(effect.getEffectType().value().getName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time);
        }
        if (lines.isEmpty() && sample) lines.addAll(List.of("Speed 2  1:30", "Strength 1  0:45"));
        boolean horizontal = num("Hiệu ứng.horizontal", 0) == 1;
        int x = 0, y = 0, w = 0, h = 0;
        for (String s : lines) {
            int[] size = label(g, s, x, y, color);
            w = Math.max(w, x + size[0]);
            h = y + 14;
            if (horizontal) x += size[0] + 2;
            else y += 16;
        }
        return new int[]{w, h};
    }
}
