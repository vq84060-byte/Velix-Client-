package com.velix.client.mixin;

import com.velix.client.menu.Totems;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hiện số lần nổ totem trong bảng người chơi (ý tưởng từ TotemCounter của uku, MIT). */
@Mixin(PlayerListHud.class)
public class TabListMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void velix$pops(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        int pops = Totems.popsOf(entry.getProfile().id());
        if (pops > 0) cir.setReturnValue(cir.getReturnValue().copy()
                .append(Text.literal(" -" + pops).formatted(Formatting.RED)));
    }
}
