package com.noctolisium.noctostarsiege.entity;


import com.noctolisium.noctostarsiege.core.MobStateComponent;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import it.unimi.dsi.fastutil.ints.IntList;
import com.noctolisium.noctostarsiege.entity.creeper.EndCreeperEntity;
import com.noctolisium.noctostarsiege.entity.creeper.IceCreeperEntity;
import com.noctolisium.noctostarsiege.entity.creeper.NetherCreeperEntity;
import com.noctolisium.noctostarsiege.entity.creeper.SulfurCreeperEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Native Java port of the Upgraded Mobs datapack mechanics + 26.4 Ice Creeper.
 * Replaces per-tick @e scans, NBT NoAI checks, marker entities, and scoreboards
 * with Fabric API hooks and Cardinal Components API per-mob persistent state.
 */
public final class UpgradedMobsHandler {
    private static final String BLACKLIST_TAG = "upgradedmobs.blacklist";
    private static final String LEGACY_BLACKLIST_TAG = "x7_bl";
    private static final String BOOSTED_TAG = "epicsiege.um_boosted";
    private static final String ICE_CREEPER_TAG = "epicsiege.ice_creeper";
    private static final String SUMMONED_GUARDIAN_TAG = "epicsiege.summoned_guardian";
    private static final String FOLLOWUP_FANGS_TAG = "epicsiege.fangs_followup";
    private static final String POTION_CHECKED_TAG = "epicsiege.potion_checked";

    public static final ResourceKey<Biome> ICE_CAVES_KEY = Biomes.ICE_CAVES;

    public static final Set<ResourceKey<Biome>> ICY_BIOMES = Set.of(
            Biomes.ICE_CAVES,
            Biomes.ICE_SPIKES,
            Biomes.FROZEN_PEAKS,
            Biomes.JAGGED_PEAKS,
            Biomes.SNOWY_SLOPES,
            Biomes.FROZEN_RIVER,
            Biomes.FROZEN_OCEAN,
            Biomes.DEEP_FROZEN_OCEAN,
            Biomes.SNOWY_PLAINS,
            Biomes.SNOWY_TAIGA,
            Biomes.GROVE,
            Biomes.SNOWY_BEACH,
            com.noctolisium.noctostarsiege.worldgen.biome.ExtremeWastelandBiome.EXTREME_WASTELAND
    );

    public static final Set<ResourceKey<Biome>> DESERT_BIOMES = Set.of(
            Biomes.DESERT,
            Biomes.BADLANDS,
            Biomes.ERODED_BADLANDS,
            Biomes.WOODED_BADLANDS
    );

    private static final Identifier ICICLE_ID = Identifier.withDefaultNamespace("icicle");

    private static final Identifier FOLLOW_RANGE_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_follow_range");
    private static final Identifier SPEED_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_speed");
    private static final Identifier BLAZE_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_blaze_hp");
    private static final Identifier NETHER_CREEPER_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_nether_creeper_hp");
    private static final Identifier END_CREEPER_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_end_creeper_hp");
    private static final Identifier ICE_CREEPER_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_ice_creeper_hp");
    private static final Identifier WITCH_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_witch_hp");
    private static final Identifier EVOKER_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_evoker_hp");
    private static final Identifier ELDER_GUARDIAN_HP_MOD = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "um_elder_guardian_hp");

    private static final Set<Entity> DROWNED_SOUND_PLAYED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<ResourceKey<Level>, List<TempWeb>> TEMP_WEBS = new HashMap<>();
    private static final Map<ResourceKey<Level>, List<ScheduledClear>> THROW_CLEARS = new HashMap<>();

    private record TempWeb(BlockPos pos, long expireTick) {}
    private record ScheduledClear(LivingEntity entity, long clearTick) {}

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register(UpgradedMobsHandler::onEntityLoad);
        ServerTickEvents.END_LEVEL_TICK.register(UpgradedMobsHandler::onEndLevelTick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            DROWNED_SOUND_PLAYED.clear();
            TEMP_WEBS.clear();
            THROW_CLEARS.clear();
        });
    }

    public static boolean isIceCaves(Level level, BlockPos pos) {
        return level.getBiome(pos).is(ICE_CAVES_KEY);
    }

    public static boolean isIcyBiome(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        return biome.unwrapKey().map(ICY_BIOMES::contains).orElse(false);
    }

    public static boolean isDesertBiome(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        return biome.unwrapKey().map(DESERT_BIOMES::contains).orElse(false);
    }

    public static void onCreeperExplode(Creeper creeper) {
        if (!(creeper.level() instanceof ServerLevel level)) return;
        if (isBlacklisted(creeper)) return;

        BlockPos center = creeper.blockPosition();

        if (creeper instanceof NetherCreeperEntity) {
            explodeNetherCreeper(creeper, level, center);
            return;
        }
        if (creeper instanceof EndCreeperEntity) {
            explodeEndCreeper(creeper, level);
            return;
        }
        if (creeper instanceof SulfurCreeperEntity) {
            explodeSulfurCreeper(creeper, level);
            return;
        }
        if (creeper instanceof IceCreeperEntity) {
            explodeIceCreeper(creeper, level, center);
        }
    }

    private static void explodeNetherCreeper(Creeper creeper, ServerLevel level, BlockPos center) {
        AABB box = creeper.getBoundingBox().inflate(6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != creeper && e.isAlive())) {
            target.igniteForSeconds(6.0f);
        }
        RandomSource rng = level.getRandom();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz > 10 || rng.nextInt(3) != 0) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).isAir() && BaseFireBlock.canBePlacedAt(level, cursor, Direction.UP)) {
                        level.setBlock(cursor, BaseFireBlock.getState(level, cursor), 11);
                    }
                }
            }
        }
        level.sendParticles(ParticleTypes.FLAME, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 45, 1.8, 1.0, 1.8, 0.08);
        level.sendParticles(ParticleTypes.LAVA, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 18, 1.2, 0.8, 1.2, 0.05);
    }

    private static void explodeEndCreeper(Creeper creeper, ServerLevel level) {
        AABB box = creeper.getBoundingBox().inflate(6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != creeper && e.isAlive())) {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
        }
        level.sendParticles(ParticleTypes.PORTAL, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 50, 1.6, 1.2, 1.6, 0.12);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 25, 1.2, 1.0, 1.2, 0.08);
        level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.3f, 0.85f);
    }

    private static void explodeSulfurCreeper(Creeper creeper, ServerLevel level) {
        double effectRadius = creeper.isPowered() ? 48.0 : 14.0;
        AABB box = creeper.getBoundingBox().inflate(effectRadius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != creeper && e.isAlive())) {
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 1));
        }
    }

    private static void explodeIceCreeper(Creeper creeper, ServerLevel level, BlockPos center) {
        AABB box = creeper.getBoundingBox().inflate(6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != creeper && e.isAlive())) {
            target.addEffect(new MobEffectInstance(MobEffects.FREEZING, 120, 0));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 300));
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 45, 1.5, 1.0, 1.5, 0.08);
        level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.ICE_BALL_BREAK, SoundSource.HOSTILE, 1.2f, 0.8f);

        if (!isIceCaves(level, center)) return;

        Block icicleBlock = BuiltInRegistries.BLOCK.getValue(ICICLE_ID);
        if (icicleBlock == null || icicleBlock == Blocks.AIR) return;

        final int radius = 15;
        final int radiusSqr = radius * radius;
        final int maxHeight = 25;
        final int minY = center.getY() - 2;
        final int maxY = center.getY() + maxHeight;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        List<BlockPos> column = new ArrayList<>();

        // Process each hanging icicle column from ceiling down, leaving 1-2 blocks on the ceiling so it can regrow
        for (int dx = -radius; dx <= radius; dx++) {
            int xSqr = dx * dx;
            int x = center.getX() + dx;
            for (int dz = -radius; dz <= radius; dz++) {
                if (xSqr + dz * dz > radiusSqr) continue;
                int z = center.getZ() + dz;
                for (int y = maxY; y >= minY; y--) {
                    cursor.set(x, y, z);
                    BlockState blockState = level.getBlockState(cursor);
                    if (!blockState.is(icicleBlock) || !isHangingIcicle(level, cursor, blockState)) continue;

                    int topY = y;
                    while (topY < maxY + 8) {
                        cursor.set(x, topY + 1, z);
                        BlockState above = level.getBlockState(cursor);
                        if (above.is(icicleBlock) && isHangingIcicle(level, cursor, above)) {
                            topY++;
                        } else {
                            break;
                        }
                    }

                    column.clear();
                    int curY = topY;
                    while (curY >= minY - 8) {
                        cursor.set(x, curY, z);
                        BlockState seg = level.getBlockState(cursor);
                        if (seg.is(icicleBlock) && isHangingIcicle(level, cursor, seg)) {
                            column.add(cursor.immutable());
                            curY--;
                        } else {
                            break;
                        }
                    }

                    int keep = 1 + level.getRandom().nextInt(2);
                    if (column.size() > keep) {
                        for (int i = column.size() - 1; i >= keep; i--) {
                            BlockPos dropPos = column.get(i);
                            BlockState dropState = level.getBlockState(dropPos);
                            if (dropState.is(icicleBlock)) {
                                FallingBlockEntity falling = FallingBlockEntity.fall(level, dropPos, dropState);
                                falling.setHurtsEntities(2.0f, 40);
                            }
                        }
                    }
                    y = curY;
                }
            }
        }
    }

    private static boolean isHangingIcicle(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.hasProperty(SpeleothemBlock.TIP_DIRECTION)) {
            return state.getValue(SpeleothemBlock.TIP_DIRECTION) == Direction.DOWN;
        }
        if (state.hasProperty(BlockStateProperties.VERTICAL_DIRECTION)) {
            return state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.DOWN;
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING) == Direction.DOWN;
        }
        return !level.getBlockState(pos.above()).isAir();
    }

    private static boolean isBlacklisted(Entity entity) {
        Set<String> tags = entity.entityTags();
        return tags.contains(BLACKLIST_TAG) || tags.contains(LEGACY_BLACKLIST_TAG);
    }

    private static void onEntityLoad(Entity entity, ServerLevel level) {
        if (entity instanceof EvokerFangs fangs) {
            handleEvokerFangsLoad(fangs, level);
            return;
        }
        if (entity instanceof ThrownSplashPotion splash) {
            handleWitchSplashPotion(splash, level);
            return;
        }
        if (!(entity instanceof Mob mob) || isBlacklisted(mob)) {
            return;
        }

        applyGlobalAttributes(mob);

        MobStateComponent state = ModComponents.MOB_STATE.get(mob);
        if (!state.isUpgraded() && !mob.entityTags().contains(BOOSTED_TAG)) {
            applyMobBoost(mob, state, level);
            state.setUpgraded(true);
        } else if (!state.isUpgraded()) {
            state.setUpgraded(true);
        }
    }

    private static boolean isSummonedGuardian(Guardian guardian) {
        return ModComponents.MOB_STATE.get(guardian).isSummonedGuardian()
                || guardian.entityTags().contains(SUMMONED_GUARDIAN_TAG);
    }

    private static void applyGlobalAttributes(Mob mob) {
        EntityType<?> type = mob.getType();
        if (hasFollowRangeBoost(type)) {
            AttributeInstance attr = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (attr != null && !attr.hasModifier(FOLLOW_RANGE_MOD)) {
                attr.addPermanentModifier(new AttributeModifier(FOLLOW_RANGE_MOD, 25.0, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        if (hasSpeedBoost(type)) {
            AttributeInstance attr = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (attr != null && !attr.hasModifier(SPEED_MOD)) {
                attr.addPermanentModifier(new AttributeModifier(SPEED_MOD, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    private static boolean hasFollowRangeBoost(EntityType<?> type) {
        Holder<EntityType<?>> holder = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type);
        return holder.is(EntityTypeTags.ZOMBIES)
                || holder.is(EntityTypeTags.SKELETONS)
                || holder.is(EntityTypeTags.RAIDERS)
                || holder.is(EntityTypeTags.AXOLOTL_ALWAYS_HOSTILES)
                || holder.is(EntityTypeTags.FROG_FOOD)
                || type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER
                || type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE
                || type == EntityTypes.ENDERMAN || type == EntityTypes.ENDERMITE
                || type == EntityTypes.HOGLIN || type == EntityTypes.SILVERFISH
                || type == EntityTypes.WITHER || type == EntityTypes.ZOGLIN
                || type == EntityTypes.ZOMBIFIED_PIGLIN || type == EntityTypes.IRON_GOLEM
                || type == EntityTypes.SNOW_GOLEM || type == EntityTypes.BREEZE;
    }

    private static boolean hasSpeedBoost(EntityType<?> type) {
        Holder<EntityType<?>> holder = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type);
        return holder.is(EntityTypeTags.ZOMBIES)
                || holder.is(EntityTypeTags.SKELETONS)
                || holder.is(EntityTypeTags.RAIDERS)
                || holder.is(EntityTypeTags.ARTHROPOD)
                || holder.is(EntityTypeTags.FROG_FOOD)
                || type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE
                || type == EntityTypes.ENDERMAN || type == EntityTypes.HOGLIN
                || type == EntityTypes.SILVERFISH || type == EntityTypes.ZOGLIN
                || type == EntityTypes.ZOMBIFIED_PIGLIN || type == EntityTypes.IRON_GOLEM
                || type == EntityTypes.SNOW_GOLEM;
    }

    private static void applyMobBoost(Mob mob, MobStateComponent state, ServerLevel level) {
        RandomSource rng = level.getRandom();

        if (mob instanceof Zombie zombie) {
            zombie.setCanBreakDoors(true);
            if (zombie instanceof Drowned) {
                zombie.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, -1, 1, false, false));
            }
        } else if (mob instanceof Blaze) {
            boostMaxHealth(mob, BLAZE_HP_MOD, 0.75);
        } else if (mob instanceof NetherCreeperEntity) {
            mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
        } else if (mob instanceof Witch) {
            boostMaxHealth(mob, WITCH_HP_MOD, 1.5);
        } else if (mob instanceof Evoker) {
            boostMaxHealth(mob, EVOKER_HP_MOD, 1.5);
            mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        } else if (mob instanceof ElderGuardian) {
            boostMaxHealth(mob, ELDER_GUARDIAN_HP_MOD, 2.0);
        } else if (mob instanceof AbstractSkeleton) {
            boostSkeleton(mob, level, rng);
        } else if (mob instanceof Pillager pillager) {
            boostPillager(pillager, level, rng);
        } else if (mob instanceof PiglinBrute brute) {
            boostPiglinBrute(brute, level, rng);
        }
    }

    private static void boostMaxHealth(Mob mob, Identifier modifierId, double multiplier) {
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && !hp.hasModifier(modifierId)) {
            hp.addPermanentModifier(new AttributeModifier(modifierId, multiplier, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            mob.setHealth(mob.getMaxHealth());
        }
    }

    private static void boostSkeleton(Mob skeleton, ServerLevel level, RandomSource rng) {
        Registry<Enchantment> enchReg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (rng.nextDouble() < 0.12) {
            ItemStack main = skeleton.getMainHandItem();
            if (!main.isEmpty()) {
                enchReg.get(Enchantments.POWER).ifPresent(e -> main.enchant(e, 1));
            }
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack arrows = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.SLOWNESS);
            arrows.setCount(32);
            skeleton.setItemSlot(EquipmentSlot.OFFHAND, arrows);
        }
        if (rng.nextDouble() < 0.05) {
            ItemStack arrows = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.WEAKNESS);
            arrows.setCount(32);
            skeleton.setItemSlot(EquipmentSlot.OFFHAND, arrows);
        }
        skeleton.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
    }

    private static void boostPillager(Pillager pillager, ServerLevel level, RandomSource rng) {
        rollPillagerWeapon(pillager, level, rng);
        if (pillager.hasActiveRaid()) {
            rollPillagerWeapon(pillager, level, rng);
        }
        pillager.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
    }

    private static void rollPillagerWeapon(Pillager pillager, ServerLevel level, RandomSource rng) {
        Registry<Enchantment> enchReg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (rng.nextDouble() < 0.10) {
            ItemStack main = pillager.getMainHandItem();
            if (!main.isEmpty()) {
                enchReg.get(Enchantments.QUICK_CHARGE).ifPresent(e -> main.enchant(e, 2));
            }
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack arrows = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.WEAKNESS);
            arrows.setCount(64);
            pillager.setItemSlot(EquipmentSlot.OFFHAND, arrows);
        }
        if (rng.nextDouble() < 0.02) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET, 1);
            FireworkExplosion explosion = new FireworkExplosion(
                    FireworkExplosion.Shape.BURST,
                    IntList.of(11743532),
                    IntList.of(),
                    true,
                    false
            );
            rocket.set(DataComponents.FIREWORKS, new Fireworks(3, List.of(explosion)));
            pillager.setItemSlot(EquipmentSlot.OFFHAND, rocket);
        }
    }

    private static void boostPiglinBrute(PiglinBrute brute, ServerLevel level, RandomSource rng) {
        AttributeInstance kb = brute.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.setBaseValue(0.75);
        }
        Registry<Enchantment> enchReg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ArmorTrim trim = createSnoutGoldTrim(level);

        if (rng.nextDouble() < 0.10) {
            ItemStack item = new ItemStack(Items.NETHERITE_HELMET);
            enchReg.get(Enchantments.FIRE_PROTECTION).ifPresent(e -> item.enchant(e, 3));
            enchReg.get(Enchantments.VANISHING_CURSE).ifPresent(e -> item.enchant(e, 1));
            if (trim != null) item.set(DataComponents.TRIM, trim);
            brute.setItemSlot(EquipmentSlot.HEAD, item);
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack item = new ItemStack(Items.NETHERITE_CHESTPLATE);
            enchReg.get(Enchantments.THORNS).ifPresent(e -> item.enchant(e, 2));
            enchReg.get(Enchantments.VANISHING_CURSE).ifPresent(e -> item.enchant(e, 1));
            if (trim != null) item.set(DataComponents.TRIM, trim);
            brute.setItemSlot(EquipmentSlot.CHEST, item);
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack item = new ItemStack(Items.NETHERITE_LEGGINGS);
            enchReg.get(Enchantments.PROJECTILE_PROTECTION).ifPresent(e -> item.enchant(e, 3));
            enchReg.get(Enchantments.VANISHING_CURSE).ifPresent(e -> item.enchant(e, 1));
            if (trim != null) item.set(DataComponents.TRIM, trim);
            brute.setItemSlot(EquipmentSlot.LEGS, item);
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack item = new ItemStack(Items.NETHERITE_BOOTS);
            enchReg.get(Enchantments.SOUL_SPEED).ifPresent(e -> item.enchant(e, 2));
            enchReg.get(Enchantments.VANISHING_CURSE).ifPresent(e -> item.enchant(e, 1));
            if (trim != null) item.set(DataComponents.TRIM, trim);
            brute.setItemSlot(EquipmentSlot.FEET, item);
        }
        if (rng.nextDouble() < 0.25) {
            ItemStack axe = new ItemStack(Items.GOLDEN_AXE);
            enchReg.get(Enchantments.KNOCKBACK).ifPresent(e -> axe.enchant(e, 1));
            brute.setItemSlot(EquipmentSlot.MAINHAND, axe);
        }
        if (rng.nextDouble() < 0.10) {
            ItemStack axe = new ItemStack(Items.GOLDEN_AXE);
            enchReg.get(Enchantments.KNOCKBACK).ifPresent(e -> axe.enchant(e, 2));
            brute.setItemSlot(EquipmentSlot.MAINHAND, axe);
        }
    }

    private static ArmorTrim createSnoutGoldTrim(ServerLevel level) {
        Registry<TrimMaterial> matReg = level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
        Registry<TrimPattern> patReg = level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN);
        Holder<TrimMaterial> mat = matReg.get(TrimMaterials.GOLD).orElse(null);
        Holder<TrimPattern> pat = patReg.get(TrimPatterns.SNOUT).orElse(null);
        return (mat != null && pat != null) ? new ArmorTrim(mat, pat) : null;
    }

    private static void handleEvokerFangsLoad(EvokerFangs fangs, ServerLevel level) {
        if (fangs.entityTags().contains(FOLLOWUP_FANGS_TAG)) return;
        LivingEntity owner = fangs.getOwner();
        if (owner instanceof Evoker && isBlacklisted(owner)) return;

        EvokerFangs followup = new EvokerFangs(level, fangs.getX(), fangs.getY(), fangs.getZ(), fangs.getYRot(), 30, owner);
        followup.addTag(FOLLOWUP_FANGS_TAG);
        level.addFreshEntity(followup);
    }

    private static void handleWitchSplashPotion(ThrownSplashPotion splash, ServerLevel level) {
        if (splash.entityTags().contains(POTION_CHECKED_TAG)) return;
        splash.addTag(POTION_CHECKED_TAG);

        Entity owner = splash.getOwner();
        if (!(owner instanceof Witch witch) || isBlacklisted(witch)) return;

        ServerPlayer near9 = getNearestSurvivalPlayer(level, splash, 9.0);
        if (near9 == null) return;

        RandomSource rng = level.getRandom();
        ItemStack stack = splash.getItem().copy();
        if (rng.nextDouble() < 0.10) {
            PotionContents current = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            stack.set(DataComponents.POTION_CONTENTS, current.withEffectAdded(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0)));
            splash.setItem(stack);
        }

        double distSqr = splash.distanceToSqr(near9);
        if (distSqr >= 16.0 && distSqr <= 81.0 && rng.nextDouble() < 0.25) {
            ThrownLingeringPotion lingering = EntityTypes.LINGERING_POTION.create(level, EntitySpawnReason.TRIGGERED);
            if (lingering != null) {
                lingering.snapTo(splash.getX(), splash.getY(), splash.getZ(), splash.getYRot(), splash.getXRot());
                lingering.setOwner(owner);
                lingering.setDeltaMovement(splash.getDeltaMovement());
                ItemStack lingeringStack = new ItemStack(Items.LINGERING_POTION);
                PotionContents pc = stack.get(DataComponents.POTION_CONTENTS);
                if (pc != null) {
                    lingeringStack.set(DataComponents.POTION_CONTENTS, pc);
                }
                lingering.setItem(lingeringStack);
                lingering.addTag(POTION_CHECKED_TAG);
                if (level.addFreshEntity(lingering)) {
                    splash.discard();
                }
            }
        }
    }

    private static void onEndLevelTick(ServerLevel level) {
        long gameTime = level.getGameTime();
        ResourceKey<Level> dim = level.dimension();

        tickTempWebs(level, dim, gameTime);
        tickThrowClears(dim, gameTime);
    }

    public static void tickMobComponent(Mob mob, MobStateComponent state) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || isBlacklisted(mob)) return;

        long gameTime = level.getGameTime();
        if (mob instanceof ElderGuardian elder) {
            tickElderGuardian(elder, state, level);
        } else if (mob instanceof Guardian guardian && (state.isSummonedGuardian() || guardian.entityTags().contains(SUMMONED_GUARDIAN_TAG))) {
            if ((gameTime & 3L) == 0L) {
                tickSummonedGuardian(guardian, level);
            }
        } else if (mob instanceof Evoker evoker) {
            if ((gameTime % 10L) == 0L && evoker.getHealth() <= 30.0f && !evoker.hasEffect(MobEffects.REGENERATION)) {
                evoker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            }
        } else if (mob instanceof Vex vex) {
            if ((gameTime % 20L) == 0L && vex.getBoundOrigin() != null) {
                AABB box = vex.getBoundingBox().inflate(30.0);
                if (level.getEntitiesOfClass(Evoker.class, box, e -> e.isAlive() && !isBlacklisted(e)).isEmpty()) {
                    vex.kill(level);
                }
            }
        } else if (mob instanceof Zombie || mob instanceof Spider || mob instanceof PiglinBrute || mob instanceof Creeper || mob instanceof Blaze) {
            tickRegularMob(mob, state, level, level.dimension(), gameTime);
        }
    }

    private static void tickRegularMob(Mob mob, MobStateComponent state, ServerLevel level, ResourceKey<Level> dim, long gameTime) {
        if (level.players().isEmpty()) return;
        // Для неактивных мобов (clock == 0) проверяем ближайшего игрока раз в 4 тика (-75% нагрузки на поиск)
        if (state.getClock() == 0 && ((gameTime + mob.getId()) & 3L) != 0L) return;

        ServerPlayer near6 = getNearestSurvivalPlayer(level, mob, 6.0);
        if (near6 == null) {
            if (state.getClock() != 0) state.setClock(0);
            return;
        }
        double nearDistSqr = mob.distanceToSqr(near6);

        int maxClock = getMaxClock(mob);
        int clock = state.getClock() + 1;
        if (clock >= maxClock) clock = 0;
        state.setClock(clock);

        if (mob instanceof Drowned drowned) {
            tickDrowned(drowned, level, clock, near6, nearDistSqr);
        }
        if (mob instanceof Zombie zombie) {
            tickZombie(zombie, level, clock, near6, nearDistSqr);
        } else if (mob instanceof Spider spider) {
            tickSpider(spider, level, dim, gameTime, clock, near6, nearDistSqr);
        } else if (mob instanceof PiglinBrute brute) {
            tickPiglinBrute(brute, level, dim, gameTime, clock, near6, nearDistSqr);
        } else if (mob instanceof Creeper creeper) {
            tickCreeper(creeper, state, level, clock, near6, nearDistSqr);
        } else if (mob instanceof Blaze blaze) {
            tickBlaze(blaze, level, clock, nearDistSqr);
        }
    }

    private static int getMaxClock(Mob mob) {
        if (mob instanceof Spider) return 120;
        if (mob instanceof Creeper || mob instanceof Blaze) return 110;
        return 100;
    }

    private static void tickZombie(Zombie zombie, ServerLevel level, int clock, ServerPlayer target, double distSqr) {
        if (clock < 50 || distSqr > 25.0) return;
        if (distSqr >= 4.0 && clock == 50) {
            dashToward(zombie, target);
            level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(), SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 0.5f, 0.7f);
        }
        if (distSqr <= 2.25) {
            target.hurtServer(level, zombie.damageSources().mobAttack(zombie), 4.0f);
        }
    }

    private static void tickDrowned(Drowned drowned, ServerLevel level, int clock, ServerPlayer player, double distSqr) {
        if (clock <= 50) {
            if (distSqr <= 1.75 * 1.75 && level.getBlockState(player.blockPosition().below()).is(Blocks.WATER)) {
                level.sendParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY(), player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                if (DROWNED_SOUND_PLAYED.add(player)) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.HOSTILE, 0.75f, 1.0f);
                }
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2, false, false));
                player.setDeltaMovement(player.getDeltaMovement().x, -0.15, player.getDeltaMovement().z);
                player.syncVelocity = true;

                List<AbstractBoat> boats = level.getEntitiesOfClass(AbstractBoat.class, player.getBoundingBox().inflate(4.0));
                if (!boats.isEmpty()) {
                    boats.getFirst().hurtServer(level, drowned.damageSources().mobAttack(drowned), 20.0f);
                }
            }
        } else if (clock == 51) {
            DROWNED_SOUND_PLAYED.clear();
        }
    }

    private static void tickSpider(Spider spider, ServerLevel level, ResourceKey<Level> dim, long gameTime, int clock, ServerPlayer target, double distSqr) {
        if (clock == 1) {
            if (distSqr >= 4.0 && distSqr <= 25.0) {
                dashToward(spider, target);
                level.playSound(null, spider.getX(), spider.getY(), spider.getZ(), SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1.0f, 1.0f);
            }
        } else if (clock == 40 && distSqr <= 4.0) {
            BlockPos pos = target.blockPosition();
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.COBWEB.defaultBlockState(), 3);
                TEMP_WEBS.computeIfAbsent(dim, k -> new ArrayList<>()).add(new TempWeb(pos, gameTime + 60L));
                level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1.5, target.getZ(), 3, 0.1, 0.1, 0.1, 0.001);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 0.8f, 2.0f);
            }
        }
    }

    private static void tickPiglinBrute(PiglinBrute brute, ServerLevel level, ResourceKey<Level> dim, long gameTime, int clock, ServerPlayer target, double distSqr) {
        if (clock == 1) {
            if (distSqr >= 4.0 && distSqr <= 25.0) {
                dashToward(brute, target);
                level.playSound(null, brute.getX(), brute.getY(), brute.getZ(), SoundEvents.HOGLIN_ATTACK, SoundSource.HOSTILE, 1.0f, 1.2f);
            }
        } else if (clock == 50) {
            if (distSqr <= 2.25 * 2.25) {
                throwUpward(target, level, dim, gameTime);
            }
            AABB box = brute.getBoundingBox().inflate(2.25);
            for (WitherSkeleton ws : level.getEntitiesOfClass(WitherSkeleton.class, box, Entity::isAlive)) {
                throwUpward(ws, level, dim, gameTime);
            }
        }
    }

    private static void throwUpward(LivingEntity victim, ServerLevel level, ResourceKey<Level> dim, long gameTime) {
        victim.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 20, false, false));
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.0f, 1.075f);
        THROW_CLEARS.computeIfAbsent(dim, k -> new ArrayList<>()).add(new ScheduledClear(victim, gameTime + 7L));
    }

    private static void tickCreeper(Creeper creeper, MobStateComponent state, ServerLevel level, int clock, ServerPlayer target, double distSqr) {
        if (creeper instanceof NetherCreeperEntity) {
            if (clock == 10) {
                level.sendParticles(ParticleTypes.LAVA, creeper.getX(), creeper.getY() + 0.9, creeper.getZ(), 3, 0.25, 0.3, 0.25, 0.02);
            }
        } else if (creeper instanceof EndCreeperEntity) {
            if (clock == 15) {
                level.sendParticles(ParticleTypes.PORTAL, creeper.getX(), creeper.getY() + 1.0, creeper.getZ(), 8, 0.35, 0.45, 0.35, 0.1);
            } else if (clock == 55 && distSqr >= 12.25) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, creeper.getX(), creeper.getY() + 0.8, creeper.getZ(), 16, 0.35, 0.45, 0.35, 0.08);
                Vec3 look = Vec3.directionFromRotation(0.0f, target.getYRot()).normalize();
                double tx = target.getX() - look.x * 1.8;
                double ty = target.getY();
                double tz = target.getZ() - look.z * 1.8;
                creeper.snapTo(tx, ty, tz, creeper.getYRot(), creeper.getXRot());
                level.sendParticles(ParticleTypes.PORTAL, tx, ty + 0.8, tz, 20, 0.35, 0.45, 0.35, 0.1);
                level.playSound(null, tx, ty, tz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9f, 1.1f);
                if (creeper.distanceToSqr(target) <= 9.0) {
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                }
            }
        } else if (creeper instanceof IceCreeperEntity) {
            if (clock == 12) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, creeper.getX(), creeper.getY() + 0.9, creeper.getZ(), 4, 0.3, 0.4, 0.3, 0.02);
            }
        }
    }

    private static void tickBlaze(Blaze blaze, ServerLevel level, int clock, double distSqr) {
        if (clock == 45 && distSqr <= 3.5 * 3.5) {
            blaze.setDeltaMovement(0.0, 0.52, 0.0);
            blaze.syncVelocity = true;
            level.sendParticles(ParticleTypes.FLAME, blaze.getX(), blaze.getY() + 0.6, blaze.getZ(), 24, 0.5, 0.4, 0.5, 0.08);
            level.playSound(null, blaze.getX(), blaze.getY(), blaze.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.9f, 0.85f);
        }
    }

    private static void tickElderGuardian(ElderGuardian elder, MobStateComponent state, ServerLevel level) {
        int clock = state.getClock() + 1;
        if (clock >= 300) clock = 0;
        state.setClock(clock);

        if (clock == 0) {
            if (getNearestSurvivalPlayer(level, elder, 20.0) != null) {
                AABB nearBox = elder.getBoundingBox().inflate(6.0);
                boolean hasRegularGuardian = !level.getEntitiesOfClass(Guardian.class, nearBox,
                        g -> !(g instanceof ElderGuardian) && !isSummonedGuardian(g)).isEmpty();
                if (!hasRegularGuardian) {
                    int count = 2 + (level.getRandom().nextBoolean() ? 1 : 0) + (level.getRandom().nextBoolean() ? 1 : 0);
                    for (int i = 0; i < count; i++) {
                        summonMiniGuardian(elder, level);
                    }
                }
            }
        } else if (clock == 100) {
            List<ServerPlayer> candidates = getSurvivalPlayersInRange(level, elder, 45.0);
            if (!candidates.isEmpty()) {
                ServerPlayer victim = candidates.get(level.getRandom().nextInt(candidates.size()));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                if (level.getRandom().nextDouble() < 0.50) {
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
                }
                if (level.getRandom().nextDouble() < 0.25) {
                    victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 1));
                }
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY(), victim.getZ(), 50, 0.0, 0.0, 0.0, 0.75);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.0f, 0.7f);
            }
        } else if (clock == 200) {
            if (elder.getHealth() <= 120.0f) {
                elder.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 1));
            }
            AABB box = elder.getBoundingBox().inflate(30.0);
            for (Guardian g : level.getEntitiesOfClass(Guardian.class, box,
                    x -> !(x instanceof ElderGuardian) && isSummonedGuardian(x))) {
                killMiniGuardian(g, level);
            }
        }
    }

    private static void summonMiniGuardian(ElderGuardian elder, ServerLevel level) {
        Guardian g = EntityTypes.GUARDIAN.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (g == null) return;
        g.snapTo(elder.getX(), elder.getY(), elder.getZ(), elder.getYRot(), elder.getXRot());
        AttributeInstance hp = g.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(2.0);
        g.setHealth(2.0f);
        MobStateComponent gState = ModComponents.MOB_STATE.get(g);
        gState.setSummonedGuardian(true);
        gState.setUpgraded(true);
        if (level.addFreshEntity(g)) {
            level.sendParticles(ParticleTypes.SQUID_INK, elder.getX(), elder.getY(), elder.getZ(), 60, 1.0, 1.0, 1.0, 0.1);
            level.playSound(null, elder.getX(), elder.getY(), elder.getZ(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.5f, 0.9f);
        }
    }

    private static void tickSummonedGuardian(Guardian guardian, ServerLevel level) {
        AABB box = guardian.getBoundingBox().inflate(30.0);
        boolean hasElder = !level.getEntitiesOfClass(ElderGuardian.class, box, e -> e.isAlive() && !isBlacklisted(e)).isEmpty();
        if (!hasElder) {
            killMiniGuardian(guardian, level);
        }
    }

    private static void killMiniGuardian(Guardian guardian, ServerLevel level) {
        level.sendParticles(ParticleTypes.BUBBLE_POP, guardian.getX(), guardian.getY(), guardian.getZ(), 50, 0.0, 0.0, 0.0, 0.25);
        level.playSound(null, guardian.getX(), guardian.getY(), guardian.getZ(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
        guardian.discard();
    }

    private static void dashToward(Mob mob, ServerPlayer target) {
        Vec3 diff = target.position().subtract(mob.position());
        double horizLen = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        if (horizLen < 1.0e-4) return;
        mob.setDeltaMovement(diff.x / horizLen, 0.2, diff.z / horizLen);
        mob.fallDistance = -12.0f;
        mob.syncVelocity = true;
    }

    private static void tickTempWebs(ServerLevel level, ResourceKey<Level> dim, long gameTime) {
        List<TempWeb> webs = TEMP_WEBS.get(dim);
        if (webs == null || webs.isEmpty()) return;
        Iterator<TempWeb> it = webs.iterator();
        while (it.hasNext()) {
            TempWeb w = it.next();
            if (gameTime >= w.expireTick()) {
                if (level.getBlockState(w.pos()).is(Blocks.COBWEB)) {
                    level.setBlock(w.pos(), Blocks.AIR.defaultBlockState(), 3);
                }
                it.remove();
            }
        }
    }

    private static void tickThrowClears(ResourceKey<Level> dim, long gameTime) {
        List<ScheduledClear> list = THROW_CLEARS.get(dim);
        if (list == null || list.isEmpty()) return;
        Iterator<ScheduledClear> it = list.iterator();
        while (it.hasNext()) {
            ScheduledClear sc = it.next();
            if (gameTime >= sc.clearTick()) {
                if (sc.entity().isAlive()) {
                    sc.entity().removeEffect(MobEffects.LEVITATION);
                }
                it.remove();
            }
        }
    }

    private static ServerPlayer getNearestSurvivalPlayer(ServerLevel level, Entity origin, double maxDist) {
        double bestDistSqr = maxDist * maxDist;
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(origin);
            if (d <= bestDistSqr) {
                bestDistSqr = d;
                best = p;
            }
        }
        return best;
    }

    private static List<ServerPlayer> getSurvivalPlayersInRange(ServerLevel level, Entity origin, double maxDist) {
        double maxSqr = maxDist * maxDist;
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            if (p.distanceToSqr(origin) <= maxSqr) {
                out.add(p);
            }
        }
        return out;
    }
}
