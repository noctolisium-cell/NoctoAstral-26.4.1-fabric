package com.noctolisium.noctostarsiege.crate;

import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticRarity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Конфигурация сундука-монумента (Модуль 06): веса редкостей, гаранты (pity) и режим Ларца.
 */
public record CrateConfig(
        String crateId,
        String displayName,
        String keyType,
        String collection,
        List<RarityWeight> weights,
        int pityRareEvery,
        CosmeticRarity pityRareMin,
        int pityEpicEvery,
        CosmeticRarity pityEpicMin,
        boolean noDuplicates,
        boolean multiDrop
) {
    public record RarityWeight(CosmeticRarity rarity, int weight) {}

    private static final Map<String, CrateConfig> CONFIGS = new LinkedHashMap<>();

    static {
        CONFIGS.put("winter_2026", new CrateConfig(
                "winter_2026",
                "Новогодний сундук-монумент",
                "winter",
                "winter_2026",
                List.of(
                        new RarityWeight(CosmeticRarity.WINTER_INEY, 52),
                        new RarityWeight(CosmeticRarity.WINTER_MERTSANIE, 30),
                        new RarityWeight(CosmeticRarity.WINTER_BURYA, 14),
                        new RarityWeight(CosmeticRarity.WINTER_EFIR, 4)
                ),
                10, CosmeticRarity.WINTER_MERTSANIE,
                25, CosmeticRarity.WINTER_BURYA,
                true, true
        ));

        CONFIGS.put("base", new CrateConfig(
                "base",
                "Сундук Фрагментов",
                "base",
                "base",
                List.of(
                        new RarityWeight(CosmeticRarity.FRAGMENT_OSKOLOK, 58),
                        new RarityWeight(CosmeticRarity.FRAGMENT_GRAN, 32),
                        new RarityWeight(CosmeticRarity.FRAGMENT_TALISMAN, 10)
                ),
                10, CosmeticRarity.FRAGMENT_GRAN,
                25, CosmeticRarity.FRAGMENT_TALISMAN,
                true, false
        ));
    }

    public static CrateConfig get(String crateId) {
        return CONFIGS.getOrDefault(crateId, CONFIGS.get("winter_2026"));
    }
}
