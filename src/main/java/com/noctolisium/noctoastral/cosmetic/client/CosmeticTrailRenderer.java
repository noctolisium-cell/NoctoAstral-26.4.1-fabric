package com.noctolisium.noctoastral.cosmetic.client;

import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctoastral.elaya.entity.ElayaParticles;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Клиентский рендер 5 следов шагов (Модуль 05).
 * Использует кастомные частицы WinterParticles и ElayaParticles, реагирует на шаг и спринт.
 */
public final class CosmeticTrailRenderer {
    private static final DustParticleOptions SNOWPRINT_DUST = new DustParticleOptions(0xE6F7FF, 0.95f);
    private static final DustParticleOptions SNOWPRINT_CORE = new DustParticleOptions(0xFFFFFF, 0.72f);

    private static final DustParticleOptions ICE_CRYSTAL_DUST = new DustParticleOptions(0x7FE8FF, 0.8f);
    private static final DustParticleOptions ICE_GLINT_DUST = new DustParticleOptions(0xD8FAFF, 0.6f);

    private static final DustParticleOptions CANDLE_GLOW_DUST = new DustParticleOptions(0xFFD166, 0.75f);
    private static final DustParticleOptions CANDLE_EMBER_DUST = new DustParticleOptions(0xFF8C38, 0.6f);

    private static final DustParticleOptions FREEZING_DUST = new DustParticleOptions(0x4D8BFF, 1.05f);
    private static final DustParticleOptions FREEZING_DEEP_DUST = new DustParticleOptions(0x2864E8, 0.85f);

    private static final DustParticleOptions STARDUST_A = new DustParticleOptions(0x5CE1E6, 0.8f);
    private static final DustParticleOptions STARDUST_B = new DustParticleOptions(0xC57BFF, 0.8f);
    private static final DustParticleOptions STARDUST_GOLD = new DustParticleOptions(0xFFE680, 0.65f);

    private CosmeticTrailRenderer() {}

    public static void tick(Minecraft mc, Player player, EquippedCosmetic trail, long tick) {
        if (trail == null || mc.player == null || mc.level == null) return;
        if (player.distanceToSqr(mc.player) > 32.0 * 32.0) return;
        if (!player.onGround()) return;

        Vec3 vel = player.getDeltaMovement();
        double horizSq = vel.horizontalDistanceSqr();
        if (horizSq <= 0.0012) return; // реагирует и на спокойный шаг, и на бег

        RandomSource rng = mc.level.getRandom();
        boolean sprinting = player.isSprinting();
        double speed = Math.sqrt(horizSq);
        double dirX = vel.x / speed;
        double dirZ = vel.z / speed;
        // Перпендикулярный вектор для чередования левого/правого шага
        double rightX = -dirZ;
        double rightZ = dirX;
        double sideSign = ((tick / 5L) % 2L == 0L) ? 1.0 : -1.0;

        double baseX = player.getX() - dirX * 0.16;
        double baseY = player.getY() + 0.04;
        double baseZ = player.getZ() - dirZ * 0.16;

        switch (trail.id().getPath()) {
            case "trail_snowprints" -> {
                // Чёткий отпечаток шага под левой/правой ногой + лёгкий снежный шлейф
                double stepX = baseX + rightX * (0.14 * sideSign);
                double stepZ = baseZ + rightZ * (0.14 * sideSign);
                int dustCount = sprinting ? 4 : 2;
                for (int i = 0; i < dustCount; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 0.22;
                    double oz = (rng.nextDouble() - 0.5) * 0.22;
                    mc.level.addParticle(i == 0 ? SNOWPRINT_CORE : SNOWPRINT_DUST,
                            stepX + ox, baseY + 0.01, stepZ + oz, 0.0, 0.004, 0.0);
                }
                if (sprinting || tick % 2L == 0L) {
                    mc.level.addParticle(WinterParticles.WINTER_SNOWFLAKE,
                            stepX + (rng.nextDouble() - 0.5) * 0.3,
                            baseY + 0.06,
                            stepZ + (rng.nextDouble() - 0.5) * 0.3,
                            -dirX * 0.015, 0.02 + rng.nextDouble() * 0.015, -dirZ * 0.015);
                }
                if (tick % (sprinting ? 2L : 4L) == 0L) {
                    mc.level.addParticle(WinterParticles.FROST_BREATH,
                            baseX + (rng.nextDouble() - 0.5) * 0.25,
                            baseY + 0.03,
                            baseZ + (rng.nextDouble() - 0.5) * 0.25,
                            -dirX * 0.01, 0.012, -dirZ * 0.01);
                }
            }

            case "trail_ice_crystals" -> {
                int count = sprinting ? 4 : 3;
                for (int i = 0; i < count; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 0.45;
                    double oz = (rng.nextDouble() - 0.5) * 0.45;
                    mc.level.addParticle(i % 2 == 0 ? ICE_CRYSTAL_DUST : ICE_GLINT_DUST,
                            baseX + ox, baseY + 0.03 + rng.nextDouble() * 0.08, baseZ + oz,
                            0.0, 0.012, 0.0);
                }
                mc.level.addParticle(WinterParticles.WINTER_SPARK,
                        baseX + (rng.nextDouble() - 0.5) * 0.4,
                        baseY + 0.07,
                        baseZ + (rng.nextDouble() - 0.5) * 0.4,
                        -dirX * 0.015, 0.028 + rng.nextDouble() * 0.02, -dirZ * 0.015);
                if (sprinting || tick % 2L == 0L) {
                    mc.level.addParticle(WinterParticles.WINTER_SNOWFLAKE,
                            baseX + (rng.nextDouble() - 0.5) * 0.42,
                            baseY + 0.1,
                            baseZ + (rng.nextDouble() - 0.5) * 0.42,
                            0.0, 0.022, 0.0);
                }
                if (tick % 3L == 0L) {
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE,
                            baseX + (rng.nextDouble() - 0.5) * 0.35,
                            baseY + 0.08,
                            baseZ + (rng.nextDouble() - 0.5) * 0.35,
                            0.0, 0.018, 0.0);
                }
            }

            case "trail_candle_sparks" -> {
                ParticleOptions ariloEmber = ElayaParticles.ALL.get("arilo_ember");
                int sparkCount = sprinting ? 3 : 2;
                for (int i = 0; i < sparkCount; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 0.42;
                    double oz = (rng.nextDouble() - 0.5) * 0.42;
                    mc.level.addParticle(WinterParticles.LANTERN_SPARK,
                            baseX + ox, baseY + 0.05 + rng.nextDouble() * 0.08, baseZ + oz,
                            -dirX * 0.015 + (rng.nextDouble() - 0.5) * 0.01,
                            0.025 + rng.nextDouble() * 0.025,
                            -dirZ * 0.015 + (rng.nextDouble() - 0.5) * 0.01);
                }
                mc.level.addParticle(tick % 2L == 0L ? CANDLE_GLOW_DUST : CANDLE_EMBER_DUST,
                        baseX + (rng.nextDouble() - 0.5) * 0.36,
                        baseY + 0.04,
                        baseZ + (rng.nextDouble() - 0.5) * 0.36,
                        0.0, 0.015, 0.0);
                if (sprinting || tick % 2L == 0L) {
                    spawn(mc, ariloEmber != null ? ariloEmber : ParticleTypes.SMALL_FLAME,
                            baseX + (rng.nextDouble() - 0.5) * 0.38,
                            baseY + 0.08,
                            baseZ + (rng.nextDouble() - 0.5) * 0.38,
                            0.0, 0.032, 0.0);
                }
                if (tick % 3L == 0L) {
                    mc.level.addParticle(ParticleTypes.SMALL_FLAME,
                            baseX + (rng.nextDouble() - 0.5) * 0.3,
                            baseY + 0.06,
                            baseZ + (rng.nextDouble() - 0.5) * 0.3,
                            0.0, 0.022, 0.0);
                }
            }

            case "trail_freezing_path" -> {
                // Плотная ледяная дорожка с морозным паром по краям и вспышками инея
                int mistCount = sprinting ? 4 : 3;
                for (int i = 0; i < mistCount; i++) {
                    double spread = (rng.nextDouble() - 0.5) * 0.52;
                    double fx = baseX + rightX * spread + (rng.nextDouble() - 0.5) * 0.16;
                    double fz = baseZ + rightZ * spread + (rng.nextDouble() - 0.5) * 0.16;
                    mc.level.addParticle(i % 2 == 0 ? FREEZING_DUST : FREEZING_DEEP_DUST,
                            fx, baseY + 0.03, fz, 0.0, 0.008, 0.0);
                }
                for (int i = 0; i < (sprinting ? 2 : 1); i++) {
                    mc.level.addParticle(WinterParticles.FROST_BREATH,
                            baseX + (rng.nextDouble() - 0.5) * 0.48,
                            baseY + 0.05,
                            baseZ + (rng.nextDouble() - 0.5) * 0.48,
                            -dirX * 0.02, 0.018, -dirZ * 0.02);
                }
                mc.level.addParticle(WinterParticles.WINTER_SNOWFLAKE,
                        baseX + (rng.nextDouble() - 0.5) * 0.45,
                        baseY + 0.11,
                        baseZ + (rng.nextDouble() - 0.5) * 0.45,
                        0.0, 0.024, 0.0);
                if (tick % (sprinting ? 2L : 3L) == 0L) {
                    mc.level.addParticle(WinterParticles.WINTER_SPARK,
                            baseX + (rng.nextDouble() - 0.5) * 0.42,
                            baseY + 0.08,
                            baseZ + (rng.nextDouble() - 0.5) * 0.42,
                            0.0, 0.03, 0.0);
                }
                if (sprinting && tick % 6L == 0L) {
                    ParticleOptions ripple = ElayaParticles.ALL.get("echo_ripple");
                    spawn(mc, ripple != null ? ripple : WinterParticles.CELESTIAL_RING,
                            baseX, baseY + 0.05, baseZ, 0.0, 0.005, 0.0);
                }
            }

            case "trail_stardust" -> {
                // Мягкий бархатный шлейф из новой кастомной частицы STARDUST_MOTE без резких вспышек и колец
                int moteCount = sprinting ? 5 : 3;
                for (int i = 0; i < moteCount; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 0.52;
                    double oy = 0.04 + rng.nextDouble() * 0.16;
                    double oz = (rng.nextDouble() - 0.5) * 0.52;
                    mc.level.addParticle(WinterParticles.STARDUST_MOTE,
                            baseX + ox, baseY + oy, baseZ + oz,
                            -dirX * 0.008 + (rng.nextDouble() - 0.5) * 0.008,
                            0.008 + rng.nextDouble() * 0.012,
                            -dirZ * 0.008 + (rng.nextDouble() - 0.5) * 0.008);
                }
                if (tick % 2L == 0L) {
                    double wave = Math.sin(tick * 0.35) * 0.22;
                    mc.level.addParticle(tick % 4L == 0L ? STARDUST_A : STARDUST_B,
                            baseX + rightX * wave, baseY + 0.06, baseZ + rightZ * wave,
                            0.0, 0.008, 0.0);
                }
            }

            default -> {}
        }
    }

    private static void spawn(Minecraft mc, ParticleOptions particle,
                              double x, double y, double z,
                              double vx, double vy, double vz) {
        if (particle != null && mc.level != null) {
            mc.level.addParticle(particle, x, y, z, vx, vy, vz);
        }
    }
}
