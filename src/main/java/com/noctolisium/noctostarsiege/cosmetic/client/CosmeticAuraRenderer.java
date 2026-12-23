package com.noctolisium.noctostarsiege.cosmetic.client;

import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.vfx.GradientTextHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

/**
 * Клиентский рендер 5 аур вокруг игрока (Модуль 05), включая:
 * - Вихрь вьюги (aura_blizzard_vortex)
 * - Орбиту ледяных кристаллов (aura_ice_orbit)
 * - Кружащие мини-звёзды (aura_mini_stars)
 * - Ленту Северного Сияния (aura_aurora_ribbon: волна с динамическим градиентом #38EF7D -> #00D2FF -> #B36BFF)
 * - Созвездие Звёздного Дождя (aura_starfall_constellation: 6 узлов-звёзд + линии созвездия)
 */
public final class CosmeticAuraRenderer {
    private static final int[] AURORA_STOPS = { 0x38EF7D, 0x00D2FF, 0xB36BFF, 0x38EF7D };
    private static final int AURORA_LUT_SIZE = 32;
    private static final DustParticleOptions[] AURORA_PALETTE = buildAuroraPalette();
    private static final DustParticleOptions ICE_ORBIT_DUST = new DustParticleOptions(0x5CE1E6, 0.85f);
    private static final DustParticleOptions STAR_GOLD_DUST = new DustParticleOptions(0xFFE680, 0.7f);
    private static final DustParticleOptions CONSTELLATION_NODE = new DustParticleOptions(0xE8D4FF, 0.9f);
    private static final DustParticleOptions CONSTELLATION_LINE = new DustParticleOptions(0x7CE8FF, 0.45f);

    // Переиспользуемые буферы для клиентского тика (однопоточный Render/Client thread)
    private static final double[] CONSTELLATION_XS = new double[6];
    private static final double[] CONSTELLATION_YS = new double[6];
    private static final double[] CONSTELLATION_ZS = new double[6];

    private static DustParticleOptions[] buildAuroraPalette() {
        DustParticleOptions[] lut = new DustParticleOptions[AURORA_LUT_SIZE];
        for (int i = 0; i < AURORA_LUT_SIZE; i++) {
            int rgb = GradientTextHelper.sampleRgb(AURORA_STOPS, (float) i / AURORA_LUT_SIZE);
            lut[i] = new DustParticleOptions(rgb, 1.05f);
        }
        return lut;
    }

    private CosmeticAuraRenderer() {}

    public static void tick(Minecraft mc, Player player, EquippedCosmetic aura, long tick, boolean isLocalFirstPerson) {
        if (aura == null || mc.player == null) return;
        if (player.distanceToSqr(mc.player) > 40.0 * 40.0) return;

        switch (aura.id().getPath()) {
            case "aura_blizzard_vortex" -> {
                if (tick % 2L != 0L) return;
                double base = (tick * 0.24) % (Math.PI * 2.0);
                double heightFrac = ((tick % 40L) / 40.0);
                double py = player.getY() + 0.15 + heightFrac * 1.8;
                double r = 0.78 - heightFrac * 0.15;
                for (int s = 0; s < 2; s++) {
                    double a = base + s * Math.PI;
                    double px = player.getX() + Math.cos(a) * r;
                    double pz = player.getZ() + Math.sin(a) * r;
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, 0.0, 0.02, 0.0);
                }
            }
            case "aura_ice_orbit" -> {
                if (tick % 2L != 0L) return;
                double base = (tick * 0.12) % (Math.PI * 2.0);
                double r = 0.95;
                for (int i = 0; i < 6; i++) {
                    double a = base + i * (Math.PI / 3.0);
                    double px = player.getX() + Math.cos(a) * r;
                    double pz = player.getZ() + Math.sin(a) * r;
                    double py = player.getY() + 1.0 + Math.sin(a) * 0.28;
                    mc.level.addParticle(ICE_ORBIT_DUST, px, py, pz, 0.0, 0.0, 0.0);
                }
            }
            case "aura_mini_stars" -> {
                if (tick % 4L != 0L) return;
                var rng = mc.level.getRandom();
                double a = rng.nextDouble() * Math.PI * 2.0;
                double r = 0.55 + rng.nextDouble() * 0.55;
                double px = player.getX() + Math.cos(a) * r;
                double pz = player.getZ() + Math.sin(a) * r;
                double py = player.getY() + 0.4 + rng.nextDouble() * 1.5;
                mc.level.addParticle(STAR_GOLD_DUST, px, py, pz, 0.0, 0.01, 0.0);
                if (tick % 8L == 0L) {
                    mc.level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.015, 0.0);
                }
            }
            case "aura_aurora_ribbon" -> {
                // Визитная карточка ивента: волнообразная лента Северного Сияния (без аллокаций DustParticleOptions)
                double yawRad = Math.toRadians(player.yBodyRot);
                float phase = (tick % 120L) / 120.0f;
                int segments = isLocalFirstPerson ? 5 : 9;
                for (int i = 0; i < segments; i++) {
                    float frac = (float) i / Math.max(1, segments - 1);
                    double arcAngle = yawRad + Math.PI + (frac - 0.5) * 2.2;
                    double r = 0.85 + Math.sin(tick * 0.09 + frac * 4.5) * 0.14;
                    double px = player.getX() - Math.sin(arcAngle) * r;
                    double pz = player.getZ() + Math.cos(arcAngle) * r;
                    double waveY = Math.sin(tick * 0.12 + frac * Math.PI * 2.0) * 0.22;
                    double py = player.getY() + 1.15 + waveY;

                    int lutIdx = ((int) (((frac + phase) % 1.0f) * AURORA_LUT_SIZE)) & (AURORA_LUT_SIZE - 1);
                    DustParticleOptions ribbon = AURORA_PALETTE[lutIdx];
                    mc.level.addParticle(ribbon, px, py, pz, 0.0, 0.008, 0.0);
                    if (i % 2 == 0) {
                        mc.level.addParticle(ribbon, px, py + 0.18, pz, 0.0, 0.01, 0.0);
                    }
                }
            }
            case "aura_starfall_constellation" -> {
                if (tick % 3L != 0L) return;
                double base = (tick * 0.05) % (Math.PI * 2.0);
                double r = 1.15;
                for (int i = 0; i < 6; i++) {
                    double a = base + i * (Math.PI / 3.0);
                    CONSTELLATION_XS[i] = player.getX() + Math.cos(a) * r;
                    CONSTELLATION_ZS[i] = player.getZ() + Math.sin(a) * r;
                    CONSTELLATION_YS[i] = player.getY() + 1.75 + ((i % 2 == 0) ? 0.25 : -0.18);
                    mc.level.addParticle(CONSTELLATION_NODE, CONSTELLATION_XS[i], CONSTELLATION_YS[i], CONSTELLATION_ZS[i], 0.0, 0.0, 0.0);
                }
                // Тонкие линии между соседними узлами созвездия
                for (int i = 0; i < 6; i++) {
                    int next = (i + 1) % 6;
                    double mx = (CONSTELLATION_XS[i] + CONSTELLATION_XS[next]) * 0.5;
                    double my = (CONSTELLATION_YS[i] + CONSTELLATION_YS[next]) * 0.5;
                    double mz = (CONSTELLATION_ZS[i] + CONSTELLATION_ZS[next]) * 0.5;
                    mc.level.addParticle(CONSTELLATION_LINE, mx, my, mz, 0.0, 0.0, 0.0);
                }
                // Редкая падающая мини-звезда
                if (tick % 24L == 0L) {
                    int idx = (int) ((tick / 24L) % 6L);
                    mc.level.addParticle(ParticleTypes.END_ROD, CONSTELLATION_XS[idx], CONSTELLATION_YS[idx], CONSTELLATION_ZS[idx], 0.0, -0.06, 0.0);
                }
            }
            default -> {}
        }
    }
}
