package com.velix.client.menu;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.screen.sync.ItemStackHash;

/**
 * Sau khi bạn nổ totem, xin server gửi lại túi đồ để tránh "đồ ma".
 * Không tự đổi totem, không di chuyển vật phẩm.
 */
final class TotemOptimizer {
    private static int wait;

    private TotemOptimizer() {}

    static void popped() {
        if (InGameMenu.isOn("Totem Optimizer")) wait = 5;
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(TotemOptimizer::tick);
    }

    private static void tick(MinecraftClient c) {
        if (wait == 0 || --wait > 0) return;
        if (c.player == null || c.getNetworkHandler() == null || c.isInSingleplayer()) return;
        var handler = c.player.playerScreenHandler;
        if (c.player.currentScreenHandler != handler || !handler.getCursorStack().isEmpty()) return;
        // Số phiên bản cố ý lệch nên server gửi lại toàn bộ túi đồ. Ô -999 với con trỏ trống không làm gì cả.
        c.getNetworkHandler().sendPacket(new ClickSlotC2SPacket(handler.syncId, (handler.getRevision() + 1) & 32767,
                (short) -999, (byte) 0, SlotActionType.PICKUP, new Int2ObjectOpenHashMap<>(), ItemStackHash.EMPTY));
    }
}
