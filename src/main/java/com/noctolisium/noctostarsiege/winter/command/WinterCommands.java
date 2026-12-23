package com.noctolisium.noctostarsiege.winter.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.noctolisium.noctostarsiege.core.ModPermissions;
import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import com.noctolisium.noctostarsiege.winter.thaw.WinterThawController;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Узлы зимних команд, подключаемые под единую команду /noctocomand.
 */
public final class WinterCommands {
    private WinterCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildCosmeticsNode() {
        return Commands.literal("cosmetics").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            WinterNetworking.syncToPlayer(player, true);
            return 1;
        });
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildWinterNode() {
        return Commands.literal("winter")
                .requires(ModPermissions.require(ModPermissions.WINTER_ADMIN))
                .then(Commands.literal("snow").executes(ctx -> {
                    WinterSeasonState.setSnowEverywhere(!WinterSeasonState.snowEverywhere);
                    WinterNetworking.syncToAll(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(
                                    WinterSeasonState.snowEverywhere
                                            ? "message.elayaplus_winter.cmd_snow_on"
                                            : "message.elayaplus_winter.cmd_snow_off"
                            ),
                            true
                    );
                    return 1;
                }))
                .then(Commands.literal("thaw").executes(ctx -> {
                    WinterThawController.setThawMode(ctx.getSource().getServer(), !WinterSeasonState.thawActive);
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(
                                    WinterSeasonState.thawActive
                                            ? "message.elayaplus_winter.thaw_on"
                                            : "message.elayaplus_winter.thaw_off"
                            ),
                            true
                    );
                    return 1;
                }))
                .then(Commands.literal("cleanup")
                        .executes(ctx -> runCleanup(ctx.getSource(), 48))
                        .then(Commands.argument("radius", IntegerArgument.integer(8, 128))
                                .executes(ctx -> runCleanup(ctx.getSource(), IntegerArgument.getInteger(ctx, "radius")))))
                .then(Commands.literal("aurora").executes(ctx -> {
                    WinterSeasonState.setAuroraEnabled(!WinterSeasonState.auroraEnabled);
                    WinterNetworking.syncToAll(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(
                                    WinterSeasonState.auroraEnabled
                                            ? "message.elayaplus_winter.cmd_aurora_on"
                                            : "message.elayaplus_winter.cmd_aurora_off"
                            ),
                            true
                    );
                    return 1;
                }))
                .then(Commands.literal("starfall").executes(ctx -> {
                    if (WinterSeasonState.starfallActive) {
                        WinterSeasonState.stopStarfall(ctx.getSource().getServer());
                        ctx.getSource().sendSuccess(() -> Component.translatable("message.elayaplus_winter.cmd_starfall_stop"), true);
                    } else {
                        WinterSeasonState.startStarfall(ctx.getSource().getServer(), 900);
                        ctx.getSource().sendSuccess(() -> Component.translatable("message.elayaplus_winter.cmd_starfall_start"), true);
                    }
                    return 1;
                }))
                .then(Commands.literal("wishes").executes(ctx -> {
                    List<WinterSeasonState.WishEntry> wishes = WinterSeasonState.getWishBook();
                    if (wishes.isEmpty()) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("message.elayaplus_winter.cmd_wishes_empty"), false);
                    } else {
                        int start = Math.max(0, wishes.size() - 10);
                        ctx.getSource().sendSuccess(
                                () -> Component.translatable("message.elayaplus_winter.cmd_wishes_header", wishes.size()), false);
                        for (int i = start; i < wishes.size(); i++) {
                            WinterSeasonState.WishEntry w = wishes.get(i);
                            ctx.getSource().sendSuccess(() -> Component.literal("  • " + w.author() + ": «" + w.message() + "»"), false);
                        }
                    }
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(
                                    "message.elayaplus_winter.cmd_status",
                                    Component.translatable(WinterSeasonState.snowEverywhere ? "message.elayaplus_winter.on" : "message.elayaplus_winter.off"),
                                    Component.translatable(WinterSeasonState.thawActive ? "message.elayaplus_winter.on" : "message.elayaplus_winter.off"),
                                    Component.translatable(WinterSeasonState.auroraEnabled ? "message.elayaplus_winter.on" : "message.elayaplus_winter.off"),
                                    Component.translatable(WinterSeasonState.starfallActive ? "message.elayaplus_winter.active" : "message.elayaplus_winter.idle"),
                                    WinterSeasonState.getWishBook().size()
                            ),
                            false
                    );
                    return 1;
                }));
    }

    private static int runCleanup(CommandSourceStack source, int radius) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            ServerLevel level = player.level();
            WinterSeasonState.CleanupResult res = WinterSeasonState.cleanupArea(level, player.blockPosition(), radius);
            source.sendSuccess(
                    () -> Component.translatable("message.elayaplus_winter.cmd_cleanup_done", radius, res.meltedSnow(), res.meltedIce()), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("message.elayaplus_winter.cmd_cleanup_player_only"));
            return 0;
        }
    }
}
