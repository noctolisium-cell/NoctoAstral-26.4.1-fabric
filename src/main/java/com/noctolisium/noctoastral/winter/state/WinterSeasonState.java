package com.noctolisium.noctoastral.winter.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import com.noctolisium.noctoastral.entity.UpgradedMobsHandler;
import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.winter.thaw.WinterThawController;
import com.noctolisium.noctoastral.worldgen.biome.ExtremeWastelandBiome;
import com.noctolisium.noctoastral.winter.entity.FallingStarEntity;
import com.noctolisium.noctoastral.winter.item.YearShardItem;
import com.noctolisium.noctoastral.winter.network.WinterNetworking;
import com.noctolisium.noctoastral.winter.registry.WinterEntities;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.registry.WinterSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

public final class WinterSeasonState {
    private static final int MAX_WISHES = 100;
    public static volatile boolean snowEverywhere = true;
    public static volatile boolean auroraEnabled = true;
    public static volatile boolean thawActive = false;
    public static volatile boolean starfallActive = false;
    public static volatile int starfallTicksRemaining = 0;
    private static final ThreadLocal<Boolean> BYPASS_SNOW_OVERRIDE = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static volatile Set<Biome> overworldBiomes = null;
    private static volatile Thread clientThread = null;
    private static volatile boolean clientInOverworld = false;
    private static final Map<UUID, WinterSeasonState.PlayerCosmetics> COSMETICS = new ConcurrentHashMap<>();
    private static final List<WinterSeasonState.WishEntry> WISH_BOOK = new ArrayList<>();
    private static WinterSeasonState.WinterWorldData activeWorldData = null;
    private static int serverTickCounter = 0;
    private static int starfallSpawnCounter = 0;
    private static final SavedDataType<WinterSeasonState.WinterWorldData> DATA_TYPE = new SavedDataType<>(
        WinterModule.id("winter_season"),
        WinterSeasonState.WinterWorldData::new,
        WinterSeasonState.WinterWorldData.CODEC,
        DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private WinterSeasonState() {
    }

    public static boolean isSnowEverywhereEffective() {
        return snowEverywhere && !Boolean.TRUE.equals(BYPASS_SNOW_OVERRIDE.get());
    }

    public static void updateClientDimension(boolean inOverworld) {
        clientThread = Thread.currentThread();
        clientInOverworld = inOverworld;
    }

    public static boolean isSnowEverywhereEffectiveForBiome(Biome biome) {
        if (!isSnowEverywhereEffective() || thawActive || biome == null) {
            return false;
        }
        if (Thread.currentThread() == clientThread) {
            return clientInOverworld;
        }
        Set<Biome> owBiomes = overworldBiomes;
        if (owBiomes != null) {
            return owBiomes.contains(biome);
        }
        return clientInOverworld;
    }

    public static void loadFromServer(MinecraftServer server) {
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                Set<Biome> biomes = Collections.newSetFromMap(new IdentityHashMap<>());
                for (Holder<Biome> holder : overworld.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
                    if (holder.isBound()) {
                        biomes.add(holder.value());
                    }
                }
                overworldBiomes = Collections.unmodifiableSet(biomes);
                WinterSeasonState.WinterWorldData data = overworld.getDataStorage().computeIfAbsent(DATA_TYPE);
                activeWorldData = data;
                snowEverywhere = data.snowEverywhere;
                auroraEnabled = data.auroraEnabled;
                thawActive = data.thawActive;
                COSMETICS.clear();

                for (Entry<String, WinterSeasonState.PlayerCosmetics> entry : data.cosmetics.entrySet()) {
                    try {
                        COSMETICS.put(UUID.fromString(entry.getKey()), entry.getValue());
                    } catch (IllegalArgumentException var8) {
                    }
                }

                synchronized (WISH_BOOK) {
                    WISH_BOOK.clear();
                    WISH_BOOK.addAll(data.wishBook);
                }
            }
        }
    }

    public static void markDirty() {
        WinterSeasonState.WinterWorldData data = activeWorldData;
        if (data != null) {
            data.snowEverywhere = snowEverywhere;
            data.auroraEnabled = auroraEnabled;
            data.thawActive = thawActive;
            Map<String, WinterSeasonState.PlayerCosmetics> snapshot = new HashMap<>();

            for (Entry<UUID, WinterSeasonState.PlayerCosmetics> entry : COSMETICS.entrySet()) {
                snapshot.put(entry.getKey().toString(), entry.getValue());
            }

            data.cosmetics = snapshot;
            synchronized (WISH_BOOK) {
                data.wishBook = new ArrayList<>(WISH_BOOK);
            }

            data.setDirty();
        }
    }

    public static void onServerStopping(MinecraftServer server) {
        markDirty();
        activeWorldData = null;
        overworldBiomes = null;
        starfallActive = false;
        starfallTicksRemaining = 0;
        serverTickCounter = 0;
        starfallSpawnCounter = 0;
        COSMETICS.clear();
        synchronized (WISH_BOOK) {
            WISH_BOOK.clear();
        }
    }

    public static WinterSeasonState.PlayerCosmetics getCosmetics(UUID uuid) {
        return COSMETICS.getOrDefault(uuid, WinterSeasonState.PlayerCosmetics.DEFAULT);
    }

    public static void setCosmetics(UUID uuid, WinterSeasonState.PlayerCosmetics cosmetics) {
        COSMETICS.put(uuid, cosmetics);
        markDirty();
    }

    public static void addWish(String author, String text) {
        synchronized (WISH_BOOK) {
            if (WISH_BOOK.size() >= 100) {
                WISH_BOOK.removeFirst();
            }

            WISH_BOOK.add(new WinterSeasonState.WishEntry(author, text, System.currentTimeMillis()));
        }

        markDirty();
    }

    public static List<WinterSeasonState.WishEntry> getWishBook() {
        synchronized (WISH_BOOK) {
            return List.copyOf(WISH_BOOK);
        }
    }

    public static void setSnowEverywhere(boolean enabled) {
        snowEverywhere = enabled;
        if (enabled) {
            thawActive = false;
        }

        markDirty();
    }

    public static void setThawActive(boolean enabled) {
        thawActive = enabled;
        if (enabled) {
            snowEverywhere = false;
        }

        markDirty();
    }

    public static void setAuroraEnabled(boolean enabled) {
        auroraEnabled = enabled;
        markDirty();
    }

    public static void startStarfall(MinecraftServer server, int durationTicks) {
        starfallActive = true;
        auroraEnabled = true;
        starfallTicksRemaining = durationTicks;
        starfallSpawnCounter = 0;
        markDirty();
        ServerLevel overworld = server.overworld();
        if (overworld != null) {
            overworld.getWeatherData().setRaining(false);
            overworld.getWeatherData().setThundering(false);
            overworld.getWeatherData().setClearWeatherTime(Math.max(2400, durationTicks + 400));
        }
        try {
            server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(),
                "time set 18000"
            );
        } catch (Exception ignored) {
        }

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() == Level.OVERWORLD) {
                p.level().playSound(null, p.blockPosition(), WinterSounds.STARFALL_PRELUDE, SoundSource.AMBIENT, 0.95F, 1.0F);
                p.sendSystemMessage(Component.translatable("message.elayaplus_winter.starfall_start"));
            }

            WinterNetworking.syncToPlayer(p);
        }
    }

    public static void stopStarfall(MinecraftServer server) {
        starfallActive = false;
        starfallTicksRemaining = 0;
        starfallSpawnCounter = 0;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            WinterNetworking.syncToPlayer(p);
        }
    }



    public static boolean isNaturallySnowyBiome(ServerLevel level, BlockPos pos) {
        var biomeHolder = level.getBiome(pos);
        if (biomeHolder.is(ExtremeWastelandBiome.EXTREME_WASTELAND)
                || biomeHolder.unwrapKey().map(UpgradedMobsHandler.ICY_BIOMES::contains).orElse(false)) {
            return true;
        }
        BYPASS_SNOW_OVERRIDE.set(Boolean.TRUE);
        try {
            Biome biome = biomeHolder.value();
            return biome.coldEnoughToSnow(pos, level.getSeaLevel());
        } finally {
            BYPASS_SNOW_OVERRIDE.remove();
        }
    }

    public static WinterSeasonState.CleanupResult cleanupArea(ServerLevel level, BlockPos center, int radius) {
        int r = Math.max(8, Math.min(128, radius));
        int meltedSnow = 0;
        int meltedIce = 0;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= r * r) {
                    BlockPos xz = center.offset(dx, 0, dz);
                    if (level.isLoaded(xz)) {
                        BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING, xz);
                        if (level.canSeeSky(top) && !isNaturallySnowyBiome(level, top)) {
                            BlockState atTop = level.getBlockState(top);
                            BlockPos belowPos = top.below();
                            BlockState below = level.getBlockState(belowPos);
                            if (atTop.is(Blocks.SNOW)) {
                                level.setBlockAndUpdate(top, Blocks.AIR.defaultBlockState());
                                meltedSnow++;
                            }

                            if (below.is(Blocks.SNOW)) {
                                level.setBlockAndUpdate(belowPos, Blocks.AIR.defaultBlockState());
                                meltedSnow++;
                            } else if (below.is(Blocks.ICE) || below.is(Blocks.BRITTLE_ICE)) {
                                level.setBlockAndUpdate(belowPos, Blocks.WATER.defaultBlockState());
                                meltedIce++;
                            }
                        }
                    }
                }
            }
        }

        return new WinterSeasonState.CleanupResult(meltedSnow, meltedIce);
    }

    public static void tickServer(MinecraftServer server) {
        serverTickCounter++;
        ServerLevel overworld = server.overworld();
        if (overworld != null) {
            if (starfallActive) {
                starfallTicksRemaining--;
                starfallSpawnCounter++;
                // Удерживаем глубокую полночь на протяжении всего звездопада
                if (starfallSpawnCounter % 100 == 0) {
                    try {
                        server.getCommands().performPrefixedCommand(
                            server.createCommandSourceStack().withSuppressedOutput(),
                            "time set 18000"
                        );
                    } catch (Exception ignored) {
                    }
                }
                if (starfallSpawnCounter == 15 || starfallSpawnCounter % 55 == 0) {
                    spawnOverworldFallingStar(overworld);
                }

                if (starfallTicksRemaining % 120 == 0 && starfallTicksRemaining > 40) {
                    for (ServerPlayer p : overworld.players()) {
                        overworld.playSound(null, p.blockPosition(), WinterSounds.STARFALL_AMBIENT, SoundSource.AMBIENT, 0.75F, 1.0F);
                    }
                }

                if (starfallTicksRemaining <= 0) {
                    starfallActive = false;
                    starfallSpawnCounter = 0;

                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        if (p.level().dimension() == Level.OVERWORLD) {
                            p.level().playSound(null, p.blockPosition(), WinterSounds.STARFALL_FINALE, SoundSource.AMBIENT, 0.9F, 1.0F);
                            p.sendSystemMessage(Component.translatable("message.elayaplus_winter.starfall_end"));
                        }

                        WinterNetworking.syncToPlayer(p);
                    }
                }
            }

            if (snowEverywhere && serverTickCounter % 20 == 0) {
                for (ServerPlayer p : overworld.players()) {
                    if (!p.isSpectator()) {
                        AABB box = p.getBoundingBox().inflate(28.0, 10.0, 28.0);

                        for (Mob mob : overworld.getEntitiesOfClass(Mob.class, box)) {
                            if (mob.getNavigation().isInProgress()) {
                                BlockPos feet = mob.blockPosition();
                                BlockState atFeet = overworld.getBlockState(feet);
                                if (atFeet.is(Blocks.SNOW) && (Integer)atFeet.getValue(SnowLayerBlock.LAYERS) >= 2) {
                                    overworld.setBlockAndUpdate(feet, Blocks.SNOW.defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }

            if (thawActive && !snowEverywhere) {
                WinterThawController.tickGentleThaw(overworld);
            } else if (snowEverywhere) {
                boolean snowing = overworld.isRaining();
                int interval = snowing ? 4 : 10;
                int samples = snowing ? 14 : 8;
                if (serverTickCounter % interval == 0) {
                    RandomSource rng = overworld.getRandom();
                    BlockPos.MutableBlockPos samplePos = new BlockPos.MutableBlockPos();
                    BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();
                    BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();

                    for (ServerPlayer pxx : overworld.players()) {
                        if (!pxx.isSpectator()) {
                            int px = pxx.getBlockX();
                            int py = pxx.getBlockY();
                            int pz = pxx.getBlockZ();
                            for (int sx = 0; sx < samples; sx++) {
                                int x = px + rng.nextInt(57) - 28;
                                int z = pz + rng.nextInt(57) - 28;
                                samplePos.set(x, py, z);
                                if (overworld.isLoaded(samplePos)) {
                                    int topY = overworld.getHeight(Types.MOTION_BLOCKING, x, z);
                                    samplePos.set(x, topY, z);
                                    if (overworld.canSeeSky(samplePos) && overworld.getBrightness(LightLayer.BLOCK, samplePos) < 10) {
                                        belowPos.set(x, topY - 1, z);
                                        BlockState atTop = overworld.getBlockState(samplePos);
                                        BlockState below = overworld.getBlockState(belowPos);
                                        if (below.getBlock() instanceof LiquidBlock
                                            && overworld.getFluidState(belowPos).isSourceOfType(Fluids.WATER)
                                            && overworld.getBrightness(LightLayer.BLOCK, belowPos) < 10) {
                                            boolean touchingBank = isTouchingSolidBank(overworld, belowPos, neighborPos);
                                            boolean touchingIce = isTouchingIce(overworld, belowPos, neighborPos);
                                            boolean channelWater = isRiverChannelWater(overworld, belowPos, neighborPos);
                                            float freezeChance = snowing
                                                ? (!touchingBank && !touchingIce ? 0.45F : 0.9F)
                                                : (!touchingBank && !touchingIce ? 0.18F : 0.45F);
                                            if (rng.nextFloat() < freezeChance) {
                                                boolean useBrittle = !touchingBank && channelWater && (isBrittleZone(belowPos) || rng.nextFloat() < 0.45F);
                                                BlockState iceState = useBrittle ? Blocks.BRITTLE_ICE.defaultBlockState() : Blocks.ICE.defaultBlockState();
                                                overworld.setBlockAndUpdate(belowPos, iceState);
                                            }
                                        } else if (below.is(Blocks.ICE)
                                            && atTop.isAir()
                                            && !isTouchingSolidBank(overworld, belowPos, neighborPos)
                                            && isRiverChannelWater(overworld, belowPos, neighborPos)
                                            && isBrittleZone(belowPos)
                                            && rng.nextFloat() < (snowing ? 0.65F : 0.4F)) {
                                            overworld.setBlockAndUpdate(belowPos, Blocks.BRITTLE_ICE.defaultBlockState());
                                        } else if (!below.is(Blocks.DIRT_PATH) && !below.is(Blocks.FARMLAND)) {
                                            if (below.is(Blocks.SNOW)) {
                                                int layers = (Integer)below.getValue(SnowLayerBlock.LAYERS);
                                                if (layers < 3 && rng.nextFloat() < (snowing ? 0.5F : 0.18F)) {
                                                    overworld.setBlockAndUpdate(belowPos, (BlockState)below.setValue(SnowLayerBlock.LAYERS, layers + 1));
                                                }
                                            } else if (atTop.is(Blocks.SNOW)) {
                                                int layers = (Integer)atTop.getValue(SnowLayerBlock.LAYERS);
                                                if (layers < 3 && rng.nextFloat() < (snowing ? 0.6F : 0.22F)) {
                                                    overworld.setBlockAndUpdate(samplePos, (BlockState)atTop.setValue(SnowLayerBlock.LAYERS, layers + 1));
                                                }
                                            } else if (atTop.isAir()
                                                && below.isFaceSturdy(overworld, belowPos, Direction.UP)
                                                && !below.is(Blocks.ICE)
                                                && !below.is(Blocks.BRITTLE_ICE)
                                                && !below.is(Blocks.PACKED_ICE)
                                                && !below.is(Blocks.BLUE_ICE)
                                                && !below.is(Blocks.MAGMA_BLOCK)
                                                && Blocks.SNOW.defaultBlockState().canSurvive(overworld, samplePos)
                                                && rng.nextFloat() < (snowing ? 0.75F : 0.25F)) {
                                                overworld.setBlockAndUpdate(samplePos, Blocks.SNOW.defaultBlockState());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static final YearShardItem.Element[] FALLING_STAR_ELEMENTS = new YearShardItem.Element[]{
        YearShardItem.Element.FLAME, YearShardItem.Element.TIDE, YearShardItem.Element.ECHO, YearShardItem.Element.STORM
    };

    private static void spawnOverworldFallingStar(ServerLevel overworld) {
        List<ServerPlayer> players = overworld.players();
        if (!players.isEmpty()) {
            ServerPlayer target = players.get(overworld.getRandom().nextInt(players.size()));
            if (!target.isSpectator()) {
                RandomSource rng = overworld.getRandom();
                double dx = (rng.nextDouble() - 0.5) * 44.0;
                double dz = (rng.nextDouble() - 0.5) * 44.0;
                FallingStarEntity star = new FallingStarEntity(WinterEntities.FALLING_STAR, overworld);
                star.setPos(target.getX() + dx, Math.min((double)(overworld.getMaxY() - 8), target.getY() + 48.0), target.getZ() + dz);
                star.setDeltaMovement((rng.nextDouble() - 0.5) * 0.35, -0.82, (rng.nextDouble() - 0.5) * 0.35);
                star.setElement(FALLING_STAR_ELEMENTS[rng.nextInt(FALLING_STAR_ELEMENTS.length)]);
                overworld.addFreshEntity(star);
            }
        }
    }

    private static boolean isTouchingSolidBank(ServerLevel level, BlockPos waterPos, BlockPos.MutableBlockPos scratch) {
        for (Direction dir : Plane.HORIZONTAL) {
            scratch.setWithOffset(waterPos, dir);
            BlockState ns = level.getBlockState(scratch);
            if (!level.getFluidState(scratch).isSourceOfType(Fluids.WATER)
                && !ns.is(Blocks.ICE)
                && !ns.is(Blocks.BRITTLE_ICE)
                && !ns.is(Blocks.PACKED_ICE)
                && !ns.isAir()) {
                return true;
            }
        }

        return false;
    }

    private static boolean isTouchingIce(ServerLevel level, BlockPos waterPos, BlockPos.MutableBlockPos scratch) {
        for (Direction dir : Plane.HORIZONTAL) {
            scratch.setWithOffset(waterPos, dir);
            BlockState ns = level.getBlockState(scratch);
            if (ns.is(Blocks.ICE) || ns.is(Blocks.BRITTLE_ICE) || ns.is(Blocks.PACKED_ICE)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isRiverChannelWater(ServerLevel level, BlockPos surfacePos, BlockPos.MutableBlockPos scratch) {
        scratch.set(surfacePos.getX(), surfacePos.getY() - 1, surfacePos.getZ());
        return level.getFluidState(scratch).is(Fluids.WATER);
    }

    private static boolean isBrittleZone(BlockPos pos) {
        double wave = Math.sin(pos.getX() * 0.28 + pos.getZ() * 0.19) + Math.cos(pos.getZ() * 0.31 - pos.getX() * 0.14);
        return wave > 0.15;
    }

    public record CleanupResult(int meltedSnow, int meltedIce) {
    }

    public record PlayerCosmetics(String auraId, String trailId, boolean frostBreath, boolean frostVignette) {
        public static final WinterSeasonState.PlayerCosmetics DEFAULT = new WinterSeasonState.PlayerCosmetics("none", "none", true, true);
        public static final Codec<WinterSeasonState.PlayerCosmetics> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.STRING.optionalFieldOf("auraId", "none").forGetter(WinterSeasonState.PlayerCosmetics::auraId),
                    Codec.STRING.optionalFieldOf("trailId", "none").forGetter(WinterSeasonState.PlayerCosmetics::trailId),
                    Codec.BOOL.optionalFieldOf("frostBreath", true).forGetter(WinterSeasonState.PlayerCosmetics::frostBreath),
                    Codec.BOOL.optionalFieldOf("frostVignette", true).forGetter(WinterSeasonState.PlayerCosmetics::frostVignette)
                )
                .apply(instance, WinterSeasonState.PlayerCosmetics::new)
        );
    }

    public static final class WinterWorldData extends SavedData {
        public static final Codec<WinterSeasonState.WinterWorldData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.BOOL.optionalFieldOf("snowEverywhere", true).forGetter(d -> d.snowEverywhere),
                    Codec.BOOL.optionalFieldOf("auroraEnabled", true).forGetter(d -> d.auroraEnabled),
                    Codec.BOOL.optionalFieldOf("thawActive", false).forGetter(d -> d.thawActive),
                    Codec.unboundedMap(Codec.STRING, WinterSeasonState.PlayerCosmetics.CODEC)
                        .optionalFieldOf("cosmetics", Map.of())
                        .forGetter(d -> d.cosmetics),
                    WinterSeasonState.WishEntry.CODEC.listOf().optionalFieldOf("wishBook", List.of()).forGetter(d -> d.wishBook)
                )
                .apply(instance, WinterSeasonState.WinterWorldData::new)
        );
        boolean snowEverywhere;
        boolean auroraEnabled;
        boolean thawActive;
        Map<String, WinterSeasonState.PlayerCosmetics> cosmetics;
        List<WinterSeasonState.WishEntry> wishBook;

        public WinterWorldData() {
            this(true, true, false, Map.of(), List.of());
        }

        public WinterWorldData(
            boolean snowEverywhere,
            boolean auroraEnabled,
            boolean thawActive,
            Map<String, WinterSeasonState.PlayerCosmetics> cosmetics,
            List<WinterSeasonState.WishEntry> wishBook
        ) {
            this.snowEverywhere = snowEverywhere;
            this.auroraEnabled = auroraEnabled;
            this.thawActive = thawActive;
            this.cosmetics = new HashMap<>(cosmetics);
            this.wishBook = new ArrayList<>(wishBook);
        }
    }

    public record WishEntry(String author, String message, long timestamp) {
        public static final Codec<WinterSeasonState.WishEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.STRING.optionalFieldOf("author", "").forGetter(WinterSeasonState.WishEntry::author),
                    Codec.STRING.optionalFieldOf("message", "").forGetter(WinterSeasonState.WishEntry::message),
                    Codec.LONG.optionalFieldOf("timestamp", 0L).forGetter(WinterSeasonState.WishEntry::timestamp)
                )
                .apply(instance, WinterSeasonState.WishEntry::new)
        );
    }
}
