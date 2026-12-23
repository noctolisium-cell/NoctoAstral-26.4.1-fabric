package com.noctolisium.noctostarsiege.donation;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.core.ModPermissions;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.registry.VeteranWhitelistManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Узлы донатной системы, промокодов и ежемесячных наборов, подключаемые под /noctocomand.
 */
public final class DonationCommands {
    private static final long THIRTY_DAYS_MS = 30L * 86_400_000L;

    private DonationCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> buildRedeemNode() {
        return Commands.literal("redeem")
                .then(Commands.argument("code", StringArgument.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String code = StringArgument.getString(ctx, "code");
                            return PromoCodeManager.redeem(player, code) ? 1 : 0;
                        }));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildClaimNode() {
        return Commands.literal("claim").executes(ctx -> executeClaim(ctx.getSource()));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildBadgeNode() {
        return Commands.literal("badge")
                .then(Commands.literal("toggle").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(p);
                    boolean hidden = comp.toggleHideSupporterBadge();
                    p.sendSystemMessage(Component.literal(hidden
                            ? "§7Значок мецената скрыт."
                            : "§6✦ Значок мецената снова отображается."));
                    return 1;
                }));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildReloadNode() {
        return Commands.literal("reload")
                .requires(ModPermissions.require(ModPermissions.RELOAD))
                .executes(ctx -> {
                    PendingRewardsManager.reload();
                    PromoCodeManager.reload();
                    VeteranWhitelistManager.reload();
                    ctx.getSource().sendSuccess(() -> Component.literal("§aКонфиги NoctoStarSiege (промокоды, оффлайн-очередь, вайтлист Истока) перезагружены."), true);
                    return 1;
                });
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildPromoNode() {
        return Commands.literal("promo")
                .requires(ModPermissions.require(ModPermissions.PROMO))
                .then(Commands.literal("create")
                        .then(Commands.argument("code", StringArgument.word())
                                .then(Commands.argument("maxUses", IntegerArgument.integer(-1))
                                        .then(Commands.argument("rewardType", StringArgument.word())
                                                .then(Commands.argument("arg1", StringArgument.word())
                                                        .executes(ctx -> createPromo(ctx.getSource(),
                                                                StringArgument.getString(ctx, "code"),
                                                                IntegerArgument.getInteger(ctx, "maxUses"),
                                                                StringArgument.getString(ctx, "rewardType"),
                                                                StringArgument.getString(ctx, "arg1"),
                                                                1))
                                                        .then(Commands.argument("amount", IntegerArgument.integer(1))
                                                                .executes(ctx -> createPromo(ctx.getSource(),
                                                                        StringArgument.getString(ctx, "code"),
                                                                        IntegerArgument.getInteger(ctx, "maxUses"),
                                                                        StringArgument.getString(ctx, "rewardType"),
                                                                        StringArgument.getString(ctx, "arg1"),
                                                                        IntegerArgument.getInteger(ctx, "amount")))))))));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> buildDonateNode() {
        return Commands.literal("donate")
                .requires(ModPermissions.require(ModPermissions.DONATE))
                .then(Commands.literal("key")
                        .then(Commands.argument("player", StringArgument.word())
                                .then(Commands.argument("keyType", StringArgument.word())
                                        .then(Commands.argument("amount", IntegerArgument.integer(1))
                                                .executes(ctx -> grantOrQueue(ctx.getSource(),
                                                        StringArgument.getString(ctx, "player"),
                                                        "KEY",
                                                        StringArgument.getString(ctx, "keyType"),
                                                        IntegerArgument.getInteger(ctx, "amount")))))))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("player", StringArgument.word())
                                .then(Commands.argument("cosmeticId", StringArgument.word())
                                        .executes(ctx -> grantOrQueue(ctx.getSource(),
                                                StringArgument.getString(ctx, "player"),
                                                "UNLOCK",
                                                StringArgument.getString(ctx, "cosmeticId"),
                                                1)))))
                .then(Commands.literal("sub")
                        .then(Commands.argument("player", StringArgument.word())
                                .then(Commands.argument("tier", StringArgument.word())
                                        .then(Commands.argument("days", IntegerArgument.integer(0))
                                                .executes(ctx -> grantOrQueue(ctx.getSource(),
                                                        StringArgument.getString(ctx, "player"),
                                                        "SUB",
                                                        StringArgument.getString(ctx, "tier"),
                                                        IntegerArgument.getInteger(ctx, "days")))))))
                .then(Commands.literal("pack")
                        .then(Commands.argument("player", StringArgument.word())
                                .then(Commands.argument("packId", StringArgument.word())
                                        .executes(ctx -> grantOrQueue(ctx.getSource(),
                                                StringArgument.getString(ctx, "player"),
                                                "ITEM_PACK",
                                                StringArgument.getString(ctx, "packId"),
                                                1)))))
                .then(Commands.literal("event")
                        .then(Commands.argument("eventType", StringArgument.word())
                                .executes(ctx -> {
                                    GlobalDonationEventHandler.triggerEvent(ctx.getSource().getServer(),
                                            StringArgument.getString(ctx, "eventType"), null);
                                    return 1;
                                })
                                .then(Commands.argument("initiator", StringArgument.word())
                                        .executes(ctx -> {
                                            GlobalDonationEventHandler.triggerEvent(ctx.getSource().getServer(),
                                                    StringArgument.getString(ctx, "eventType"),
                                                    StringArgument.getString(ctx, "initiator"));
                                            return 1;
                                        }))))
                .then(Commands.literal("check")
                        .then(Commands.argument("player", StringArgument.word())
                                .executes(ctx -> checkPlayer(ctx.getSource(), StringArgument.getString(ctx, "player")))));
    }

    private static int createPromo(CommandSourceStack src, String code, int maxUses, String type, String arg1, int amount) {
        String created = PromoCodeManager.createCode(code, maxUses, type, arg1, amount);
        src.sendSuccess(() -> Component.literal("§aСоздан промокод §f" + created + " §7(лимит: " + maxUses + ", награда: "
                + PendingRewardsManager.formatSummary(type, arg1, amount) + ")"), true);
        return 1;
    }

    private static int grantOrQueue(CommandSourceStack src, String targetName, String type, String arg1, int amount) {
        MinecraftServer server = src.getServer();
        ServerPlayer online = server.getPlayerList().getPlayerByName(targetName);
        if (online != null) {
            PendingRewardsManager.applyRewardToOnline(online, type, arg1, amount);
            String desc = PendingRewardsManager.formatSummary(type, arg1, amount);
            online.sendSystemMessage(Component.literal("§6✦ Вы получили награду: §e" + desc));
            src.sendSuccess(() -> Component.literal("§aВыдано онлайн-игроку §f" + online.getScoreboardName() + "§a: " + desc), true);
        } else {
            PendingRewardsManager.enqueue(targetName, type, arg1, amount, "Выдача /noctocomand donate");
            src.sendSuccess(() -> Component.literal("§eИгрок §f" + targetName + " §eоффлайн — награда добавлена в pending_rewards.json."), true);
        }
        return 1;
    }

    private static int checkPlayer(CommandSourceStack src, String targetName) {
        ServerPlayer online = src.getServer().getPlayerList().getPlayerByName(targetName);
        int pending = PendingRewardsManager.countFor(targetName);
        if (online != null) {
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(online);
            long daysLeft = comp.isSupporterActive()
                    ? Math.max(1L, (comp.getSubExpiresAt() - System.currentTimeMillis()) / 86_400_000L)
                    : 0L;
            src.sendSuccess(() -> Component.literal("§bПрофиль " + online.getScoreboardName()
                    + " §7| Подписка: Tier " + comp.getSupporterTierLevel() + " (" + daysLeft + " дн.)"
                    + " | Ключи: winter=" + comp.getKeys("winter") + ", base=" + comp.getKeys("base") + ", style=" + comp.getKeys("style")
                    + " | В очереди: " + pending), false);
        } else {
            src.sendSuccess(() -> Component.literal("§7Игрок " + targetName + " оффлайн. Ожидающих наград в очереди: " + pending), false);
        }
        return 1;
    }

    private static int executeClaim(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        comp.checkSubscriptionExpiry();
        int tier = comp.getSupporterTierLevel();
        if (tier <= 0) {
            player.sendSystemMessage(Component.literal("§7У вас нет активной подписки поддержки (Tier 1 / Tier 2)."));
            return 0;
        }
        long now = System.currentTimeMillis();
        long elapsed = now - comp.getLastMonthlyClaimAt();
        long daysLeftSub = Math.max(1L, (comp.getSubExpiresAt() - now) / 86_400_000L);
        if (elapsed < THIRTY_DAYS_MS) {
            long waitDays = Math.max(1L, (THIRTY_DAYS_MS - elapsed) / 86_400_000L);
            player.sendSystemMessage(Component.literal("§eПодписка Tier " + tier + " активна (осталось " + daysLeftSub
                    + " дн.). Следующий набор через " + waitDays + " дн."));
            return 0;
        }
        int keyReward = tier >= 2 ? 5 : 2;
        comp.addKeys("winter", keyReward);
        comp.setLastMonthlyClaimAt(now);
        player.sendSystemMessage(Component.literal("§6✦ Ежемесячный набор получен: §e+" + keyReward
                + " ключей Новогоднего сундука! §7(Подписка Tier " + tier + ", осталось " + daysLeftSub + " дн.)"));
        return 1;
    }
}
