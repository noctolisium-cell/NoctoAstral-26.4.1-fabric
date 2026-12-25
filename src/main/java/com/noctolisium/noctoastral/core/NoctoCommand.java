package com.noctolisium.noctoastral.core;

import com.noctolisium.noctoastral.cosmetic.command.CosmeticCommand;
import com.noctolisium.noctoastral.donation.DonationCommands;
import com.noctolisium.noctoastral.elaya.command.ElayaCommands;
import com.noctolisium.noctoastral.winter.command.WinterCommands;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * Единственная корневая команда всего мода: /noctocomand.
 * Объединяет все игровые и админские подкоманды (ElayaPlus, Winter, Wardrobe, Donation, Mobs).
 */
public final class NoctoCommand {
    private static final String BLACKLIST_TAG = "upgradedmobs.blacklist";

    private NoctoCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("noctocomand")
                        .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                        .executes(ctx -> sendHelp(ctx.getSource()))
                        .then(Commands.literal("help").executes(ctx -> sendHelp(ctx.getSource())))
                        // Игровые команды (доступны всем игрокам; админ-подкоманды внутри wardrobe защищены правами)
                        .then(CosmeticCommand.buildWardrobeNode())
                        .then(WinterCommands.buildCosmeticsNode())
                        .then(DonationCommands.buildClaimNode())
                        .then(DonationCommands.buildBadgeNode())
                        .then(DonationCommands.buildRedeemNode())
                        // Админ-команды (каждая защищена своим узлом ModPermissions)
                        .then(ElayaCommands.buildJudgmentNode())
                        .then(ElayaCommands.buildGiveNode())
                        .then(ElayaCommands.buildBorderNode())
                        .then(ElayaCommands.buildLoreNode())
                        .then(WinterCommands.buildWinterNode())
                        .then(Commands.literal("watchersky")
                                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                                .executes(ctx -> triggerWatcherSkybox(ctx.getSource()))
                                .then(Commands.literal("off").executes(ctx -> stopWatcherSkybox(ctx.getSource()))))
                        .then(Commands.literal("skybox")
                                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                                .then(Commands.literal("watcher")
                                        .executes(ctx -> triggerWatcherSkybox(ctx.getSource()))
                                        .then(Commands.literal("off").executes(ctx -> stopWatcherSkybox(ctx.getSource()))))
                                .then(Commands.literal("off")
                                        .executes(ctx -> stopWatcherSkybox(ctx.getSource())))
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            int sec = Math.max(0, (WatcherSkyboxManager.ticksRemaining + 19) / 20);
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    WatcherSkyboxManager.active
                                                            ? "§2[Skybox] §aТестовый скайбокс «Око Перехвата» активен (осталось " + sec + " сек)."
                                                            : "§7[Skybox] Тестовый скайбокс выключен."), false);
                                            return 1;
                                        })))
                        .then(DonationCommands.buildDonateNode())
                        .then(DonationCommands.buildPromoNode())
                        .then(DonationCommands.buildReloadNode())
                        .then(Commands.literal("mobs")
                                .requires(ModPermissions.require(ModPermissions.ELAYAPLUS_ADMIN))
                                .then(Commands.literal("status").executes(ctx -> sendMobsStatus(ctx.getSource())))
                                .then(Commands.literal("blacklist")
                                        .then(Commands.argument("target", EntityArgument.entity())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgument.getEntity(ctx, "target");
                                                    target.addTag(BLACKLIST_TAG);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "§aМоб " + target.getDisplayName().getString() + " добавлен в чёрный список усилений."), true);
                                                    return 1;
                                                })))
                                .then(Commands.literal("unblacklist")
                                        .then(Commands.argument("target", EntityArgument.entity())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgument.getEntity(ctx, "target");
                                                    boolean removed = target.removeTag(BLACKLIST_TAG);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(removed
                                                            ? "§aМоб " + target.getDisplayName().getString() + " убран из чёрного списка усилений."
                                                            : "§eУ этого моба не было тега чёрного списка."), true);
                                                    return removed ? 1 : 0;
                                                }))))
                )
        );
    }

    private static int sendHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§b✦ Команды /noctocomand:"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand wardrobe §7— открыть 3D-гардероб"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand cosmetics §7— зимняя студия косметики"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand claim | badge toggle | redeem <код> §7— награды и промокоды"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand judgment start|preview|cleanup|stop [4..50] §7— орбитальный удар"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand winter snow|thaw|cleanup|aurora|starfall|wishes|status §7— зима"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand watchersky [off] §7— тестовый скайбокс с глазами на 30 сек"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand mobs status|blacklist|unblacklist §7— усиленные мобы"), false);
        source.sendSuccess(() -> Component.literal("§f/noctocomand give | border | lore | donate | promo | reload §7— администрирование"), false);
        return 1;
    }

    private static int triggerWatcherSkybox(CommandSourceStack source) {
        WatcherSkyboxManager.start(source.getServer(), WatcherSkyboxManager.DEFAULT_DURATION_TICKS);
        source.sendSuccess(() -> Component.literal("§2[Skybox] §aТестовый скайбокс «Око Перехвата» запущен на 30 секунд."), true);
        return 1;
    }

    private static int stopWatcherSkybox(CommandSourceStack source) {
        WatcherSkyboxManager.stop(source.getServer());
        source.sendSuccess(() -> Component.literal("§7[Skybox] Тестовый скайбокс «Око Перехвата» остановлен."), true);
        return 1;
    }

    private static int sendMobsStatus(CommandSourceStack source) {
        source.sendSuccess(() -> Component.empty()
                .append(Component.literal("✦ NoctoAstral Upgraded Mobs ").withStyle(s -> s.withColor(0x3ED4E0).withBold(true)))
                .append(Component.literal("активен").withStyle(s -> s.withColor(0x39E67A))), false);
        source.sendSuccess(() -> Component.literal(
                "Усилены: Зомби, Утопленники, Пауки, Скелеты, Криперы, Ведьмы, Разбойники, Вызыватели, Бруты, Блейзы, Древние Стражи."
        ).withStyle(s -> s.withColor(0xB9FFFA)), false);
        source.sendSuccess(() -> Component.literal(
                "Исключить моба: /noctocomand mobs blacklist <моб>"
        ).withStyle(s -> s.withColor(0x8698B6)), false);
        return 1;
    }
}
