package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Trạng thái Freelook (xoay camera quanh người) và Freecam (camera bay tự do). */
public final class Cam {
    private Cam() {}

    public static boolean look, free;
    public static float yaw, pitch;
    public static Vec3d pos = Vec3d.ZERO;
    private static Perspective before;
    private static PlayerEntity owner;
    private static long last;

    public static boolean active() { return look || free; }
    public static boolean throughWalls() { return Hud.num("look.walls", 0) == 1; }
    public static float distance() { return Hud.num("look.distance", 32); }
    public static float speed() { return Hud.num("cam.speed", 10); }

    private static void start() {
        MinecraftClient c = MinecraftClient.getInstance();
        owner = c.player;
        yaw = c.player.getYaw();
        pitch = c.player.getPitch();
        pos = c.player.getEyePos();
        before = c.options.getPerspective();
        c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        last = System.nanoTime();
    }

    static void stop() {
        if (!active()) return;
        MinecraftClient c = MinecraftClient.getInstance();
        look = free = false;
        c.options.setPerspective(before);
        c.chunkCullingEnabled = true;
        Hud.save();
    }

    /** Gọi mỗi tick. */
    static void tick(boolean lookHeld, boolean freePressed, boolean lookOn, boolean freeOn) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || (active() && c.player != owner)) { stop(); return; }
        if (free && (!freeOn || freePressed)) { stop(); return; }
        if (freePressed && freeOn) {
            stop();
            start();
            free = true;
        }
        if (free) return;
        boolean want = lookOn && lookHeld && c.currentScreen == null;
        if (want && !look) { start(); look = true; }
        else if (!want && look) stop();
    }

    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
    }

    public static void scroll(double amount) {
        if (amount == 0) return;
        if (free) Hud.set("cam.speed", MathHelper.clamp(speed() * (amount > 0 ? 1.25f : 0.8f), 1f, 100f));
        else Hud.set("look.distance", MathHelper.clamp(distance() + (amount > 0 ? -2 : 2), 2f, 64f));
        MinecraftClient c = MinecraftClient.getInstance();
        String msg = free ? Lang.tr("Tốc độ: ") + Math.round(speed()) : Lang.tr("Khoảng cách: ") + Math.round(distance());
        c.player.sendMessage(net.minecraft.text.Text.literal(msg), true);
    }

    /** Di chuyển freecam theo thời gian thực, gọi mỗi khung hình. */
    public static void fly() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.currentScreen != null) return;
        var o = c.options;
        double f = axis(o.forwardKey.isPressed(), o.backKey.isPressed());
        double s = axis(o.leftKey.isPressed(), o.rightKey.isPressed());
        double u = axis(o.jumpKey.isPressed(), o.sneakKey.isPressed());
        double rad = Math.toRadians(yaw);
        Vec3d dir = new Vec3d(-Math.sin(rad) * f + Math.cos(rad) * s, u, Math.cos(rad) * f + Math.sin(rad) * s);
        if (dir.lengthSquared() > 0) pos = pos.add(dir.normalize().multiply(speed() * dt));
    }

    private static double axis(boolean plus, boolean minus) { return (plus ? 1 : 0) - (minus ? 1 : 0); }
}
