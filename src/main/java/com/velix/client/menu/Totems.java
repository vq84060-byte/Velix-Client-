package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Đếm totem trong túi và số lần mỗi người chơi đã nổ totem. */
public final class Totems {
    private static final Map<UUID, Integer> POPS = new HashMap<>();
    private static Object world;

    private Totems() {}

    private static void checkWorld() {
        var now = MinecraftClient.getInstance().world;
        if (now != world) { POPS.clear(); world = now; }
    }

    /** Trạng thái 35 = nổ totem, 3 = chết. */
    public static void status(Entity entity, byte status) {
        checkWorld();
        if (!(entity instanceof PlayerEntity)) return;
        if (status == 35) {
            POPS.merge(entity.getUuid(), 1, Integer::sum);
            if (entity == MinecraftClient.getInstance().player) TotemOptimizer.popped();
        }
        else if (status == 3) POPS.remove(entity.getUuid());
    }

    public static int popsOf(UUID id) { checkWorld(); return InGameMenu.isOn("Totem Counter") ? POPS.getOrDefault(id, 0) : 0; }

    static int pops(PlayerEntity p) { checkWorld(); return POPS.getOrDefault(p.getUuid(), 0); }

    static String line(MinecraftClient c) {
        var inv = c.player.getInventory();
        int count = c.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? 1 : 0;
        for (int i = 0; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) count += inv.getStack(i).getCount();
        return "Totem: " + count + " | Pop: " + pops(c.player);
    }
}
