package com.noctolisium.noctoastral.elaya.client;

import com.noctolisium.noctoastral.elaya.ElayaModule;
import com.noctolisium.noctoastral.elaya.entity.ElayaEntities;
import com.noctolisium.noctoastral.elaya.entity.ElayaParticles;
import com.noctolisium.noctoastral.elaya.entity.OrbitalStrikeEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Клиентская точка входа ветки ElayaPlus.
 */
public final class ElayaModuleClient {
    private ElayaModuleClient() {
    }

    public static void init() {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ElayaEntities.ARILO_WISP, AriloWispGeoRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ElayaEntities.ORBITAL_STRIKE, OrbitalStrikeRenderer::new);

        OrbitalStrikeEntity.CLIENT_FLASH_TRIGGER = OrbitalFlashOverlay::triggerForNearestStrike;
        HudElementRegistry.addLast(ElayaModule.id("orbital_flash"), OrbitalFlashOverlay::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> OrbitalFlashOverlay.reset());

        // 1-в-1 с оригинальным ElayaPlus 1.2.3 (ElayaPlusClient): все 19 частиц используют EndRodParticle.Provider
        ParticleProviderRegistry particleRegistry = ParticleProviderRegistry.getInstance();
        for (SimpleParticleType particleType : ElayaParticles.ALL.values()) {
            particleRegistry.register(particleType, EndRodParticle.Provider::new);
        }
    }
}
