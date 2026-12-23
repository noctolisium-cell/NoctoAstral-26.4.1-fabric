package com.noctolisium.noctostarsiege.worldgen.event;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.item.ModItems;
import com.noctolisium.noctostarsiege.worldgen.biome.ExtremeWastelandBiome;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Spawns Heart of the Storm near the center of each Extreme Wasteland biome
 * in the style of Draconic Evolution's Dragon Heart, persists it across restarts
 * and item-clearing effects until picked up, and applies powder-snow-like freezing
 * to players inside that biome until its Heart of the Storm is collected.
 */
public final class StormHeartManager {
    private static final String STORM_HEART_TAG = "noctostarsiege.storm_heart";
    private static final String REGION_TAG_PREFIX = "noctostarsiege.storm_region:";
    private static final Identifier DATA_ID = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "storm_hearts");
    private static final long BIOME_CLAIM_RADIUS = 400L;
    private static final long BIOME_CLAIM_RADIUS_SQR = BIOME_CLAIM_RADIUS * BIOME_CLAIM_RADIUS;

    private static final Set<ItemEntity> FLOATING_HEARTS = Collections.newSetFromMap(new IdentityHashMap<>());

    private StormHeartManager() {}

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && isStormHeartEntity(item)) {
                reinforceHeartEntity(item);
                FLOATING_HEARTS.add(item);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item) {
                FLOATING_HEARTS.remove(item);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FLOATING_HEARTS.clear());
        ServerTickEvents.END_LEVEL_TICK.register(StormHeartManager::onEndLevelTick);
    }

    private static boolean isStormHeartEntity(ItemEntity item) {
        return item.entityTags().contains(STORM_HEART_TAG)
                && item.getItem().is(ModItems.HEART_OF_THE_STORM);
    }

    /**
     * Re-applies all immortality/hover flags on spawn and after every chunk reload or server restart.
     * Uses setNeverPickUp() so vanilla playerTouch cannot bypass our collection tracking;
     * walk-up pickup is handled cleanly in tickFloatingHearts().
     */
    private static void reinforceHeartEntity(ItemEntity heart) {
        heart.setNoGravity(true);
        heart.setPermanentlyInvulnerable(true);
        heart.setUnlimitedLifetime();
        heart.setGlowingTag(true);
        heart.setNeverPickUp();
    }

    private static long regionKeyFor(BlockPos pos) {
        return ChunkPos.pack(pos.getX() >> 7, pos.getZ() >> 7);
    }

    private static Long extractRegionKey(ItemEntity heart) {
        for (String tag : heart.entityTags()) {
            if (tag.startsWith(REGION_TAG_PREFIX)) {
                try {
                    return Long.parseLong(tag.substring(REGION_TAG_PREFIX.length()));
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static void onEndLevelTick(ServerLevel level) {
        long gameTime = level.getGameTime();

        tickFloatingHearts(level, gameTime);

        if (level.dimension() != Level.OVERWORLD) {
            return;
        }

        StormHeartData data = null;
        boolean checkSpawns = (gameTime % 20L) == 0L;
        boolean checkRecovery = (gameTime % 40L) == 0L;

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            BlockPos playerPos = player.blockPosition();
            if (!level.getBiome(playerPos).is(ExtremeWastelandBiome.EXTREME_WASTELAND)) {
                continue;
            }

            if (data == null) {
                data = level.getDataStorage().computeIfAbsent(StormHeartData.TYPE);
            }

            // Once Primordial Ice is collected in this biome patch, never spawn or freeze here again
            if (data.isBiomeCollected(playerPos)) {
                continue;
            }

            Map.Entry<Long, BlockPos> activeEntry = data.findActiveNear(playerPos);
            boolean hasActiveHeart = activeEntry != null;

            // Spawn the Storm Heart near the biome center on first visit
            if (checkSpawns && !hasActiveHeart) {
                BlockPos centerPos = findBiomeCenterSpawnPos(level, playerPos);
                if (!data.isBiomeCollected(centerPos) && data.findActiveNear(centerPos) == null) {
                    long centerRegionKey = regionKeyFor(centerPos);
                    data.markSpawned(centerRegionKey, centerPos);
                    spawnDraconicStyleHeart(level, centerPos, centerRegionKey, true);
                    hasActiveHeart = true;
                }
            } else if (checkRecovery && activeEntry != null) {
                // Guarantee the Heart survives server restarts, ClearLag, or /kill @e[type=item]
                long activeKey = activeEntry.getKey();
                BlockPos savedPos = activeEntry.getValue();
                if (savedPos != null && level.isLoaded(savedPos) && !isHeartPresentInRegion(level, savedPos, activeKey)) {
                    spawnDraconicStyleHeart(level, savedPos, activeKey, false);
                }
            }

            // Apply powder-snow-like freezing to players ONLY inside a biome with an uncollected Storm Heart
            if (!player.isCreative() && hasActiveHeart && player.canFreeze()) {
                player.setIsInPowderSnow(true);
                int maxFreeze = player.getTicksRequiredToFreeze() + 20;
                if (player.getTicksFrozen() < maxFreeze) {
                    player.setTicksFrozen(Math.min(maxFreeze, player.getTicksFrozen() + 2));
                }
            }
        }
    }

    private static boolean isHeartPresentInRegion(ServerLevel level, BlockPos savedPos, long regionKey) {
        for (ItemEntity heart : FLOATING_HEARTS) {
            if (heart.level() == level && heart.isAlive() && !heart.isRemoved()) {
                Long key = extractRegionKey(heart);
                if (key != null && key == regionKey) {
                    return true;
                }
            }
        }
        AABB searchBox = new AABB(savedPos).inflate(16.0);
        List<ItemEntity> found = level.getEntitiesOfClass(ItemEntity.class, searchBox, item -> {
            if (!item.isAlive() || !isStormHeartEntity(item)) return false;
            Long key = extractRegionKey(item);
            return key != null && key == regionKey;
        });
        if (!found.isEmpty()) {
            for (ItemEntity item : found) {
                reinforceHeartEntity(item);
                FLOATING_HEARTS.add(item);
            }
            return true;
        }
        return false;
    }

    /**
     * Estimates the geometric center of the current Extreme Wasteland patch by sampling
     * around the player's position, then snaps to the nearest loaded wasteland surface near that center.
     */
    private static BlockPos findBiomeCenterSpawnPos(ServerLevel level, BlockPos origin) {
        long sumX = 0L;
        long sumZ = 0L;
        int count = 0;

        int sampleY = Math.max(origin.getY(), level.getSeaLevel() + 4);
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int dx = -96; dx <= 96; dx += 16) {
            for (int dz = -96; dz <= 96; dz += 16) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                probe.set(x, sampleY, z);
                if (level.getBiome(probe).is(ExtremeWastelandBiome.EXTREME_WASTELAND)) {
                    sumX += x;
                    sumZ += z;
                    count++;
                }
            }
        }

        int targetX = count > 0 ? (int) (sumX / count) : origin.getX();
        int targetZ = count > 0 ? (int) (sumZ / count) : origin.getZ();

        // Step from centroid back toward origin if the centroid chunk is unloaded or slightly outside wasteland
        for (int step = 0; step <= 4; step++) {
            double t = step / 4.0;
            int x = (int) Math.round(targetX + (origin.getX() - targetX) * t);
            int z = (int) Math.round(targetZ + (origin.getZ() - targetZ) * t);
            probe.set(x, sampleY, z);
            if (level.isLoaded(probe) && level.getBiome(probe).is(ExtremeWastelandBiome.EXTREME_WASTELAND)) {
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                return new BlockPos(x, Math.max(surfaceY, level.getSeaLevel()) + 1, z);
            }
        }

        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ());
        return new BlockPos(origin.getX(), Math.max(surfaceY, level.getSeaLevel()) + 1, origin.getZ());
    }

    private static void spawnDraconicStyleHeart(ServerLevel level, BlockPos pos, long regionKey, boolean initialArrival) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.35;
        double z = pos.getZ() + 0.5;

        if (initialArrival) {
            LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.snapTo(x, y - 1.0, z, 0.0f, 0.0f);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }

        ItemEntity heart = new ItemEntity(level, x, y, z, new ItemStack(ModItems.HEART_OF_THE_STORM), 0.0, 0.0, 0.0);
        reinforceHeartEntity(heart);
        heart.addTag(STORM_HEART_TAG);
        heart.addTag(REGION_TAG_PREFIX + regionKey);
        heart.setDeltaMovement(Vec3.ZERO);

        if (level.addFreshEntity(heart)) {
            FLOATING_HEARTS.add(heart);
        }

        if (initialArrival) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 48, 1.2, 1.2, 1.2, 0.15);
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 32, 0.9, 0.9, 0.9, 0.08);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 24, 0.8, 0.8, 0.8, 0.06);
            level.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.4f, 0.9f);
            level.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 1.2f, 1.2f);
        }
    }

    private static void markHeartCollected(ServerLevel level, ItemEntity heart) {
        BlockPos heartPos = heart.blockPosition();
        Long regionKey = extractRegionKey(heart);
        if (regionKey == null) {
            regionKey = regionKeyFor(heartPos);
        }
        StormHeartData data = level.getDataStorage().computeIfAbsent(StormHeartData.TYPE);
        if (data.markCollected(regionKey, heartPos)) {
            level.playSound(null, heart.getX(), heart.getY(), heart.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 1.0f, 1.2f);
        }
    }

    private static void tickFloatingHearts(ServerLevel level, long gameTime) {
        if (FLOATING_HEARTS.isEmpty()) return;
        boolean hasAnyInLevel = false;
        for (ItemEntity heart : FLOATING_HEARTS) {
            if (heart.level() == level) {
                hasAnyInLevel = true;
                break;
            }
        }
        if (!hasAnyInLevel) return;

        for (ItemEntity heart : new ArrayList<>(FLOATING_HEARTS)) {
            if (heart.level() != level) continue;

            if (heart.isRemoved() || !heart.isAlive() || !isStormHeartEntity(heart)) {
                // Do NOT mark collected here — if ClearLag or /kill removed it, recovery will restore it.
                FLOATING_HEARTS.remove(heart);
                continue;
            }

            // Continuously enforce immortality & no-despawn
            heart.setNoGravity(true);
            heart.setUnlimitedLifetime();

            // Walk-up magnetic pickup just like Draconic Evolution's Dragon Heart
            ServerPlayer nearest = null;
            double bestDistSqr = 3.5 * 3.5;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || !player.isAlive()) continue;
                double dSqr = player.distanceToSqr(heart.getX(), heart.getY(), heart.getZ());
                if (dSqr < bestDistSqr) {
                    bestDistSqr = dSqr;
                    nearest = player;
                }
            }

            if (nearest != null && heart.tickCount >= 20) {
                if (bestDistSqr <= 1.8 * 1.8) {
                    ItemStack stack = heart.getItem().copy();
                    int count = stack.getCount();
                    if (nearest.getInventory().add(stack)) {
                        nearest.take(heart, count);
                        level.playSound(null, nearest.getX(), nearest.getY(), nearest.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, heart.getX(), heart.getY() + 0.3, heart.getZ(), 24, 0.5, 0.5, 0.5, 0.12);
                        markHeartCollected(level, heart);
                        FLOATING_HEARTS.remove(heart);
                        heart.discard();
                        continue;
                    }
                } else {
                    Vec3 pull = new Vec3(
                            nearest.getX() - heart.getX(),
                            (nearest.getY() + 1.0) - heart.getY(),
                            nearest.getZ() - heart.getZ()
                    ).normalize().scale(0.18);
                    heart.setDeltaMovement(pull);
                }
            } else {
                double bob = Math.sin(gameTime * 0.08) * 0.015;
                heart.setDeltaMovement(0.0, bob, 0.0);
            }

            if ((gameTime & 1L) == 0L) {
                double cx = heart.getX();
                double cy = heart.getY() + 0.35;
                double cz = heart.getZ();
                double angle = gameTime * 0.18;
                double radius = 0.85;

                for (int arm = 0; arm < 2; arm++) {
                    double a = angle + arm * Math.PI;
                    double px = cx + Math.cos(a) * radius;
                    double pz = cz + Math.sin(a) * radius;
                    double py = cy + Math.sin(angle * 0.7 + arm * Math.PI) * 0.25;
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 1, 0.03, 0.03, 0.03, 0.01);
                }

                if ((gameTime % 6L) == 0L) {
                    double b = -angle * 1.3;
                    level.sendParticles(
                            ParticleTypes.END_ROD,
                            cx + Math.cos(b) * 0.45,
                            cy + 0.1,
                            cz + Math.sin(b) * 0.45,
                            1, 0.02, 0.05, 0.02, 0.01
                    );
                }
                if ((gameTime % 10L) == 0L) {
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 2, 0.25, 0.25, 0.25, 0.01);
                }
            }
        }
    }

    public static final class StormHeartData extends SavedData {
        private static final Codec<StormHeartData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.listOf().optionalFieldOf("spawned", List.of()).forGetter(d -> new ArrayList<>(d.spawnedRegions)),
                Codec.LONG.listOf().optionalFieldOf("collected", List.of()).forGetter(d -> new ArrayList<>(d.collectedRegions)),
                Codec.unboundedMap(Codec.STRING, BlockPos.CODEC).optionalFieldOf("active_positions", Map.of()).forGetter(StormHeartData::encodePositions),
                BlockPos.CODEC.listOf().optionalFieldOf("collected_positions", List.of()).forGetter(d -> new ArrayList<>(d.collectedPositions))
        ).apply(instance, StormHeartData::new));

        public static final SavedDataType<StormHeartData> TYPE = new SavedDataType<>(
                DATA_ID,
                StormHeartData::new,
                CODEC,
                null
        );

        private final Set<Long> spawnedRegions;
        private final Set<Long> collectedRegions;
        private final Map<Long, BlockPos> activePositions;
        private final List<BlockPos> collectedPositions;

        public StormHeartData() {
            this.spawnedRegions = new HashSet<>();
            this.collectedRegions = new HashSet<>();
            this.activePositions = new HashMap<>();
            this.collectedPositions = new ArrayList<>();
        }

        private StormHeartData(List<Long> spawned, List<Long> collected, Map<String, BlockPos> encodedPos, List<BlockPos> collectedPos) {
            this.spawnedRegions = new HashSet<>(spawned);
            this.collectedRegions = new HashSet<>(collected);
            this.activePositions = new HashMap<>();
            this.collectedPositions = new ArrayList<>(collectedPos);
            for (Map.Entry<String, BlockPos> entry : encodedPos.entrySet()) {
                try {
                    long key = Long.parseLong(entry.getKey());
                    BlockPos pos = entry.getValue();
                    if (!this.collectedRegions.contains(key) && !isPosWithinRadius(pos, this.collectedPositions)) {
                        this.activePositions.put(key, pos);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        private Map<String, BlockPos> encodePositions() {
            Map<String, BlockPos> out = new HashMap<>();
            for (Map.Entry<Long, BlockPos> entry : activePositions.entrySet()) {
                out.put(Long.toString(entry.getKey()), entry.getValue());
            }
            return out;
        }

        private static boolean isWithinXZ(BlockPos a, BlockPos b) {
            long dx = (long) a.getX() - b.getX();
            long dz = (long) a.getZ() - b.getZ();
            return dx * dx + dz * dz <= BIOME_CLAIM_RADIUS_SQR;
        }

        private static boolean isPosWithinRadius(BlockPos target, List<BlockPos> positions) {
            for (BlockPos p : positions) {
                if (isWithinXZ(target, p)) {
                    return true;
                }
            }
            return false;
        }

        public boolean isBiomeCollected(BlockPos pos) {
            if (isPosWithinRadius(pos, collectedPositions)) {
                return true;
            }
            // Backward compatibility for worlds saved before collected_positions existed
            int rx = pos.getX() >> 7;
            int rz = pos.getZ() >> 7;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (collectedRegions.contains(ChunkPos.pack(rx + dx, rz + dz))) {
                        return true;
                    }
                }
            }
            return false;
        }

        public Map.Entry<Long, BlockPos> findActiveNear(BlockPos pos) {
            for (Map.Entry<Long, BlockPos> entry : activePositions.entrySet()) {
                if (isWithinXZ(pos, entry.getValue())) {
                    return entry;
                }
            }
            return null;
        }

        public void markSpawned(long regionKey, BlockPos pos) {
            spawnedRegions.add(regionKey);
            activePositions.put(regionKey, pos.immutable());
            setDirty();
        }

        public boolean markCollected(long regionKey, BlockPos heartPos) {
            boolean changed = collectedRegions.add(regionKey);
            BlockPos anchor = activePositions.remove(regionKey);
            if (anchor != null) {
                changed = true;
            } else {
                anchor = heartPos.immutable();
            }
            if (!isPosWithinRadius(anchor, collectedPositions)) {
                collectedPositions.add(anchor);
                changed = true;
            }
            if (!isWithinXZ(anchor, heartPos) && !isPosWithinRadius(heartPos, collectedPositions)) {
                collectedPositions.add(heartPos.immutable());
                changed = true;
            }
            // Clean up any duplicate active entries inside the same biome patch
            List<Long> duplicateKeys = new ArrayList<>();
            for (Map.Entry<Long, BlockPos> entry : activePositions.entrySet()) {
                if (isWithinXZ(anchor, entry.getValue()) || isWithinXZ(heartPos, entry.getValue())) {
                    duplicateKeys.add(entry.getKey());
                }
            }
            for (Long dup : duplicateKeys) {
                activePositions.remove(dup);
                collectedRegions.add(dup);
                changed = true;
            }
            if (changed) {
                setDirty();
            }
            return changed;
        }
    }
}
