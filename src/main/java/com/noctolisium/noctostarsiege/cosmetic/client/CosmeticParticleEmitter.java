package com.noctolisium.noctostarsiege.cosmetic.client;

import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Специализированный клиентский эмиттер эффектов для косметики «Иней», «Мерцание», «Буря» и «Эфир»:
 * - Кольцевая орбита ледяных частиц (storm_ice_top_hat)
 * - Орбита Четырёх Стихий (four_elements_orbit: Пламя, Прилив, Эхо, Гроза)
 * - Дыхание пустоши (wasteland_visor_helm)
 * - Тихий звон бубенца при прыжке (reindeer_antlers_headband:jingle_bell)
 * - Защита от перекрытия камеры в 1-м лице.
 */
public final class CosmeticParticleEmitter {
    private static final DustParticleOptions FLAME_DUST = new DustParticleOptions(0xFF5522, 0.75f);
    private static final DustParticleOptions TIDE_DUST  = new DustParticleOptions(0x4DD8FF, 0.75f);
    private static final DustParticleOptions ECHO_DUST  = new DustParticleOptions(0x6E3BFF, 0.75f);
    private static final DustParticleOptions STORM_DUST = new DustParticleOptions(0xFFE047, 0.75f);
    private static final ParticleOptions[] FOUR_ELEMENTS_DUSTS = { FLAME_DUST, TIDE_DUST, ECHO_DUST, STORM_DUST };
    private static final DustParticleOptions BLUE_GIANT_DUST = new DustParticleOptions(0x6BE7FF, 0.65f);

    private static final Map<UUID, Long> JINGLE_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_ON_GROUND = new HashMap<>();

    private CosmeticParticleEmitter() {}

    public static void clearState() {
        JINGLE_COOLDOWN.clear();
        WAS_ON_GROUND.clear();
    }

    public static void tickSpecial(Minecraft mc, Player player, CosmeticDefinition def, EquippedCosmetic eq, long tick, boolean isLocalFirstPerson) {
        if (mc.player != null && player.distanceToSqr(mc.player) > 40.0 * 40.0) return;
        if (JINGLE_COOLDOWN.size() > 128) {
            JINGLE_COOLDOWN.clear();
            WAS_ON_GROUND.clear();
        }
        String path = def.id().getPath();

        // 1. Звон бубенца при прыжке для reindeer_antlers_headband (вариант jingle_bell, кд 3 сек = 60 тиков)
        if ("reindeer_antlers_headband".equals(path) && "jingle_bell".equals(eq.variantId())) {
            boolean prevGround = WAS_ON_GROUND.getOrDefault(player.getUUID(), true);
            boolean nowGround = player.onGround();
            WAS_ON_GROUND.put(player.getUUID(), nowGround);
            if (prevGround && !nowGround && player.getDeltaMovement().y > 0.15) {
                long last = JINGLE_COOLDOWN.getOrDefault(player.getUUID(), -100L);
                if (tick - last >= 60L) {
                    JINGLE_COOLDOWN.put(player.getUUID(), tick);
                    mc.level.playLocalSound(player.getX(), player.getY() + 1.7, player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35f, 1.85f, false);
                }
            }
            return;
        }

        // 2. Ледяной цилиндр бури — кольцевая орбита вокруг тульи
        if ("storm_ice_top_hat".equals(path)) {
            if (isLocalFirstPerson || tick % 3L != 0L) return;
            double angle = (tick * 0.22) % (Math.PI * 2.0);
            double r = 0.42;
            double px = player.getX() + Math.cos(angle) * r;
            double pz = player.getZ() + Math.sin(angle) * r;
            double py = player.getY() + 2.08;
            mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, 0.0, 0.005, 0.0);
            return;
        }

        // 3. Ореол Четырёх Стихий — 4 цветных орбитальных шлейфа вокруг плеч
        if ("four_elements_orbit".equals(path)) {
            if (tick % 2L != 0L) return;
            double baseAngle = (tick * 0.11) % (Math.PI * 2.0);
            double r = 0.85;
            for (int i = 0; i < 4; i++) {
                double a = baseAngle + i * (Math.PI * 0.5);
                double px = player.getX() + Math.cos(a) * r;
                double pz = player.getZ() + Math.sin(a) * r;
                double py = player.getY() + 1.35 + Math.sin(a * 2.0 + tick * 0.05) * 0.12;
                if (!isLocalFirstPerson || Math.sin(a) < 0.0) {
                    mc.level.addParticle(FOUR_ELEMENTS_DUSTS[i], px, py, pz, 0.0, 0.004, 0.0);
                }
            }
            return;
        }

        // 4. Корона Голубого Гиганта — наклонная голубая звёздная орбита
        if ("blue_giant_crown".equals(path)) {
            if (isLocalFirstPerson || tick % 3L != 0L) return;
            double a = (tick * 0.18) % (Math.PI * 2.0);
            double r = 0.54;
            double px = player.getX() + Math.cos(a) * r;
            double pz = player.getZ() + Math.sin(a) * r;
            double py = player.getY() + 2.12 + Math.sin(a) * 0.14;
            mc.level.addParticle(BLUE_GIANT_DUST, px, py, pz, 0.0, 0.004, 0.0);
            return;
        }

        // 5. Плечевой Небесный Фонарик — мягкие тёплые искры вверх справа от плеча
        if ("floating_sky_lantern".equals(path)) {
            if (tick % 5L != 0L) return;
            double yawRad = Math.toRadians(player.yBodyRot);
            double px = player.getX() - Math.cos(yawRad) * 0.52;
            double pz = player.getZ() - Math.sin(yawRad) * 0.52;
            double py = player.getY() + 1.55;
            mc.level.addParticle(ParticleTypes.SMALL_FLAME, px, py, pz, 0.0, 0.025, 0.0);
        }
    }
}
