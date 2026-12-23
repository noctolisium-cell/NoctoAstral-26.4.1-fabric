package com.noctolisium.noctostarsiege.cosmetic.vfx;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Трекер ивентовых достижений (Модуль 05), автоматически открывающий 16 титулов без рандома.
 */
public final class WinterAchievementTracker {
    private WinterAchievementTracker() {}

    public static void onPlayerJoin(ServerPlayer player) {
        grantTitle(player, "title_snowball");
        checkCollectionTitles(player);
    }

    public static void onCrateOpened(ServerPlayer player) {
        grantTitle(player, "title_square_guest");
        checkCollectionTitles(player);
    }

    public static void onCustomizedDecor(ServerPlayer player) {
        grantTitle(player, "title_snowman");
    }

    public static void onFestiveLightPlaced(ServerPlayer player) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        int count = comp.incrementStat("festive_lights_placed", 1);
        if (count >= 15) {
            grantTitle(player, "title_garland_keeper");
        }
    }

    public static void onStarfallParticipated(ServerPlayer player) {
        grantTitle(player, "title_star_guest");
    }

    public static void onShardCollected(ServerPlayer player, int amount, boolean duringStarfall) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        if (duringStarfall && comp.incrementStat("starfall_shards", amount) >= 30) {
            grantTitle(player, "title_star_catcher");
        }
        if (comp.incrementStat("total_shards", amount) >= 100) {
            grantTitle(player, "title_shard_seeker");
        }
    }

    public static void onSecretGiftGiven(ServerPlayer player) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        if (comp.incrementStat("gifts_given", 1) >= 3) {
            grantTitle(player, "title_secret_santa");
        }
    }

    public static void onIceCreeperKilled(ServerPlayer player) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        if (comp.incrementStat("ice_creepers_killed", 1) >= 10) {
            grantTitle(player, "title_from_wasteland");
        }
    }

    public static void onSnowDistanceWalked(ServerPlayer player, int blocks) {
        if (blocks <= 0) return;
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        if (comp.incrementStat("snow_blocks_walked", blocks) >= 5000) {
            grantTitle(player, "title_winter_traveler");
        }
    }

    public static void onWishCompleted(ServerPlayer player) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        if (comp.incrementStat("sky_lanterns_launched", 1) >= 5) {
            grantTitle(player, "title_wish_keeper");
        }
    }

    public static void onNewYearCountdown(ServerPlayer player) {
        grantTitle(player, "title_year_keeper");
    }

    public static void checkCollectionTitles(ServerPlayer player) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        int winterTotal = 0;
        int winterOwned = 0;
        for (CosmeticDefinition def : CosmeticRegistry.getAll()) {
            if ("winter_2026".equalsIgnoreCase(def.collection()) && def.slot().isRendered3D()) {
                winterTotal++;
                if (comp.isUnlocked(def.id())) {
                    winterOwned++;
                }
            }
        }
        if (winterOwned >= 5) grantTitle(player, "title_snowflake_catcher");
        if (winterOwned >= 15) grantTitle(player, "title_blizzard_lord");
        if (winterTotal > 0 && winterOwned >= winterTotal) grantTitle(player, "title_elaya_star");
    }

    public static void grantTitle(ServerPlayer player, String titlePath) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        Identifier id = Identifier.fromNamespaceAndPath("noctostarsiege", titlePath);
        if (comp.unlockCosmetic(id, "achievement")) {
            GradientTextHelper.TitleSpec spec = GradientTextHelper.TITLES.get(titlePath);
            String label = spec != null ? spec.displayText() : titlePath;
            player.sendSystemMessage(Component.literal("§b✦ Открыт новый титул: §f" + label + " §7(выберите в гардеробе K)"));
        }
    }
}
