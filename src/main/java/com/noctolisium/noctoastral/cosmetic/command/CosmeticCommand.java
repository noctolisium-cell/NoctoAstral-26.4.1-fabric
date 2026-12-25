package com.noctolisium.noctoastral.cosmetic.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.core.ModPermissions;
import com.noctolisium.noctoastral.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctoastral.cosmetic.network.CosmeticNetworking;
import com.noctolisium.noctoastral.cosmetic.registry.CosmeticRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Узел /noctocomand wardrobe (открытие гардероба + админ-управление косметикой).
 */
public final class CosmeticCommand {
    private CosmeticCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> buildWardrobeNode() {
        return Commands.literal("wardrobe")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    CosmeticNetworking.syncRegistryToPlayer(player);
                    ModComponents.PLAYER_COSMETICS.sync(player);
                    CosmeticNetworking.sendOpenWardrobe(player);
                    return 1;
                })
                .then(Commands.literal("unlock")
                        .requires(ModPermissions.require(ModPermissions.WARDROBE_ADMIN))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("id", StringArgument.string())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String rawId = StringArgument.getString(ctx, "id");
                                            Identifier id = rawId.contains(":")
                                                    ? Identifier.tryParse(rawId)
                                                    : Identifier.tryParse("noctostarsiege:" + rawId);
                                            CosmeticDefinition def = CosmeticRegistry.get(id);
                                            if (def == null) {
                                                ctx.getSource().sendFailure(Component.literal("Косметика не найдена: " + rawId));
                                                return 0;
                                            }
                                            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(target);
                                            comp.unlockCosmetic(def.id(), def.seasonLock());
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Выдана косметика " + def.id() + " игроку " + target.getScoreboardName()), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("unlockall")
                        .requires(ModPermissions.require(ModPermissions.WARDROBE_ADMIN))
                        .executes(ctx -> unlockAllForPlayers(ctx.getSource(), java.util.List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> unlockAllForPlayers(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))))
                .then(Commands.literal("giveall")
                        .requires(ModPermissions.require(ModPermissions.WARDROBE_ADMIN))
                        .executes(ctx -> unlockAllForPlayers(ctx.getSource(), java.util.List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> unlockAllForPlayers(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))))
                .then(Commands.literal("clear")
                        .requires(ModPermissions.require(ModPermissions.WARDROBE_ADMIN))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    ModComponents.PLAYER_COSMETICS.get(target).clearAll();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Косметика сброшена для " + target.getScoreboardName()), true);
                                    return 1;
                                })));
    }

    private static int unlockAllForPlayers(CommandSourceStack source, java.util.Collection<ServerPlayer> targets) {
        int itemCount = 0;
        for (ServerPlayer target : targets) {
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(target);
            int unlockedNow = 0;
            for (CosmeticDefinition def : CosmeticRegistry.getAll()) {
                comp.unlockCosmetic(def.id(), def.seasonLock());
                for (CosmeticDefinition.CosmeticVariant v : def.variants()) {
                    comp.unlockVariant(def.id(), v.id());
                }
                unlockedNow++;
            }
            itemCount = unlockedNow;
            CosmeticNetworking.syncRegistryToPlayer(target);
            ModComponents.PLAYER_COSMETICS.sync(target);
        }
        int finalItemCount = itemCount;
        int playerCount = targets.size();
        if (playerCount == 1) {
            ServerPlayer only = targets.iterator().next();
            source.sendSuccess(() -> Component.literal(
                    "Открыта вся косметика (" + finalItemCount + " шт. со всеми расцветками) для " + only.getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal(
                    "Открыта вся косметика (" + finalItemCount + " шт. со всеми расцветками) для " + playerCount + " игроков"), true);
        }
        return playerCount;
    }
}
