package com.noctolisium.noctostarsiege.cosmetic.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.noctolisium.noctostarsiege.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctostarsiege.crate.CrateMonumentBlockEntity;
import com.noctolisium.noctostarsiege.crate.CrateNetworking;
import com.noctolisium.noctostarsiege.crate.client.CrateOpeningScreen;
import com.noctolisium.noctostarsiege.tree.ChristmasTreeNetworking;
import com.noctolisium.noctostarsiege.tree.client.ChristmasTreeScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;

/**
 * Клиентская инициализация косметики, сундуков-монументов и наряжаемой ёлки (Модули 01–09).
 */
public final class CosmeticModuleClient {
    private static boolean wardrobeKeyWasDown = false;

    private CosmeticModuleClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(CosmeticNetworking.SyncCosmeticRegistryPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    CosmeticRegistry.applySyncedRegistry(payload.rawJsonEntries());
                    CosmeticGeoRenderer.clearCaches();
                    WardrobeScreen.refreshIfOpen();
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(CosmeticNetworking.OpenWardrobePayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> ctx.client().setScreenAndShow(new WardrobeScreen()))
        );

        // Модуль 06: Сундук-монумент
        ClientPlayNetworking.registerGlobalReceiver(CrateNetworking.OpenCrateGuiS2C.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> ctx.client().setScreenAndShow(new CrateOpeningScreen(payload.pos(), payload.crateId())))
        );

        ClientPlayNetworking.registerGlobalReceiver(CrateNetworking.CrateResultAnimationS2C.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> CrateOpeningScreen.handleSpinResult(payload))
        );

        ClientPlayNetworking.registerGlobalReceiver(CrateNetworking.CrateWorldEffectS2C.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    var level = ctx.client().level;
                    if (level == null) return;
                    if (level.getBlockEntity(payload.pos()) instanceof CrateMonumentBlockEntity be) {
                        be.triggerClientEffect(payload.colorRgb());
                    }
                    DustParticleOptions dust = new DustParticleOptions(payload.colorRgb(), 1.25f);
                    for (int i = 0; i < 24; i++) {
                        double angle = i * (Math.PI * 2.0 / 24.0);
                        level.addParticle(dust,
                                payload.pos().getX() + 1.0 + Math.cos(angle) * 0.7,
                                payload.pos().getY() + 1.4 + (i % 6) * 0.25,
                                payload.pos().getZ() + 1.0 + Math.sin(angle) * 0.7,
                                0.0, 0.08, 0.0);
                    }
                })
        );

        // Модуль 08: Наряжаемая ёлка
        ClientPlayNetworking.registerGlobalReceiver(ChristmasTreeNetworking.OpenTreeGuiS2C.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> ctx.client().setScreenAndShow(new ChristmasTreeScreen(payload.pos(), payload.config())))
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CosmeticRegistry.clearClientCache();
            CosmeticGeoRenderer.clearCaches();
            CosmeticParticleEmitter.clearState();
            wardrobeKeyWasDown = false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            CosmeticClientEffects.onClientTick(mc);

            if (mc.player != null && mc.mouseHandler.isMouseGrabbed()) {
                boolean down = InputConstants.isKeyDown(InputConstants.KEY_K);
                if (down && !wardrobeKeyWasDown) {
                    mc.setScreenAndShow(new WardrobeScreen());
                }
                wardrobeKeyWasDown = down;
            } else {
                wardrobeKeyWasDown = false;
            }
        });
    }
}
