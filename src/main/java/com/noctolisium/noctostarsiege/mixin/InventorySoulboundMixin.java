package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.item.EternitysBaneItem;
import com.noctolisium.noctostarsiege.item.SoulboundManager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class InventorySoulboundMixin {
    @Shadow @Final public Player player;

    @Shadow public abstract int getContainerSize();
    @Shadow public abstract ItemStack getItem(int slot);
    @Shadow public abstract ItemStack removeItemNoUpdate(int slot);

    @Inject(method = "dropAll", at = @At("HEAD"))
    private void keepSoulboundOnDeath(CallbackInfo ci) {
        if (this.player.level().isClientSide()) {
            return;
        }
        for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItem(i);
            if (!stack.isEmpty() && EternitysBaneItem.isSoulbound(stack)) {
                SoulboundManager.save(this.player.getUUID(), this.removeItemNoUpdate(i));
            }
        }
    }
}
