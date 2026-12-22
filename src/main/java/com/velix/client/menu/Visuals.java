package com.velix.client.menu;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector4f;

/** Hiệu ứng hình ảnh: Low Fire, Swing Speed, Hit Particles, Fireflies. */
public final class Visuals {
    static final String[] MODULES = {"Low Fire", "Swing Speed", "Hit Particles", "Fireflies",
            "Hand Aura", "Custom Sky", "Custom Fog", "Music HUD",
            "Small Totem", "Small Shield", "No Fog", "Totem Counter", "Block Highlight", "Color Grading"};
    static final String[] COLOR_NAMES = {"Tím", "Xanh ngọc", "Hồng", "Đỏ", "Cam", "Xanh lá", "Xanh đêm", "Trắng"};
    private static final int[] RGB = {0x9B6BFF, 0x3FE0F0, 0xFF77CC, 0xFF4455, 0xFF9933, 0x55FF77, 0x1B2150, 0xF0F0F0};
    static final String[] PARTICLES = {"Chí mạng", "Phép thuật", "Tia sáng", "Trái tim", "Lửa"};
    private static final Random RANDOM = Random.create();
    private static float fireflyBudget;

    private Visuals() {}

    public static boolean lowFire() { return InGameMenu.isOn("Low Fire"); }
    /** Lửa hạ xuống bao nhiêu (0 đến 0.5). */
    public static float fireDrop() { return Hud.num("fire.drop", 30) / 100f; }
    public static float fireAlpha() { return lowFire() ? Hud.num("fire.alpha", 90) / 100f : 0.9f; }

    public static int swingDuration(Object entity, int normal) {
        if (!InGameMenu.isOn("Swing Speed") || entity != MinecraftClient.getInstance().player) return normal;
        return Math.max(1, Math.round(normal / Hud.num("swing.speed", 1.5f)));
    }

    static int rgb(String key, int def) { return RGB[Math.floorMod((int) Hud.num(key, def), RGB.length)]; }

    /** Cỡ khiên và totem khi cầm trên tay. */
    public static float itemSize(ItemStack stack) {
        if (stack.isOf(Items.SHIELD) && InGameMenu.isOn("Small Shield")) return Hud.num("small.shield", 80) / 100f;
        if (stack.isOf(Items.TOTEM_OF_UNDYING) && InGameMenu.isOn("Small Totem")) return Hud.num("small.totem", 60) / 100f;
        return 1f;
    }

    /** No Fog (gồm Clear Water, Clear Lava): đẩy sương (trời, nước, dung nham, tuyết bột) ra rất xa. */
    private static boolean clear(float distance) {
        var p = MinecraftClient.getInstance().player;
        // Giữ nguyên sương của hiệu ứng Mù và Bóng tối để không tạo lợi thế.
        boolean blinded = p != null && (p.hasStatusEffect(StatusEffects.BLINDNESS) || p.hasStatusEffect(StatusEffects.DARKNESS));
        return InGameMenu.isOn("No Fog") && !blinded && distance < 100000;
    }
    public static float farStart(float start) { return clear(start) ? 90000 : start; }
    public static float farEnd(float end) { return clear(end) ? 99000 : end; }

    public static int skyColor(int color) {
        return InGameMenu.isOn("Custom Sky") ? (color & 0xFF000000) | rgb("sky.color", 0) : color;
    }

    /** Không đụng sương của màn hình giao diện (rất xa) hay khi đang ở trong nước, dung nham. */
    private static boolean fogActive() {
        var p = MinecraftClient.getInstance().player;
        return InGameMenu.isOn("Custom Fog") && p != null && !p.isSubmergedInWater() && !p.isInLava();
    }

    public static Vector4f fogColor(Vector4f color) {
        if (!fogActive() || color.w() == 0) return color;
        int c = rgb("fog.color", 0);
        return color.set((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, color.w());
    }

    public static float fogStart(float start) { if (clear(start)) return 90000; return fogActive() && start < 100000 ? Hud.num("fog.distance", 64) * 0.25f : start; }
    public static float fogEnd(float end) { if (clear(end)) return 99000; return fogActive() && end < 100000 ? Hud.num("fog.distance", 64) : end; }

    /** Hạt màu nhỏ bay quanh tay phải, chỉ ở góc nhìn thứ nhất. */
    private static void handAura(MinecraftClient c) {
        if (c.player == null || c.isPaused() || !c.options.getPerspective().isFirstPerson() || !InGameMenu.isOn("Hand Aura")) return;
        var look = c.player.getRotationVec(1f);
        var right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        var at = c.player.getEyePos().add(look.multiply(0.7)).add(right.multiply(0.4)).add(0, -0.3, 0);
        var dust = new DustParticleEffect(rgb("aura.color", 0), Hud.num("aura.size", 30) / 100f);
        for (int i = 0; i < (int) Hud.num("aura.amount", 2); i++)
            c.particleManager.addParticle(dust, at.x + (RANDOM.nextFloat() - 0.5) * 0.25,
                    at.y + (RANDOM.nextFloat() - 0.5) * 0.25, at.z + (RANDOM.nextFloat() - 0.5) * 0.25, 0, 0, 0);
    }

    private static ParticleEffect particle() {
        return switch ((int) Hud.num("hit.type", 0)) {
            case 1 -> ParticleTypes.ENCHANTED_HIT;
            case 2 -> ParticleTypes.END_ROD;
            case 3 -> ParticleTypes.HEART;
            case 4 -> ParticleTypes.FLAME;
            default -> ParticleTypes.CRIT;
        };
    }

    private static void burst(Entity target) {
        MinecraftClient c = MinecraftClient.getInstance();
        for (int i = 0; i < (int) Hud.num("hit.amount", 12); i++) {
            c.particleManager.addParticle(particle(),
                    target.getX() + RANDOM.nextFloat() - 0.5, target.getY() + RANDOM.nextFloat() * target.getHeight(), target.getZ() + RANDOM.nextFloat() - 0.5,
                    (RANDOM.nextFloat() - 0.5) * 0.3, RANDOM.nextFloat() * 0.2, (RANDOM.nextFloat() - 0.5) * 0.3);
        }
    }

    private static void fireflies(MinecraftClient c) {
        if (c.player == null || c.world == null || c.isPaused() || !InGameMenu.isOn("Fireflies")) return;
        float radius = Hud.num("fly.radius", 8);
        fireflyBudget += Hud.num("fly.amount", 10) / 20f; // số con mỗi giây
        for (; fireflyBudget >= 1; fireflyBudget--) {
            c.particleManager.addParticle(ParticleTypes.FIREFLY,
                    c.player.getX() + (RANDOM.nextFloat() * 2 - 1) * radius,
                    c.player.getY() + RANDOM.nextFloat() * 3,
                    c.player.getZ() + (RANDOM.nextFloat() * 2 - 1) * radius, 0, 0, 0);
        }
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Visuals::fireflies);
        ClientTickEvents.END_CLIENT_TICK.register(Visuals::handAura);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && InGameMenu.isOn("Hit Particles") && !player.isSpectator()) burst(entity);
            return ActionResult.PASS;
        });
    }
}
