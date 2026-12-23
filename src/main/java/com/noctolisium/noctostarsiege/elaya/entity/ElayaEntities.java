package com.noctolisium.noctostarsiege.elaya.entity;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ElayaEntities {
    public static final ResourceKey<EntityType<?>> ARILO_WISP_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, ElayaModule.id("arilo_wisp"));
    public static final ResourceKey<EntityType<?>> ORBITAL_STRIKE_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, ElayaModule.id("orbital_strike"));

    public static EntityType<AriloWispEntity> ARILO_WISP;
    public static EntityType<OrbitalStrikeEntity> ORBITAL_STRIKE;

    private ElayaEntities() {
    }

    public static void init() {
        ARILO_WISP = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                ARILO_WISP_KEY,
                EntityType.Builder.of(AriloWispEntity::new, MobCategory.MISC)
                        .sized(0.55f, 0.55f)
                        .clientTrackingRange(8)
                        .build(ARILO_WISP_KEY)
        );
        FabricDefaultAttributeRegistry.register(ARILO_WISP, AriloWispEntity.createAttributes());

        ORBITAL_STRIKE = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                ORBITAL_STRIKE_KEY,
                EntityType.Builder.of(OrbitalStrikeEntity::new, MobCategory.MISC)
                        .sized(1.0f, 1.0f)
                        .clientTrackingRange(32)
                        .updateInterval(1)
                        .fireImmune()
                        .build(ORBITAL_STRIKE_KEY)
        );
    }
}
