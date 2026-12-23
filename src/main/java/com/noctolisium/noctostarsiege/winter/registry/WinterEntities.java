package com.noctolisium.noctostarsiege.winter.registry;

import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.entity.FallingStarEntity;
import com.noctolisium.noctostarsiege.winter.entity.SkyLanternEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;

public final class WinterEntities {
    public static final ResourceKey<EntityType<?>> SKY_LANTERN_KEY = ResourceKey.create(Registries.ENTITY_TYPE, WinterModule.id("sky_lantern"));
    public static final EntityType<SkyLanternEntity> SKY_LANTERN = (EntityType<SkyLanternEntity>)Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        SKY_LANTERN_KEY,
        Builder.of(SkyLanternEntity::new, MobCategory.MISC).sized(0.6F, 0.75F).clientTrackingRange(96).updateInterval(2).build(SKY_LANTERN_KEY)
    );
    public static final ResourceKey<EntityType<?>> FALLING_STAR_KEY = ResourceKey.create(Registries.ENTITY_TYPE, WinterModule.id("falling_star"));
    public static final EntityType<FallingStarEntity> FALLING_STAR = (EntityType<FallingStarEntity>)Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        FALLING_STAR_KEY,
        Builder.of(FallingStarEntity::new, MobCategory.MISC).sized(0.65F, 0.65F).clientTrackingRange(128).updateInterval(1).build(FALLING_STAR_KEY)
    );

    private WinterEntities() {
    }

    public static void init() {
    }
}
