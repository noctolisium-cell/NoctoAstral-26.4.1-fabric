package com.noctolisium.noctoastral.winter.client.render;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.noctolisium.noctoastral.winter.client.WinterModuleClient;
import com.noctolisium.noctoastral.winter.client.config.WinterClientConfig;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.registry.WinterSounds;
import com.noctolisium.noctoastral.winter.state.WinterSeasonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class WinterClientEffects {
    private static final Map<UUID, WinterClientEffects.CosmeticView> REMOTE_COSMETICS = new ConcurrentHashMap<>();

    private WinterClientEffects() {
    }

    public static void updateRemoteCosmetics(UUID playerId, String auraId, String trailId, boolean frostBreath) {
        if (playerId != null) {
            REMOTE_COSMETICS.put(
                playerId, new WinterClientEffects.CosmeticView(auraId == null ? "none" : auraId, trailId == null ? "none" : trailId, frostBreath)
            );
        }
    }

    public static void clearRemoteCosmetics() {
        REMOTE_COSMETICS.clear();
        WinterSeasonState.updateClientDimension(false);
    }

    public static void onClientTick(Minecraft mc) {
        LocalPlayer self = mc.player;
        ClientLevel level = mc.level;
        WinterSeasonState.updateClientDimension(level != null && level.dimension().equals(Level.OVERWORLD));
        if (self != null && level != null && !mc.isPaused()) {
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();

            for (Player player : level.players()) {
                if (!player.isSpectator() && !player.isInvisible()) {
                    boolean isSelf = player == self;
                    if (isSelf || !(player.distanceToSqr(self) > 1024.0)) {
                        String aura;
                        String trail;
                        boolean frostBreath;
                        if (isSelf) {
                            aura = WinterModuleClient.clientAura;
                            trail = WinterModuleClient.clientTrail;
                            frostBreath = WinterModuleClient.clientFrostBreath;
                        } else {
                            WinterClientEffects.CosmeticView view = REMOTE_COSMETICS.get(player.getUUID());
                            if (view == null) {
                                continue;
                            }

                            aura = view.auraId();
                            trail = view.trailId();
                            frostBreath = view.frostBreath();
                        }

                        if (aura != null && !aura.equals("none") && (!isSelf || !firstPerson)) {
                            tickAura(level, player, aura);
                        }

                        if (trail != null && !trail.equals("none")) {
                            tickTrail(level, player, trail);
                        }

                        if (frostBreath && (!isSelf || !firstPerson) && player.tickCount % 48 == 0) {
                            Vec3 look = player.getLookAngle().scale(0.32);
                            level.addParticle(
                                WinterParticles.FROST_BREATH,
                                player.getX() + look.x,
                                player.getEyeY() - 0.14,
                                player.getZ() + look.z,
                                look.x * 0.08,
                                0.006,
                                look.z * 0.08
                            );
                        }
                    }
                }
            }

            boolean overworldSky = level.dimension() == Level.OVERWORLD && level.canSeeSky(self.blockPosition());

            if (overworldSky && WinterSeasonState.snowEverywhere && WinterClientConfig.ambientSnowDensity > 0) {
                int density = WinterClientConfig.ambientSnowDensity;
                int interval = Math.max(2, 10 - density);
                if (self.tickCount % interval == 0) {
                    RandomSource rng = level.getRandom();
                    int count = Math.max(1, density / 3);

                    for (int i = 0; i < count; i++) {
                        double ox = (rng.nextDouble() - 0.5) * 14.0;
                        double oy = 1.5 + rng.nextDouble() * 5.0;
                        double oz = (rng.nextDouble() - 0.5) * 14.0;
                        level.addParticle(
                            WinterParticles.WINTER_SNOWFLAKE,
                            self.getX() + ox,
                            self.getY() + oy,
                            self.getZ() + oz,
                            (rng.nextDouble() - 0.5) * 0.02,
                            -0.035,
                            (rng.nextDouble() - 0.5) * 0.02
                        );
                    }
                }
            }

            if (overworldSky
                && WinterClientConfig.shootingStars
                && WinterSeasonState.auroraEnabled
                && self.tickCount % 140 == 0
                && level.getSkyDarken() >= 4) {
                RandomSource rng = level.getRandom();
                if (rng.nextFloat() < 0.35F) {
                    double angle = rng.nextDouble() * Math.PI * 2.0;
                    double dist = 24.0 + rng.nextDouble() * 16.0;
                    double sx = self.getX() + Math.cos(angle) * dist;
                    double sy = self.getY() + 26.0 + rng.nextDouble() * 14.0;
                    double sz = self.getZ() + Math.sin(angle) * dist;
                    double vx = -Math.sin(angle) * 0.45;
                    double vz = Math.cos(angle) * 0.45;

                    for (int k = 0; k < 4; k++) {
                        level.addParticle(WinterParticles.WINTER_STAR, sx + vx * k * 0.6, sy - k * 0.35, sz + vz * k * 0.6, vx * 0.2, -0.06, vz * 0.2);
                    }
                }
            }

            if (overworldSky
                && WinterSeasonState.snowEverywhere
                && WinterClientConfig.winterSoundVolume > 0.01F
                && self.tickCount % 600 == 300
                && level.getRandom().nextFloat() < 0.35F) {
                level.playLocalSound(
                    self.getX(),
                    self.getY(),
                    self.getZ(),
                    WinterSounds.WINTER_BLIZZARD_GUST,
                    SoundSource.AMBIENT,
                    0.35F * WinterClientConfig.winterSoundVolume,
                    0.95F + level.getRandom().nextFloat() * 0.15F,
                    false
                );
            }
        }
    }

    private static void tickAura(ClientLevel level, Player player, String aura) {
        if (player.tickCount % 10 == 0) {
            double angle = player.tickCount * 0.22 % (Math.PI * 2);
            double radius = 0.58;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            switch (aura) {
                case "winter":
                    level.addParticle(WinterParticles.WINTER_SNOWFLAKE, x, player.getY() + 1.05, z, 0.0, -0.012, 0.0);
                    break;
                case "flame":
                    level.addParticle(WinterParticles.LANTERN_SPARK, x, player.getY() + 0.85, z, 0.0, 0.025, 0.0);
                    break;
                case "tide":
                    level.addParticle(WinterParticles.FROST_BREATH, x, player.getY() + 0.75, z, -Math.sin(angle) * 0.02, 0.01, Math.cos(angle) * 0.02);
                    break;
                case "storm":
                    level.addParticle(WinterParticles.WINTER_SPARK, x, player.getY() + 1.0, z, 0.0, 0.02, 0.0);
                    break;
                case "constellation":
                    level.addParticle(WinterParticles.CELESTIAL_RING, x, player.getY() + 0.95, z, 0.0, 0.015, 0.0);
                    if (player.tickCount % 20 == 0) {
                        level.addParticle(
                            WinterParticles.WINTER_STAR,
                            player.getX() - Math.cos(angle) * radius,
                            player.getY() + 1.25,
                            player.getZ() - Math.sin(angle) * radius,
                            0.0,
                            0.015,
                            0.0
                        );
                    }
                    break;
                default:
                    level.addParticle(WinterParticles.WINTER_STAR, x, player.getY() + 0.9, z, 0.0, 0.015, 0.0);
            }
        }
    }

    private static void tickTrail(ClientLevel level, Player player, String trail) {
        if (player.tickCount % 8 == 0) {
            double horizSpeedSq = player.getDeltaMovement().horizontalDistanceSqr();
            if (!(horizSpeedSq <= 0.003)) {
                SimpleParticleType particle = switch (trail) {
                    case "snow_stars" -> WinterParticles.WINTER_SNOWFLAKE;
                    case "frost_ice" -> WinterParticles.FROST_BREATH;
                    case "flame_sparks" -> WinterParticles.LANTERN_SPARK;
                    case "tide_drops" -> WinterParticles.FROST_BREATH;
                    case "amber_runes" -> WinterParticles.CELESTIAL_RING;
                    case "holiday_sparks" -> WinterParticles.WINTER_SPARK;
                    default -> WinterParticles.WINTER_STAR;
                };
                level.addParticle(particle, player.getX(), player.getY() + 0.08, player.getZ(), 0.0, 0.012, 0.0);
            }
        }
    }

    public record CosmeticView(String auraId, String trailId, boolean frostBreath) {
    }
}
