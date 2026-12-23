package com.noctolisium.noctostarsiege.cosmetic.client;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.ParticleSpec;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Клиентский спавнер частиц, следов и аур для косметики с защитой от перекрытия обзора от 1-го лица.
 */
public final class CosmeticClientEffects {
    private static final double PARTICLE_CULL_DIST_SQR = 48.0 * 48.0;
    private static final Map<Identifier, ParticleOptions> PARTICLE_CACHE = new HashMap<>();
    private static long clientTickCounter = 0L;

    private CosmeticClientEffects() {}

    public static void onClientTick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        clientTickCounter++;

        boolean firstPerson = mc.options.getCameraType().isFirstPerson();

        for (Player player : mc.level.players()) {
            if (player.isSpectator() || player.isInvisible()) {
                continue;
            }
            if (mc.player != null && player != mc.player && player.distanceToSqr(mc.player) > PARTICLE_CULL_DIST_SQR) {
                continue;
            }
            boolean isLocalFirstPerson = firstPerson && player == mc.player;

            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
            Map<CosmeticSlot, EquippedCosmetic> equipped = comp.getEquipped();
            if (equipped.isEmpty()) {
                continue;
            }

            // Следы шагов и ауры (Модуль 05)
            CosmeticTrailRenderer.tick(mc, player, equipped.get(CosmeticSlot.TRAIL), clientTickCounter);
            CosmeticAuraRenderer.tick(mc, player, equipped.get(CosmeticSlot.AURA), clientTickCounter, isLocalFirstPerson);

            boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.0025;

            for (Map.Entry<CosmeticSlot, EquippedCosmetic> entry : equipped.entrySet()) {
                CosmeticDefinition def = CosmeticRegistry.get(entry.getValue().id());
                if (def == null) {
                    continue;
                }

                // Специализированные орбиты, 4 стихии и бубенец (Модули 03–04)
                CosmeticParticleEmitter.tickSpecial(mc, player, def, entry.getValue(), clientTickCounter, isLocalFirstPerson);

                ParticleSpec spec = def.particles();
                if (spec == null) {
                    continue;
                }
                if (spec.onlyWhenMoving() && !moving) {
                    continue;
                }
                if (clientTickCounter % spec.rateTicks() != 0L) {
                    continue;
                }
                if (isLocalFirstPerson && (def.slot() == CosmeticSlot.HEAD || def.slot() == CosmeticSlot.FACE || def.slot() == CosmeticSlot.EARS)) {
                    continue;
                }

                ParticleOptions options = PARTICLE_CACHE.computeIfAbsent(spec.type(), id -> {
                    ParticleType<?> raw = BuiltInRegistries.PARTICLE_TYPE.getValue(id);
                    return (raw instanceof ParticleOptions po) ? po : null;
                });
                if (options == null) {
                    continue;
                }

                var rng = mc.level.getRandom();
                double angle = rng.nextDouble() * Math.PI * 2.0;
                double dist = spec.radius() * (0.4 + 0.6 * rng.nextDouble());
                double px = player.getX() + Math.cos(angle) * dist;
                double pz = player.getZ() + Math.sin(angle) * dist;
                double py = switch (def.slot()) {
                    case HEAD, EARS, FACE -> player.getY() + 1.85 + (rng.nextDouble() - 0.5) * 0.25;
                    case TRAIL -> player.getY() + 0.08;
                    default -> player.getY() + 0.9 + (rng.nextDouble() - 0.5) * 0.6;
                };

                mc.level.addParticle(options, px, py, pz, 0.0, 0.015, 0.0);
            }
        }
    }
}
