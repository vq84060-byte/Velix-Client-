package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

/** Nametag, saturation, khiên và fullbright. */
public final class Extras {
    private Extras() {}

    /** Camera của khung hình gần nhất (mixin ghi vào), dùng để chiếu nametag lên màn hình. */
    public static Vec3d camPos = Vec3d.ZERO;
    public static float camYaw, camPitch, fov = 70;
    private static boolean gaveNightVision;

    static void fullbright(MinecraftClient c, boolean on) {
        if (c.player == null) { gaveNightVision = false; return; }
        var current = c.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (on && current == null) {
            c.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
            gaveNightVision = true;
        } else if (!on && gaveNightVision) {
            // chỉ gỡ hiệu ứng do Velix thêm, không đụng thuốc thật
            if (current != null && !current.shouldShowIcon()) c.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveNightVision = false;
        }
    }

    static String shield(MinecraftClient c) {
        var p = c.player;
        var stack = p.getOffHandStack().isOf(Items.SHIELD) ? p.getOffHandStack() : p.getMainHandStack();
        if (!stack.isOf(Items.SHIELD)) return "Khiên: Không cầm";
        if (p.getItemCooldownManager().isCoolingDown(stack)) return "Khiên: Bị vô hiệu";
        return p.isBlocking() ? "Khiên: Đang đỡ" : "Khiên: Sẵn sàng";
    }

    static void saturation(DrawContext g, MinecraftClient c) {
        if (c.interactionManager == null || !c.interactionManager.hasStatusBars()) return;
        int right = g.getScaledWindowWidth() / 2 + 91, y = g.getScaledWindowHeight() - 39;
        float sat = c.player.getHungerManager().getSaturationLevel();
        // mỗi ô đùi gà = 2 điểm; vạch vàng dài theo phần no bão hòa
        for (int i = 0; i < 10 && sat > i * 2; i++) {
            int w = Math.round(9 * Math.min(1f, (sat - i * 2) / 2f));
            int x = right - i * 8 - 9;
            g.fill(x + 9 - w, y + 8, x + 9, y + 10, 0xFFFFD700);
        }
        var food = c.player.getMainHandStack().get(DataComponentTypes.FOOD);
        if (food == null) food = c.player.getOffHandStack().get(DataComponentTypes.FOOD);
        if (food != null) {
            String s = "+" + food.nutrition() + " (+" + String.format("%.1f", food.saturation()) + ")";
            g.drawText(c.textRenderer, UI.t(s), right - c.textRenderer.getWidth(UI.t(s)), y - 22, 0xFFFFD700, true);
        }
    }

    static void nametags(DrawContext g, MinecraftClient c) {
        float tick = c.getRenderTickCounter().getTickProgress(false);
        double range = Hud.num("tag.range", 64);
        double yaw = Math.toRadians(camYaw), pitch = Math.toRadians(camPitch);
        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
        double focal = h / 2.0 / Math.tan(Math.toRadians(fov) / 2);
        for (PlayerEntity p : c.world.getPlayers()) {
            // không hiện qua tường, không hiện người tàng hình hoặc đang ngồi
            if (p == c.player || p.isInvisible() || p.isSneaking() || c.player.distanceTo(p) > range || !c.player.canSee(p)) continue;
            Vec3d d = p.getLerpedPos(tick).add(0, p.getHeight() + 0.45, 0).subtract(camPos);
            double depth = d.dotProduct(forward);
            if (depth < 0.1) continue;
            int x = (int) (w / 2.0 + d.dotProduct(right) / depth * focal);
            int y = (int) (h / 2.0 - d.dotProduct(up) / depth * focal);

            String text = p.getDisplayName().getString();
            if (Hud.num("tag.health", 1) == 1) text += "  ❤ " + Math.round(p.getHealth() + p.getAbsorptionAmount());
            if (Hud.num("tag.ping", 1) == 1 && c.getNetworkHandler() != null) {
                var entry = c.getNetworkHandler().getPlayerListEntry(p.getUuid());
                if (entry != null) text += "  " + entry.getLatency() + "ms";
            }
            if (p.isBlocking()) text += "  [Khiên]";
            int tw = c.textRenderer.getWidth(text);
            g.fill(x - tw / 2 - 3, y - 11, x + tw / 2 + 3, y + 1, 0x90000000);
            g.drawText(c.textRenderer, text, x - tw / 2, y - 9, 0xFFFFFFFF, true);
            if (Hud.num("tag.armor", 1) == 1) {
                int ix = x - 48;
                for (var slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
                    var item = p.getEquippedStack(slot);
                    if (!item.isEmpty()) g.drawItem(item, ix, y - 29);
                    ix += 16;
                }
            }
        }
    }
}
