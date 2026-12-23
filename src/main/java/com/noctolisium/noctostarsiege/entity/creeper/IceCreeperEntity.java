package com.noctolisium.noctostarsiege.entity.creeper;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

public class IceCreeperEntity extends Creeper {
    public IceCreeperEntity(EntityType<? extends Creeper> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createIceAttributes() {
        return Creeper.createAttributes().add(Attributes.MAX_HEALTH, 25.0);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }
}
