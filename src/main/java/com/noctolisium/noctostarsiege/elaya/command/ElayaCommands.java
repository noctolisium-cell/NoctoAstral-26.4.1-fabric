package com.noctolisium.noctostarsiege.elaya.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.ModPermissions;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaEntities;
import com.noctolisium.noctostarsiege.elaya.entity.OrbitalStrikeEntity;
import com.noctolisium.noctostarsiege.elaya.item.ElayaItems;
import com.noctolisium.noctostarsiege.elaya.state.ElayaWorldData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Узлы команд ElayaPlus, подключаемые под единую команду /noctocomand.
 */
public final class ElayaCommands {
    private ElayaCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildGiveNode() {
        var giveNode = Commands.literal("give")
                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN));
        for (var entry : ElayaItems.ARTIFACTS.entrySet()) {
            String id = entry.getKey();
            Item item = entry.getValue();
            giveNode.then(Commands.literal(id)
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        player.getInventory().placeItemBackInInventory(new ItemStack(item), Prediction.SERVER_ONLY);
                        ctx.getSource().sendSuccess(() -> Component.literal("Выдан артефакт: " + id), true);
                        return 1;
                    })
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                target.getInventory().placeItemBackInInventory(new ItemStack(item), Prediction.SERVER_ONLY);
                                ctx.getSource().sendSuccess(() -> Component.literal("Выдан артефакт " + id + " игроку " + target.getScoreboardName()), true);
                                return 1;
                            })));
        }
        return giveNode;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildBorderNode() {
        return Commands.literal("border")
                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                .then(Commands.literal("enable").executes(ctx -> setBorder(ctx.getSource(), true)))
                .then(Commands.literal("disable").executes(ctx -> setBorder(ctx.getSource(), false)));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildLoreNode() {
        return Commands.literal("lore")
                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                .then(Commands.literal("place")
                        .then(Commands.argument("kind", StringArgument.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String kind = StringArgument.getString(ctx, "kind");
                                    ElayaWorldData.get(player.level()).addLoreNode(kind, player.blockPosition());
                                    ctx.getSource().sendSuccess(() -> Component.literal("Установлен узел лора: " + kind), true);
                                    return 1;
                                })))
                .then(Commands.literal("clear_nearest").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    boolean removed = ElayaWorldData.get(player.level()).removeNearestNode(player.blockPosition(), 64.0);
                    ctx.getSource().sendSuccess(() -> Component.literal(removed ? "Ближайший узел лора удалён." : "Рядом нет узлов лора."), true);
                    return removed ? 1 : 0;
                }));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildJudgmentNode() {
        return Commands.literal("judgment")
                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                .then(Commands.literal("start")
                        .executes(ctx -> launchOrbitalStrike(ctx.getSource(), (int) OrbitalStrikeEntity.DEFAULT_RADIUS, true))
                        .then(Commands.argument("radius", IntegerArgument.integer(4, 50))
                                .executes(ctx -> launchOrbitalStrike(ctx.getSource(), IntegerArgument.getInteger(ctx, "radius"), true))))
                .then(Commands.literal("strike")
                        .executes(ctx -> launchOrbitalStrike(ctx.getSource(), (int) OrbitalStrikeEntity.DEFAULT_RADIUS, true))
                        .then(Commands.argument("radius", IntegerArgument.integer(4, 50))
                                .executes(ctx -> launchOrbitalStrike(ctx.getSource(), IntegerArgument.getInteger(ctx, "radius"), true))))
                .then(Commands.literal("preview")
                        .executes(ctx -> launchOrbitalStrike(ctx.getSource(), (int) OrbitalStrikeEntity.DEFAULT_RADIUS, false))
                        .then(Commands.argument("radius", IntegerArgument.integer(4, 50))
                                .executes(ctx -> launchOrbitalStrike(ctx.getSource(), IntegerArgument.getInteger(ctx, "radius"), false))))
                .then(Commands.literal("cleanup").executes(ctx -> cleanupJudgment(ctx.getSource())))
                .then(Commands.literal("stop").executes(ctx -> stopOrbitalStrikes(ctx.getSource())));
    }

    private static int setBorder(CommandSourceStack source, boolean enable) {
        ServerLevel target = ElayaWorldData.resolveOverworld(source.getLevel());
        ModComponents.ELAYA_WORLD_STATE.get(target).setBorderLocked(enable);
        source.sendSuccess(() -> Component.literal("Режим границы ElayaPlus: " + (enable ? "включён" : "выключен")), true);
        return 1;
    }

    private static int launchOrbitalStrike(CommandSourceStack source, int radius, boolean destructive) {
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();
        OrbitalStrikeEntity.spawn(level, pos.x, pos.y, pos.z, radius, destructive);
        String mode = destructive ? "БОЕВОЙ" : "ПРЕВЬЮ (без разрушений)";
        source.sendSuccess(() -> Component.literal(String.format(
                "§b[ORBITAL LOCK] §fЗапущена Орбитальная Коррекция (%s, R=%dм) в [%.0f, %.0f, %.0f]",
                mode, radius, pos.x, pos.y, pos.z
        )), true);
        return 1;
    }

    private static int stopOrbitalStrikes(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int removed = 0;
        for (OrbitalStrikeEntity strike : level.getEntities(ElayaEntities.ORBITAL_STRIKE, e -> true)) {
            strike.discard();
            removed++;
        }
        int count = removed;
        source.sendSuccess(() -> Component.literal("Остановлено орбитальных ударов: " + count), true);
        return count;
    }

    private static int cleanupJudgment(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();
        int removed = 0;
        for (OrbitalStrikeEntity strike : level.getEntities(ElayaEntities.ORBITAL_STRIKE, e -> true)) {
            strike.discard();
            removed++;
        }
        AABB box = new AABB(pos.x - 128.0, pos.y - 128.0, pos.z - 128.0, pos.x + 128.0, pos.y + 128.0, pos.z + 128.0);
        for (Display.TextDisplay display : level.getEntities(EntityTypes.TEXT_DISPLAY, box, d -> d.entityTags().contains(OrbitalStrikeEntity.SCAR_TAG))) {
            display.discard();
            removed++;
        }
        int total = removed;
        source.sendSuccess(() -> Component.literal("Очищено объектов Орбитальной Коррекции: " + total), true);
        return total;
    }
}
