package com.noctolisium.noctostarsiege.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.noctolisium.noctostarsiege.core.ModComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Скрывает визуальный рендер ванильного шлема, если у игрока включён тумблер
 * «Скрыть броню головы» и надета 3D-косметика в слоте HEAD.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<S extends HumanoidRenderState> {
    @Unique
    private ItemStack nocto$savedHelmet = null;

    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD")
    )
    private void nocto$hideHelmetHead(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, S state, float yRot, float xRot, CallbackInfo ci) {
        this.nocto$savedHelmet = null;
        if (!(state instanceof AvatarRenderState avatarState) || state.headEquipment == null || state.headEquipment.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(avatarState.id);
        if (entity instanceof Player player && ModComponents.PLAYER_COSMETICS.get(player).shouldHideVanillaHelmet()) {
            this.nocto$savedHelmet = state.headEquipment;
            state.headEquipment = ItemStack.EMPTY;
        }
    }

    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("RETURN")
    )
    private void nocto$restoreHelmetTail(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, S state, float yRot, float xRot, CallbackInfo ci) {
        if (this.nocto$savedHelmet != null) {
            state.headEquipment = this.nocto$savedHelmet;
            this.nocto$savedHelmet = null;
        }
    }
}
