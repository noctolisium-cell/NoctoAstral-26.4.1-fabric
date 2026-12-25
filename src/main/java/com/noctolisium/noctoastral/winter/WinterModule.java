package com.noctolisium.noctoastral.winter;

import com.noctolisium.noctoastral.winter.command.WinterCommands;
import com.noctolisium.noctoastral.winter.network.WinterNetworking;
import com.noctolisium.noctoastral.winter.registry.WinterBlockEntities;
import com.noctolisium.noctoastral.winter.registry.WinterBlocks;
import com.noctolisium.noctoastral.winter.registry.WinterEntities;
import com.noctolisium.noctoastral.winter.registry.WinterItems;
import com.noctolisium.noctoastral.winter.registry.WinterParticles;
import com.noctolisium.noctoastral.winter.registry.WinterSounds;
import com.noctolisium.noctoastral.winter.state.WinterSeasonState;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WinterModule {
    public static final String MOD_ID = "elayaplus_winter";
    public static final Logger LOGGER = LoggerFactory.getLogger("elayaplus_winter");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("elayaplus_winter", path);
    }

    public static void init() {
        WinterSounds.register();
        WinterParticles.init();
        WinterBlocks.register();
        WinterBlockEntities.register();
        WinterEntities.init();
        WinterItems.register();
        WinterNetworking.registerCommon();
        com.noctolisium.noctoastral.winter.entity.FloatingYearShardManager.register();
        ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> {
            try {
                WinterSeasonState.loadFromServer(server);
            } catch (Exception var2) {
                LOGGER.error("Failed to load ElayaPlus Winter SavedData on SERVER_STARTED", var2);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
            try {
                WinterSeasonState.onServerStopping(server);
            } catch (Exception var2) {
                LOGGER.error("Failed to save ElayaPlus Winter SavedData on SERVER_STOPPING", var2);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
            try {
                WinterSeasonState.tickServer(server);
            } catch (Exception var2) {
                LOGGER.error("Error during ElayaPlus Winter server tick", var2);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
            try {
                ServerPlayer player = handler.getPlayer();
                WinterNetworking.syncToPlayer(player);
                WinterNetworking.syncAllCosmeticsTo(server, player);
                WinterNetworking.broadcastCosmetics(server, player, WinterSeasonState.getCosmetics(player.getUUID()));
                player.level().playSound(null, player.blockPosition(), WinterSounds.COSMETIC_JOIN_CHIME, SoundSource.PLAYERS, 0.45F, 1.0F);
            } catch (Exception var4) {
                LOGGER.error("Failed to sync ElayaPlus Winter state on player join", var4);
            }
        });
        LOGGER.info("ElayaPlus: Winter Overhaul 2.0 (GeckoLib 5.6) initialized for Minecraft 26.4.1!");
    }
}
