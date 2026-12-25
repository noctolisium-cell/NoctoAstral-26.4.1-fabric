package com.noctolisium.noctoastral.mixin;

import com.noctolisium.noctoastral.elaya.item.ElayaArtifactItem;
import com.noctolisium.noctoastral.item.EternitysBaneItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityCleaveMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void onStormSparkLightningImmunity(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof ServerPlayer victim && source.is(DamageTypes.LIGHTNING_BOLT)) {
            if (ElayaArtifactItem.isHoldingStormSpark(victim)) {
                ElayaArtifactItem.onStormLightningStruck(level, victim);
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "actuallyHurt", at = @At("TAIL"))
    private void onEternitysBaneHit(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
        if (amount <= 0.0f) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;

        // Крылатый Отпор (Крылья Звёздного Вихря из ElayaPlus 1.2.3) при получении урона
        if (self instanceof ServerPlayer victim) {
            ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.getItem() instanceof ElayaArtifactItem chestArtifact
                    && chestArtifact.getAbilityKind() == ElayaArtifactItem.AbilityKind.SERAPH_WING_MANTLE) {
                chestArtifact.onSeraphDamaged(level, victim, chest);
            }
        }

        // Наша коса EternitysBaneItem — не трогаем
        if (self.isDeadOrDying()) {
            Entity killerEntity = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
            if (killerEntity instanceof LivingEntity killer && killer != self) {
                ItemStack killerHand = killer.getMainHandItem();
                if (killerHand.getItem() instanceof EternitysBaneItem) {
                    EternitysBaneItem.recordKill(killerHand, self instanceof Player);
                }
            }
        }

        if (!(source.getDirectEntity() instanceof LivingEntity attacker)) {
            return;
        }
        ItemStack mainHand = attacker.getMainHandItem();
        if (mainHand.getItem() instanceof EternitysBaneItem) {
            EternitysBaneItem.performConeCleave(level, mainHand, attacker, self, amount);
        } else if (mainHand.getItem() instanceof ElayaArtifactItem artifact && attacker instanceof ServerPlayer serverPlayer) {
            artifact.onArtifactHit(level, serverPlayer, self, mainHand);
        } else if (attacker instanceof ServerPlayer serverPlayer) {
            // Пассивные эффекты удара от артефактов в левой руке (Искра Арилы: Пламя / Гроза / Сердце Прилива)
            ItemStack offHand = attacker.getOffhandItem();
            if (offHand.getItem() instanceof ElayaArtifactItem offArtifact) {
                offArtifact.onArtifactHit(level, serverPlayer, self, offHand);
            }
        }
    }
}
