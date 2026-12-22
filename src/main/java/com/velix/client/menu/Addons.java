package com.velix.client.menu;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Crystal Optimizer, Anchor Optimizer, Block Highlight. Chỉ đổi hiển thị phía client, không tự đánh hay tự đặt. */
final class Addons {
    private static Entity crystal;
    private static BlockPos anchor;

    private Addons() {}

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && InGameMenu.isOn("Crystal Optimizer") && !player.isSpectator()
                    && entity instanceof EndCrystalEntity
                    && player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) > 0) crystal = entity;
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient() || !InGameMenu.isOn("Anchor Optimizer") || player.isSpectator()) return ActionResult.PASS;
            var state = world.getBlockState(hit.getBlockPos());
            if (!state.isOf(Blocks.RESPAWN_ANCHOR) || world.getRegistryKey() == World.NETHER) return ActionResult.PASS;
            int charges = state.get(RespawnAnchorBlock.CHARGES);
            boolean charging = charges < 4 && (player.getMainHandStack().isOf(Items.GLOWSTONE) || player.getOffHandStack().isOf(Items.GLOWSTONE));
            boolean placing = player.isSneaking() && !(player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty());
            if (charges > 0 && !charging && !placing) anchor = hit.getBlockPos().toImmutable();
            return ActionResult.PASS;
        });
        // Xóa ở cuối tick, sau khi gói tin đã được gửi đi.
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.world != null) {
                if (crystal != null && !crystal.isRemoved()) c.world.removeEntity(crystal.getId(), Entity.RemovalReason.KILLED);
                if (anchor != null) c.world.setBlockState(anchor, Blocks.AIR.getDefaultState(), 3);
            }
            crystal = null;
            anchor = null;
        });
    }

    /** Viền khối đang nhìn, chiếu lên màn hình giống cách vẽ nametag. */
    static void highlight(DrawContext g, MinecraftClient c) {
        if (!(c.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        var shape = c.world.getBlockState(pos).getOutlineShape(c.world, pos);
        if (shape.isEmpty()) return;
        Box b = shape.getBoundingBox().offset(pos);
        double yaw = Math.toRadians(Extras.camYaw), pitch = Math.toRadians(Extras.camPitch);
        Vec3d f = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d r = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d u = r.crossProduct(f);
        double focal = g.getScaledWindowHeight() / 2.0 / Math.tan(Math.toRadians(Extras.fov) / 2);
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) {
            Vec3d d = new Vec3d((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ).subtract(Extras.camPos);
            double z = d.dotProduct(f);
            if (z > 0.05) p[i] = new double[]{g.getScaledWindowWidth() / 2.0 + d.dotProduct(r) / z * focal,
                    g.getScaledWindowHeight() / 2.0 - d.dotProduct(u) / z * focal};
        }
        int color = 0xFF000000 | Visuals.rgb("block.color", 0);
        for (int i = 0; i < 8; i++)
            for (int bit = 1; bit <= 4; bit <<= 1)
                if ((i & bit) == 0 && p[i] != null && p[i | bit] != null) line(g, p[i], p[i | bit], color);
    }

    private static void line(DrawContext g, double[] a, double[] b, int color) {
        int steps = (int) Math.min(600, Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]))) + 1;
        for (int i = 0; i <= steps; i++) {
            int x = (int) (a[0] + (b[0] - a[0]) * i / steps), y = (int) (a[1] + (b[1] - a[1]) * i / steps);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }
}
