package com.noctolisium.noctostarsiege.cosmetic;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.command.CosmeticCommand;
import com.noctolisium.noctostarsiege.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctostarsiege.cosmetic.registry.VeteranWhitelistManager;
import com.noctolisium.noctostarsiege.cosmetic.vfx.WinterAchievementTracker;
import com.noctolisium.noctostarsiege.crate.CrateNetworking;
import com.noctolisium.noctostarsiege.donation.DonationCommands;
import com.noctolisium.noctostarsiege.donation.GlobalDonationEventHandler;
import com.noctolisium.noctostarsiege.donation.PendingRewardsManager;
import com.noctolisium.noctostarsiege.donation.PromoCodeManager;
import com.noctolisium.noctostarsiege.tree.ChristmasTreeNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * Точка входа общей системы косметики, сундуков, доната, промокодов и наряжаемой ёлки (Модули 01–09).
 */
public final class CosmeticModule {
    private CosmeticModule() {}

    public static void init() {
        CosmeticNetworking.registerCommon();
        CrateNetworking.registerCommon();
        ChristmasTreeNetworking.registerCommon();

        ModPlaceholders.register();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            CosmeticRegistry.reloadFromResources(server.getResourceManager());
            VeteranWhitelistManager.reload();
            PendingRewardsManager.reload();
            PromoCodeManager.reload();
        });

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                CosmeticRegistry.reloadFromResources(resourceManager);
                VeteranWhitelistManager.reload();
                PendingRewardsManager.reload();
                PromoCodeManager.reload();
                CosmeticNetworking.syncRegistryToAll(server);
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            CosmeticNetworking.syncRegistryToPlayer(handler.player);
            VeteranWhitelistManager.applyOnJoin(handler.player);
            PendingRewardsManager.deliverOnJoin(handler.player);
            WinterAchievementTracker.onPlayerJoin(handler.player);
            ModComponents.PLAYER_COSMETICS.sync(handler.player);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> GlobalDonationEventHandler.stopActiveBar());

        ServerTickEvents.END_SERVER_TICK.register(GlobalDonationEventHandler::onServerTick);
    }
}
