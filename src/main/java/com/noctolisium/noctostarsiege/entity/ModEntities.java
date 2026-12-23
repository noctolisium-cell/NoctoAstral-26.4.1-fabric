package com.noctolisium.noctostarsiege.entity;


import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.entity.creeper.EndCreeperEntity;
import com.noctolisium.noctostarsiege.entity.creeper.IceCreeperEntity;
import com.noctolisium.noctostarsiege.entity.creeper.NetherCreeperEntity;
import com.noctolisium.noctostarsiege.entity.scorpion.ScorpionEntity;
import com.noctolisium.noctostarsiege.entity.creeper.SulfurCreeperEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
    public static final EntityType<NetherCreeperEntity> NETHER_CREEPER = registerEntity(
            "nether_creeper",
            EntityType.Builder.of(NetherCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
                    .fireImmune()
    );

    public static final EntityType<EndCreeperEntity> END_CREEPER = registerEntity(
            "end_creeper",
            EntityType.Builder.of(EndCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
    );

    public static final EntityType<IceCreeperEntity> ICE_CREEPER = registerEntity(
            "ice_creeper",
            EntityType.Builder.of(IceCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
    );

    public static final EntityType<SulfurCreeperEntity> SULFUR_CREEPER = registerEntity(
            "sulfur_creeper",
            EntityType.Builder.of(SulfurCreeperEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
    );

    public static final EntityType<ScorpionEntity> DESERT_SCORPION = registerEntity(
            "desert_scorpion",
            EntityType.Builder.of(ScorpionEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 0.7f)
    );

    public static final EntityType<ScorpionEntity> RED_DESERT_SCORPION = registerEntity(
            "red_desert_scorpion",
            EntityType.Builder.of(ScorpionEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 0.7f)
    );

    public static final EntityType<ScorpionEntity> SOUL_SCORPION = registerEntity(
            "soul_scorpion",
            EntityType.Builder.of(ScorpionEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 0.7f)
                    .fireImmune()
    );

    public static final Item NETHER_CREEPER_SPAWN_EGG = registerSpawnEgg("nether_creeper_spawn_egg", NETHER_CREEPER);
    public static final Item END_CREEPER_SPAWN_EGG = registerSpawnEgg("end_creeper_spawn_egg", END_CREEPER);
    public static final Item ICE_CREEPER_SPAWN_EGG = registerSpawnEgg("ice_creeper_spawn_egg", ICE_CREEPER);
    public static final Item SULFUR_CREEPER_SPAWN_EGG = registerSpawnEgg("sulfur_creeper_spawn_egg", SULFUR_CREEPER);
    public static final Item DESERT_SCORPION_SPAWN_EGG = registerSpawnEgg("desert_scorpion_spawn_egg", DESERT_SCORPION);
    public static final Item RED_DESERT_SCORPION_SPAWN_EGG = registerSpawnEgg("red_desert_scorpion_spawn_egg", RED_DESERT_SCORPION);
    public static final Item SOUL_SCORPION_SPAWN_EGG = registerSpawnEgg("soul_scorpion_spawn_egg", SOUL_SCORPION);

    private static <T extends Mob> EntityType<T> registerEntity(String id, EntityType.Builder<T> builder) {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, id);
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, newId);
        EntityType<T> registered = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
        BuiltInRegistries.ENTITY_TYPE.addAlias(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.LEGACY_ID, id), newId);
        return registered;
    }

    private static Item registerSpawnEgg(String id, EntityType<? extends Mob> type) {
        Identifier newId = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, id);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, newId);
        Item.Properties props = new Item.Properties()
                .setId(key)
                .spawns(type)
                .dispensed(DispenseBehaviorIds.SPAWN_EGG);
        Item registered = Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(props));
        BuiltInRegistries.ITEM.addAlias(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.LEGACY_ID, id), newId);
        return registered;
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(NETHER_CREEPER, NetherCreeperEntity.createNetherAttributes());
        FabricDefaultAttributeRegistry.register(END_CREEPER, EndCreeperEntity.createEndAttributes());
        FabricDefaultAttributeRegistry.register(ICE_CREEPER, IceCreeperEntity.createIceAttributes());
        FabricDefaultAttributeRegistry.register(SULFUR_CREEPER, SulfurCreeperEntity.createSulfurAttributes());
        FabricDefaultAttributeRegistry.register(DESERT_SCORPION, ScorpionEntity.createDesertScorpionAttributes());
        FabricDefaultAttributeRegistry.register(RED_DESERT_SCORPION, ScorpionEntity.createDesertScorpionAttributes());
        FabricDefaultAttributeRegistry.register(SOUL_SCORPION, ScorpionEntity.createSoulScorpionAttributes());

        SpawnPlacements.register(NETHER_CREEPER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(END_CREEPER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(ICE_CREEPER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(SULFUR_CREEPER, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(DESERT_SCORPION, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(RED_DESERT_SCORPION, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(SOUL_SCORPION, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
    }
}
