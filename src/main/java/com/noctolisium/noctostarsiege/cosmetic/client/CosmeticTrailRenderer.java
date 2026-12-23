package com.noctolisium.noctostarsiege.cosmetic.client;

import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

/**
 * Клиентский рендер 5 следов шагов (Модуль 05).
 * Активен при onGround, горизонтальной скорости > 0.05 и дистанции <= 32 блока.
 */
public final class CosmeticTrailRenderer {
    private static final DustParticleOptions SNOWPRINT_DUST = new DustParticleOptions(0xDFF6FF, 0.9f);
    private static final DustParticleOptions ICE_CRYSTAL_DUST = new DustParticleOptions(0x7FE8FF, 0.7f);
    private static final DustParticleOptions FREEZING_DUST = new DustParticleOptions(0x4D8BFF, 1.0f);
    private static final DustParticleOptions STARDUST_A = new DustParticleOptions(0x5CE1E6, 0.75f);
    private static final DustParticleOptions STARDUST_B = new DustParticleOptions(0xC57BFF, 0.75f);

    private CosmeticTrailRenderer() {}

    public static void tick(Minecraft mc, Player player, EquippedCosmetic trail, long tick) {
        if (trail == null || mc.player == null) return;
        if (player.distanceToSqr(mc.player) > 32.0 * 32.0) return;
        if (!player.onGround()) return;
        if (player.getDeltaMovement().horizontalDistanceSqr() <= 0.0025) return; // speed > 0.05

        var rng = mc.level.getRandom();
        double px = player.getX() + (rng.nextDouble() - 0.5) * 0.35;
        double py = player.getY() + 0.05;
        double pz = player.getZ() + (rng.nextDouble() - 0.5) * 0.35;

        switch (trail.id().getPath()) {
            case "trail_snowprints" -> {
                if (tick % 3L == 0L) {
                    mc.level.addParticle(SNOWPRINT_DUST, px, py, pz, 0.0, 0.0, 0.0);
                }
            }
            case "trail_ice_crystals" -> {
                if (tick % 2L == 0L) {
                    mc.level.addParticle(ICE_CRYSTAL_DUST, px, py + 0.04, pz, 0.0, 0.01, 0.0);
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py + 0.08, pz, 0.0, 0.02, 0.0);
                }
            }
            case "trail_candle_sparks" -> {
                if (tick % 2L == 0L) {
                    mc.level.addParticle(ParticleTypes.SMALL_FLAME, px, py + 0.05, pz, 0.0, 0.025, 0.0);
                }
            }
            case "trail_freezing_path" -> {
                mc.level.addParticle(FREEZING_DUST, px, py + 0.04, pz, 0.0, 0.005, 0.0);
                if (player.isSprinting() || tick % 2L == 0L) {
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py + 0.1, pz, 0.0, 0.02, 0.0);
                }
            }
            case "trail_stardust" -> {
                if (tick % 2L == 0L) {
                    mc.level.addParticle((tick % 4L == 0L) ? STARDUST_A : STARDUST_B, px, py + 0.08, pz, 0.0, 0.018, 0.0);
                    if (tick % 6L == 0L) {
                        mc.level.addParticle(ParticleTypes.END_ROD, px, py + 0.12, pz, 0.0, 0.01, 0.0);
                    }
                }
            }
            default -> {}
        }
    }
}
