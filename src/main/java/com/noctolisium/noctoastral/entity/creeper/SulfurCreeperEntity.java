package com.noctolisium.noctoastral.entity.creeper;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;

public class SulfurCreeperEntity extends Creeper {
    public SulfurCreeperEntity(EntityType<? extends Creeper> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createSulfurAttributes() {
        return Creeper.createAttributes();
    }

    public static boolean checkSulfurCreeperSpawnRules(
            EntityType<SulfurCreeperEntity> type,
            ServerLevelAccessor level,
            EntitySpawnReason reason,
            BlockPos pos,
            RandomSource random
    ) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!EntitySpawnReason.ignoresLightRequirements(reason)) {
            if (level.getBrightness(LightLayer.BLOCK, pos) > 11) {
                return false;
            }
            if (level.getBrightness(LightLayer.SKY, pos) > 0 && !Monster.isDarkEnoughToSpawn(level, pos, random)) {
                return false;
            }
        }
        return Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }
}
