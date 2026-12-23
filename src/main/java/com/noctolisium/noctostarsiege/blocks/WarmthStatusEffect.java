package com.noctolisium.noctostarsiege.blocks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Статус-эффект «Согревание» (Warmth) от кружки горячего какао (Модуль 09).
 * Мгновенно снимает обморожение и защищает от него на время действия.
 */
public class WarmthStatusEffect extends MobEffect {
    public WarmthStatusEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFAA44);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity.getTicksFrozen() > 0) {
            entity.setTicksFrozen(0);
        }
        return true;
    }
}
