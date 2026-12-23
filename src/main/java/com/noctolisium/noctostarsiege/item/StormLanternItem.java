package com.noctolisium.noctostarsiege.item;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Storm Lantern (Фонарь первородного льда):
 * On activation (offhand right-click):
 * - Inflicts Slowness V on the owner for 30 seconds (600 ticks).
 * - Projects a 42-block dynamic localized snowstorm (forced snow regardless of biome)
 *   and freezing aura around the owner for 30 seconds:
 *   - 42..30 blocks: Freezing I (amplifier 0)
 *   - 30..20 blocks: Freezing II (amplifier 1)
 *   - 20..10 blocks: Freezing III (amplifier 2)
 *   - 10..0 blocks:  Freezing V (amplifier 4)
 */
public final class StormLanternItem extends Item {
    public static final int DURATION_TICKS = 600; // 30 seconds
    public static final double STORM_RADIUS = 42.0;
    private static final double STORM_RADIUS_SQR = STORM_RADIUS * STORM_RADIUS;
    private static final int FADE_IN_TICKS = 15;
    private static final int FADE_OUT_TICKS = 30;

    private static final Map<UUID, ActiveStormData> ACTIVE_STORMS = new HashMap<>();
    private static boolean registered = false;

    private static final class ActiveStormData {
        int remainingTicks;
        ResourceKey<Level> dimension;

        ActiveStormData(int remainingTicks, ResourceKey<Level> dimension) {
            this.remainingTicks = remainingTicks;
            this.dimension = dimension;
        }
    }

    public record StormEntry(UUID ownerId, double x, double y, double z, float radius, float intensity) {
    }

    public record StormSyncPayload(List<StormEntry> storms) implements CustomPacketPayload {
        public static final Type<StormSyncPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "storm_lantern_sync"));

        public static final StreamCodec<FriendlyByteBuf, StormSyncPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.storms().size());
                    for (StormEntry entry : payload.storms()) {
                        buf.writeUUID(entry.ownerId());
                        buf.writeDouble(entry.x());
                        buf.writeDouble(entry.y());
                        buf.writeDouble(entry.z());
                        buf.writeFloat(entry.radius());
                        buf.writeFloat(entry.intensity());
                    }
                },
                buf -> {
                    int count = Math.min(buf.readVarInt(), 64);
                    List<StormEntry> list = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        list.add(new StormEntry(
                                buf.readUUID(),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readFloat(),
                                buf.readFloat()
                        ));
                    }
                    return new StormSyncPayload(list);
                }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public StormLanternItem(Properties properties) {
        super(properties);
    }

    public static void register() {
        if (registered) return;
        registered = true;
        PayloadTypeRegistry.clientboundPlay().register(StormSyncPayload.TYPE, StormSyncPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(StormLanternItem::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE_STORMS.clear());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            server.execute(() -> syncLevelToPlayer(server, player.level(), player));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            ActiveStormData removed = ACTIVE_STORMS.remove(id);
            if (removed != null) {
                server.execute(() -> {
                    ServerLevel level = server.getLevel(removed.dimension);
                    if (level != null) {
                        syncLevel(server, level);
                    }
                });
            }
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.OFF_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            // Slowness V (amplifier 4) for 30 seconds on the owner
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DURATION_TICKS, 4, false, true, true));
            serverPlayer.getCooldowns().addCooldown(stack, DURATION_TICKS);
            ACTIVE_STORMS.put(serverPlayer.getUUID(), new ActiveStormData(DURATION_TICKS, serverLevel.dimension()));

            // Immediate first pulse + dramatic activation FX
            applyStormPulse(serverLevel, serverPlayer);
            double x = serverPlayer.getX();
            double y = serverPlayer.getY() + 1.0;
            double z = serverPlayer.getZ();
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 60, 2.5, 1.5, 2.5, 0.12);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 40, 2.0, 1.2, 2.0, 0.15);
            serverLevel.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.2f, 1.1f);
            serverLevel.playSound(null, x, y, z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 0.85f);

            syncLevel(serverLevel.getServer(), serverLevel);
        }

        return InteractionResult.SUCCESS;
    }

    private static float computeIntensity(int remainingTicks) {
        int elapsed = DURATION_TICKS - remainingTicks;
        float fadeIn = elapsed < FADE_IN_TICKS ? Math.max(0.2f, (float) elapsed / FADE_IN_TICKS) : 1.0f;
        float fadeOut = remainingTicks < FADE_OUT_TICKS ? Math.max(0.0f, (float) remainingTicks / FADE_OUT_TICKS) : 1.0f;
        return Math.min(fadeIn, fadeOut);
    }

    private static void onServerTick(MinecraftServer server) {
        if (ACTIVE_STORMS.isEmpty()) return;

        Set<ResourceKey<Level>> dirtyDimensions = new HashSet<>();
        boolean periodicSync = (server.getTickCount() % 10) == 0;

        Iterator<Map.Entry<UUID, ActiveStormData>> it = ACTIVE_STORMS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ActiveStormData> entry = it.next();
            ActiveStormData data = entry.getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            int remaining = data.remainingTicks - 1;

            if (owner == null || !owner.isAlive() || owner.isSpectator()
                    || !owner.getOffhandItem().is(ModItems.STORM_BLACK_IRON_LANTERN)
                    || remaining <= 0) {
                dirtyDimensions.add(data.dimension);
                it.remove();
                continue;
            }
            data.remainingTicks = remaining;

            ServerLevel level = owner.level();
            if (!level.dimension().equals(data.dimension)) {
                dirtyDimensions.add(data.dimension);
                data.dimension = level.dimension();
                dirtyDimensions.add(data.dimension);
            } else if (periodicSync || remaining <= FADE_OUT_TICKS || (DURATION_TICKS - remaining) <= FADE_IN_TICKS) {
                dirtyDimensions.add(data.dimension);
            }

            // Refresh distance-tiered Freezing aura every 10 ticks (0.5s)
            if ((remaining % 10) == 0) {
                applyStormPulse(level, owner);
            }

            // Swirling blizzard + electric storm visuals around the owner
            if ((remaining % 3) == 0) {
                double cx = owner.getX();
                double cy = owner.getY() + 1.1;
                double cz = owner.getZ();
                double angle = (DURATION_TICKS - remaining) * 0.25;

                for (int i = 0; i < 4; i++) {
                    double a = angle + i * (Math.PI * 0.5);
                    double r = 2.6 + (i % 2) * 1.4;
                    level.sendParticles(
                            ParticleTypes.SNOWFLAKE,
                            cx + Math.cos(a) * r,
                            cy + Math.sin(angle * 0.6 + i) * 0.8,
                            cz + Math.sin(a) * r,
                            3, 0.35, 0.35, 0.35, 0.04
                    );
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 4, 1.4, 0.9, 1.4, 0.05);
            }
        }

        for (ResourceKey<Level> dim : dirtyDimensions) {
            ServerLevel level = server.getLevel(dim);
            if (level != null) {
                syncLevel(server, level);
            }
        }
    }

    private static List<StormEntry> buildEntriesForLevel(MinecraftServer server, ServerLevel level) {
        List<StormEntry> list = new ArrayList<>();
        ResourceKey<Level> dim = level.dimension();
        for (Map.Entry<UUID, ActiveStormData> entry : ACTIVE_STORMS.entrySet()) {
            ActiveStormData data = entry.getValue();
            if (!dim.equals(data.dimension)) continue;
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (owner == null || !owner.level().dimension().equals(dim)) continue;
            list.add(new StormEntry(
                    owner.getUUID(),
                    owner.getX(),
                    owner.getY(),
                    owner.getZ(),
                    (float) STORM_RADIUS,
                    computeIntensity(data.remainingTicks)
            ));
        }
        return list;
    }

    private static void syncLevel(MinecraftServer server, ServerLevel level) {
        StormSyncPayload payload = new StormSyncPayload(buildEntriesForLevel(server, level));
        for (ServerPlayer player : level.players()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static void syncLevelToPlayer(MinecraftServer server, ServerLevel level, ServerPlayer player) {
        List<StormEntry> entries = buildEntriesForLevel(server, level);
        if (!entries.isEmpty()) {
            ServerPlayNetworking.send(player, new StormSyncPayload(entries));
        }
    }

    private static void applyStormPulse(ServerLevel level, ServerPlayer owner) {
        AABB area = owner.getBoundingBox().inflate(STORM_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, e -> e != owner && e.isAlive() && !e.isSpectator())) {
            double distSqr = target.distanceToSqr(owner);
            if (distSqr > STORM_RADIUS_SQR) continue;

            double dist = Math.sqrt(distSqr);
            int amplifier;
            if (dist <= 10.0) {
                amplifier = 4; // Freezing V (10–1 blocks)
            } else if (dist <= 20.0) {
                amplifier = 2; // Freezing III (20–10 blocks)
            } else if (dist <= 30.0) {
                amplifier = 1; // Freezing II (30–20 blocks)
            } else {
                amplifier = 0; // Freezing I (42–30 blocks)
            }

            target.addEffect(new MobEffectInstance(MobEffects.FREEZING, 40, amplifier, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, amplifier, false, true, true));
            if (target.canFreeze()) {
                int freezeBoost = (amplifier + 1) * 20;
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + freezeBoost));
            }
        }
    }
}
