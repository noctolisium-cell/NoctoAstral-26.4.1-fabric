package com.noctolisium.noctostarsiege.entity.creeper;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

public class SulfurCreeperEntity extends Creeper {
    public SulfurCreeperEntity(EntityType<? extends Creeper> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createSulfurAttributes() {
        return Creeper.createAttributes();
    }
}
