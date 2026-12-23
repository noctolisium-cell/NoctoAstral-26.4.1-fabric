package com.noctolisium.noctostarsiege.crate;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticRarity;
import com.noctolisium.noctostarsiege.cosmetic.registry.CosmeticRegistry;
import com.noctolisium.noctostarsiege.cosmetic.vfx.WinterAchievementTracker;
import com.noctolisium.noctostarsiege.winter.registry.WinterBlocks;
import com.noctolisium.noctostarsiege.winter.registry.WinterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Серверная логика дропа сундуков (Модуль 06):
 * - Проверка и списание ключа
 * - Гарант (pity) на 10-е и 25-е открытие
 * - Защита от повторок с авто-повышением тира при 100% сборе редкости
 * - Режим «Праздничный ларец» (доп. декор + Небесный фонарик)
 * - Немедленное сохранение награды ДО анимации клиента
 */
public final class CrateDropService {
    private static final Random RNG = new Random();

    public record RollOutcome(
            boolean success,
            String errorMessage,
            Identifier wonCosmeticId,
            CosmeticRarity wonRarity,
            String bonusSummary,
            List<Identifier> fakePreviewStrip,
            int updatedPityRare,
            int updatedPityEpic
    ) {}

    private CrateDropService() {}

    public static RollOutcome rollReward(ServerPlayer player, CrateConfig config, BlockPos monumentPos) {
        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);

        if (!comp.consumeKey(config.keyType())) {
            return new RollOutcome(false, "Недостаточно ключей (" + config.keyType() + ")!", null, CosmeticRarity.WINTER_INEY, "", List.of(),
                    comp.getPityRare(config.crateId()), comp.getPityEpic(config.crateId()));
        }

        // Собираем все 3D-предметы этого сундука
        List<CosmeticDefinition> allInCrate = new ArrayList<>();
        for (CosmeticDefinition def : CosmeticRegistry.getAll()) {
            if (def.slot().isRendered3D() && config.collection().equalsIgnoreCase(def.collection())) {
                allInCrate.add(def);
            }
        }
        if (allInCrate.isEmpty()) {
            comp.addKeys(config.keyType(), 1);
            return new RollOutcome(false, "Пул сундука пуст.", null, CosmeticRarity.WINTER_INEY, "", List.of(), 0, 0);
        }

        int pityRare = comp.getPityRare(config.crateId()) + 1;
        int pityEpic = comp.getPityEpic(config.crateId()) + 1;

        // 1. Определяем базовую редкость по весам + гарантам
        CosmeticRarity rolledRarity = rollRarityByWeight(config);
        if (pityEpic >= config.pityEpicEvery() && rolledRarity.getSortOrder() < config.pityEpicMin().getSortOrder()) {
            rolledRarity = config.pityEpicMin();
        } else if (pityRare >= config.pityRareEvery() && rolledRarity.getSortOrder() < config.pityRareMin().getSortOrder()) {
            rolledRarity = config.pityRareMin();
        }

        // 2. Умная защита от повторок + авто-апгрейд тира при 100% сборе
        CosmeticDefinition chosen = null;
        int startIdx = indexOfRarity(config, rolledRarity);
        if (config.noDuplicates()) {
            for (int i = Math.max(0, startIdx); i < config.weights().size(); i++) {
                CosmeticRarity tier = config.weights().get(i).rarity();
                List<CosmeticDefinition> unowned = filterPool(allInCrate, tier, comp, true);
                if (!unowned.isEmpty()) {
                    chosen = unowned.get(RNG.nextInt(unowned.size()));
                    rolledRarity = tier;
                    break;
                }
            }
            // Если выше ничего не осталось — проверяем нижние тиры
            if (chosen == null) {
                for (int i = startIdx - 1; i >= 0; i--) {
                    CosmeticRarity tier = config.weights().get(i).rarity();
                    List<CosmeticDefinition> unowned = filterPool(allInCrate, tier, comp, true);
                    if (!unowned.isEmpty()) {
                        chosen = unowned.get(RNG.nextInt(unowned.size()));
                        rolledRarity = tier;
                        break;
                    }
                }
            }
        }

        StringBuilder bonus = new StringBuilder();

        if (chosen == null) {
            // Собрано 100% коллекции сундука — компенсация набором декора и фонариками
            giveOrDrop(player, new ItemStack(WinterBlocks.FESTIVE_GARLAND, 4));
            giveOrDrop(player, new ItemStack(WinterBlocks.FESTIVE_LANTERN, 2));
            giveOrDrop(player, new ItemStack(WinterItems.SKY_LANTERN, 4));
            chosen = allInCrate.get(RNG.nextInt(allInCrate.size()));
            rolledRarity = chosen.rarity();
            bonus.append("Компенсация 100% коллекции: пак декора + 4 Небесных фонарика");
        } else {
            // Немедленное сохранение ДО анимации
            String tag = (rolledRarity == CosmeticRarity.WINTER_EFIR)
                    ? ("winter_2026_exclusive|" + Instant.now().toString())
                    : config.crateId();
            comp.unlockCosmetic(chosen.id(), tag);
        }

        // Сброс гарантов при выпадении нужной или более высокой редкости
        if (rolledRarity.getSortOrder() >= config.pityRareMin().getSortOrder()) pityRare = 0;
        if (rolledRarity.getSortOrder() >= config.pityEpicMin().getSortOrder()) pityEpic = 0;
        comp.setPity(config.crateId(), pityRare, pityEpic);

        // Режим «Праздничный ларец»
        if (config.multiDrop()) {
            ItemStack decor = switch (RNG.nextInt(4)) {
                case 0 -> new ItemStack(WinterBlocks.FESTIVE_GARLAND, 1 + RNG.nextInt(3));
                case 1 -> new ItemStack(WinterBlocks.FESTIVE_LANTERN, 1 + RNG.nextInt(2));
                case 2 -> new ItemStack(WinterBlocks.HOLIDAY_WREATH, 1 + RNG.nextInt(2));
                default -> new ItemStack(WinterBlocks.GIFT_BOX, 1 + RNG.nextInt(2));
            };
            giveOrDrop(player, decor);
            giveOrDrop(player, new ItemStack(WinterItems.SKY_LANTERN, 1));
            if (!bonus.isEmpty()) bonus.append(" | ");
            bonus.append("+ Декор и Небесный фонарик");
        }

        // Прогресс достижений
        WinterAchievementTracker.onCrateOpened(player);

        // Объявление на площади при выпадении Бури или Эфира
        if (rolledRarity == CosmeticRarity.WINTER_BURYA || rolledRarity == CosmeticRarity.WINTER_EFIR) {
            if (player.level() instanceof ServerLevel sl) {
                sl.playSound(null, monumentPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.15f);
                String colorCode = rolledRarity == CosmeticRarity.WINTER_EFIR ? "§d" : "§9";
                Component announcement = Component.literal(colorCode + "✦ " + player.getGameProfile().name()
                        + " §fвыбил редкий трофей [" + colorCode + rolledRarity.getId() + "§f]: ")
                        .append(Component.translatable(chosen.displayNameKey()));
                for (ServerPlayer nearby : sl.players()) {
                    if (nearby.blockPosition().distSqr(monumentPos) <= 32.0 * 32.0) {
                        nearby.sendSystemMessage(announcement);
                    }
                }
            }
        }

        // Фейковая полоса из 36 карточек для рулетки (индекс 30 — реальный выигрыш)
        List<Identifier> strip = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) {
            if (i == 30) {
                strip.add(chosen.id());
            } else {
                strip.add(allInCrate.get(RNG.nextInt(allInCrate.size())).id());
            }
        }

        // Отправляем мировой эффект всем клиентам рядом
        if (player.level() instanceof ServerLevel sl) {
            CrateNetworking.broadcastWorldEffect(sl, monumentPos, chosen.id(), rolledRarity.getColorRgb());
        }

        return new RollOutcome(true, "", chosen.id(), rolledRarity, bonus.toString(), strip, pityRare, pityEpic);
    }

    private static CosmeticRarity rollRarityByWeight(CrateConfig cfg) {
        int total = 0;
        for (CrateConfig.RarityWeight w : cfg.weights()) total += w.weight();
        int roll = RNG.nextInt(Math.max(1, total));
        int acc = 0;
        for (CrateConfig.RarityWeight w : cfg.weights()) {
            acc += w.weight();
            if (roll < acc) return w.rarity();
        }
        return cfg.weights().getFirst().rarity();
    }

    private static int indexOfRarity(CrateConfig cfg, CosmeticRarity r) {
        for (int i = 0; i < cfg.weights().size(); i++) {
            if (cfg.weights().get(i).rarity() == r) return i;
        }
        return 0;
    }

    private static List<CosmeticDefinition> filterPool(List<CosmeticDefinition> all, CosmeticRarity rarity, PlayerCosmeticComponent comp, boolean unownedOnly) {
        List<CosmeticDefinition> out = new ArrayList<>();
        for (CosmeticDefinition d : all) {
            if (d.rarity() != rarity) continue;
            if (unownedOnly && comp.isUnlocked(d.id())) continue;
            out.add(d);
        }
        return out;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }
}
