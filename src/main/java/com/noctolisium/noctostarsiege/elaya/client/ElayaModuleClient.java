package com.noctolisium.noctostarsiege.elaya.client;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaEntities;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.entity.OrbitalStrikeEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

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

        for (String name : ElayaParticles.ALL.keySet()) {
            ResourceKey<ParticleProvider<?>> key = ResourceKey.create(ClientRegistries.PARTICLE_PROVIDER, ElayaModule.id(name));
            Registry.register(BuiltInClientRegistries.PARTICLE_PROVIDER, key, new ElayaSpriteParticle.Provider(name));
        }
    }
}
