package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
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

    /** Màu khiên: xanh khi sẵn sàng, đỏ khi bị vô hiệu rồi chuyển dần về xanh theo thời gian hồi. */
    public static int shieldTint(int original) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (!InGameMenu.isOn("Khiên") || c.player == null) return original;
        var stack = c.player.getOffHandStack().isOf(Items.SHIELD) ? c.player.getOffHandStack() : c.player.getMainHandStack();
        float left = c.player.getItemCooldownManager().getCooldownProgress(stack, c.getRenderTickCounter().getTickProgress(false));
        int ready = Visuals.rgb("shield.ready", 5), disabled = Visuals.rgb("shield.disabled", 3);
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = ready >> shift & 255, b = disabled >> shift & 255;
            out |= Math.round(a + (b - a) * left) << shift;
        }
        return out;
    }

    private static final Identifier SATURATION = Identifier.of("velix", "textures/gui/saturation.png");

    /** Viền vàng quanh đùi gà và xem trước khi cầm thức ăn (theo AppleSkin của squeek502, Unlicense). */
    static void saturation(DrawContext g, MinecraftClient c) {
        if (c.interactionManager == null || !c.interactionManager.hasStatusBars()) return;
        int right = g.getScaledWindowWidth() / 2 + 91, y = g.getScaledWindowHeight() - 39;
        var hunger = c.player.getHungerManager();
        int level = hunger.getFoodLevel();
        float sat = hunger.getSaturationLevel();
        outline(g, right, y, sat, 0xFFFFFFFF);

        var food = c.player.getMainHandStack().get(DataComponentTypes.FOOD);
        if (food == null) food = c.player.getOffHandStack().get(DataComponentTypes.FOOD);
        if (food == null || !c.player.canConsume(food.canAlwaysEat())) return;
        // nhấp nháy phần đói và bão hòa sẽ được hồi
        int alpha = (int) (60 + 150 * Math.abs(Math.sin(System.currentTimeMillis() / 400.0)));
        int color = alpha << 24 | 0xFFFFFF;
        int newLevel = Math.min(20, level + food.nutrition());
        for (int i = level / 2; i * 2 < newLevel; i++) {
            String sprite = newLevel - i * 2 >= 2 ? "hud/food_full" : "hud/food_half";
            g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla(sprite), right - i * 8 - 9, y, 9, 9, color);
        }
        outline(g, right, y, Math.min(newLevel, sat + food.saturation()), color);
    }

    private static void outline(DrawContext g, int right, int y, float saturation, int color) {
        for (int i = 0; i < 10; i++) {
            float fill = saturation / 2f - i;
            if (fill <= 0) break;
            int u = fill >= 1 ? 27 : fill > 0.5f ? 18 : fill > 0.25f ? 9 : 0;
            g.drawTexture(RenderPipelines.GUI_TEXTURED, SATURATION, right - i * 8 - 9, y, u, 0, 9, 9, 256, 256, color);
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
            if (InGameMenu.isOn("Totem Counter") && Totems.pops(p) > 0) text += "  -" + Totems.pops(p);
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
