package com.noctolisium.noctoastral.winter.client;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.winter.client.config.WinterClientConfig;
import com.noctolisium.noctoastral.winter.client.gui.CosmeticsStudioScreen;
import com.noctolisium.noctoastral.winter.client.gui.FestiveButton;
import com.noctolisium.noctoastral.winter.client.gui.GiftBoxScreen;
import com.noctolisium.noctoastral.winter.client.gui.HologramEditorScreen;
import com.noctolisium.noctoastral.winter.client.gui.SnowmanCustomizeScreen;
import com.noctolisium.noctoastral.winter.client.render.FallingStarRenderer;
import com.noctolisium.noctoastral.winter.client.render.FestiveSnowmanRenderer;
import com.noctolisium.noctoastral.winter.client.render.FrostVignetteOverlay;
import com.noctolisium.noctoastral.winter.client.render.GiftBoxRenderer;
import com.noctolisium.noctoastral.winter.client.render.HologramProjectorRenderer;
import com.noctolisium.noctoastral.winter.client.render.SkyLanternRenderer;
import com.noctolisium.noctoastral.winter.client.render.WinterClientEffects;
import com.noctolisium.noctoastral.winter.client.render.WinterDecorRenderer;
import com.noctolisium.noctoastral.winter.client.render.YearShardRenderer;
import com.noctolisium.noctoastral.winter.item.YearShardItem;
import com.noctolisium.noctoastral.winter.network.WinterNetworking;
import com.noctolisium.noctoastral.winter.registry.WinterEntities;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.state.WinterSeasonState;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.particle.EndRodParticle.Provider;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class WinterModuleClient {
    public static String clientAura = "none";
    public static String clientTrail = "none";
    public static boolean clientFrostBreath = true;
    public static boolean clientFrostVignette = true;
    private static final Identifier ICO_WINTER = WinterModule.id("textures/gui/icon_winter.png");

    public static void init() {
        WinterClientConfig.load();
        clientFrostBreath = WinterClientConfig.frostBreath;
        clientFrostVignette = WinterClientConfig.frostVignette;
        YearShardItem.clientRendererFactory = element -> () -> new GeoRenderProvider() {
            private GeoItemRenderer<YearShardItem> renderer;

            public GeoItemRenderer<YearShardItem> getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new YearShardRenderer(element);
                }

                return this.renderer;
            }
        };
        ParticleProviderRegistry particles = ParticleProviderRegistry.getInstance();
        particles.register(WinterParticles.LANTERN_SPARK, Provider::new);
        particles.register(WinterParticles.WINTER_STAR, Provider::new);
        particles.register(WinterParticles.FROST_BREATH, Provider::new);
        particles.register(WinterParticles.CELESTIAL_RING, Provider::new);
        particles.register(WinterParticles.WINTER_SNOWFLAKE, Provider::new);
        particles.register(WinterParticles.WINTER_SPARK, Provider::new);
        particles.register(WinterParticles.STARDUST_MOTE, StardustMoteParticle.Provider::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WinterEntities.SKY_LANTERN, SkyLanternRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WinterEntities.FALLING_STAR, FallingStarRenderer::new);
        registerBer("festive_snowman", FestiveSnowmanRenderer::new);
        registerBer("hologram_projector", HologramProjectorRenderer::new);
        registerBer("gift_box", GiftBoxRenderer::new);
        registerBer("winter_decor", WinterDecorRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(WinterNetworking.WinterSyncPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
            WinterSeasonState.snowEverywhere = payload.snowEverywhere();
            WinterSeasonState.thawActive = payload.thawActive();
            WinterSeasonState.auroraEnabled = payload.auroraEnabled();
            WinterSeasonState.starfallActive = payload.starfallActive();
            clientAura = payload.auraId();
            clientTrail = payload.trailId();
            clientFrostBreath = payload.frostBreath();
            clientFrostVignette = payload.frostVignette();
            if (payload.openGuiNow()) {
                ctx.client().setScreenAndShow(new CosmeticsStudioScreen());
            } else if (CosmeticsStudioScreen.activeInstance != null) {
                CosmeticsStudioScreen.activeInstance.refreshFromState();
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(
            WinterNetworking.RemoteCosmeticsPayload.TYPE,
            (payload, ctx) -> ctx.client()
                .execute(() -> WinterClientEffects.updateRemoteCosmetics(payload.playerId(), payload.auraId(), payload.trailId(), payload.frostBreath()))
        );
        ClientPlayNetworking.registerGlobalReceiver(WinterNetworking.OpenBlockGuiPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
            String guiType = payload.guiType();
            if ("snowman".equals(guiType)) {
                ctx.client().setScreenAndShow(new SnowmanCustomizeScreen(payload.pos(), payload.intA(), payload.intB()));
            } else if ("hologram".equals(guiType)) {
                ctx.client().setScreenAndShow(new HologramEditorScreen(payload.pos(), payload.intA(), payload.textA()));
            } else if ("gift_box".equals(guiType)) {
                ctx.client().setScreenAndShow(new GiftBoxScreen(payload.pos(), payload.intA(), payload.textA(), payload.textB()));
            }
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> WinterClientEffects.clearRemoteCosmetics());
        ClientTickEvents.END_CLIENT_TICK.register(WinterClientEffects::onClientTick);
        HudElementRegistry.addLast(WinterModule.id("frost_vignette"), FrostVignetteOverlay::render);
        ScreenEvents.AFTER_INIT
            .register(
                (AfterInit)(client, screen, scaledWidth, scaledHeight) -> {
                    if (screen instanceof InventoryScreen) {
                        Screens.getWidgets(screen)
                            .add(
                                new FestiveButton(
                                    8,
                                    8,
                                    96,
                                    22,
                                    Component.translatable("gui.elayaplus_winter.cosmetics_button"),
                                    client.font,
                                    FestiveButton.Style.WOOD,
                                    ICO_WINTER,
                                    false,
                                    btn -> client.setScreenAndShow(new CosmeticsStudioScreen())
                                )
                            );
                    }
                }
            );
    }

    private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerBer(String id, BlockEntityRendererProvider<T, S> provider) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, WinterModule.id(id), provider);
    }
}
