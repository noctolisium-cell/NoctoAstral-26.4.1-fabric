package com.noctolisium.noctostarsiege.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.skeleton.Parched;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Parched.class)
public class ParchedArrowMixin {
    @Inject(
            method = "getArrow(Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;",
            at = @At("RETURN")
    )
    private void x$parchedWither(ItemStack arrowStack, float velocity, ItemStack weaponStack, CallbackInfoReturnable<AbstractArrow> cir) {
        if (cir.getReturnValue() instanceof Arrow tipped) {
            tipped.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
        }
    }
}
