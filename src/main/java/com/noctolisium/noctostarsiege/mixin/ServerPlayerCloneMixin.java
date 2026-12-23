package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.item.SoulboundManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerCloneMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void restoreSoulboundItems(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo ci) {
        if (!keepEverything) {
            SoulboundManager.restore((ServerPlayer) (Object) this);
        }
    }
}
