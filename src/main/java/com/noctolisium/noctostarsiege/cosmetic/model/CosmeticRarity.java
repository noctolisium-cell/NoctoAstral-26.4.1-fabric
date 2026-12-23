package com.noctolisium.noctostarsiege.cosmetic.model;

import java.util.Locale;

/**
 * Единая система редкостей и цветов NoctoStarSiege 2.8.0.
 */
public enum CosmeticRarity {
    FRAGMENT_OSKOLOK("fragment_oskolok", "cosmetic.noctostarsiege.rarity.fragment_oskolok", 0xC8D0D8, "base", 0, false, false),
    FRAGMENT_GRAN("fragment_gran", "cosmetic.noctostarsiege.rarity.fragment_gran", 0x72E0B5, "base", 1, false, false),
    FRAGMENT_TALISMAN("fragment_talisman", "cosmetic.noctostarsiege.rarity.fragment_talisman", 0xF5B74F, "base", 2, false, false),

    WINTER_INEY("winter_iney", "cosmetic.noctostarsiege.rarity.winter_iney", 0xB8E6FF, "winter_2026", 3, true, false),
    WINTER_MERTSANIE("winter_mertsanie", "cosmetic.noctostarsiege.rarity.winter_mertsanie", 0x5CE1E6, "winter_2026", 4, true, false),
    WINTER_BURYA("winter_burya", "cosmetic.noctostarsiege.rarity.winter_burya", 0x4D8BFF, "winter_2026", 5, true, false),
    WINTER_EFIR("winter_efir", "cosmetic.noctostarsiege.rarity.winter_efir", 0xD4A5FF, "winter_2026", 6, true, true),

    VETERAN_ISTOK("veteran_istok", "cosmetic.noctostarsiege.rarity.veteran_istok", 0xFFD76A, "veteran", 7, false, false);

    private final String id;
    private final String translationKey;
    private final int colorRgb;
    private final String defaultCollection;
    private final int sortOrder;
    private final boolean seasonal;
    private final boolean animatedBorder;

    CosmeticRarity(String id, String translationKey, int colorRgb, String defaultCollection, int sortOrder, boolean seasonal, boolean animatedBorder) {
        this.id = id;
        this.translationKey = translationKey;
        this.colorRgb = colorRgb;
        this.defaultCollection = defaultCollection;
        this.sortOrder = sortOrder;
        this.seasonal = seasonal;
        this.animatedBorder = animatedBorder;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public int getColorRgb() {
        return colorRgb;
    }

    public int getColorArgb() {
        return 0xFF000000 | colorRgb;
    }

    public String getDefaultCollection() {
        return defaultCollection;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isSeasonal() {
        return seasonal;
    }

    public boolean hasAnimatedBorder() {
        return animatedBorder;
    }

    public static CosmeticRarity fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return FRAGMENT_OSKOLOK;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (CosmeticRarity r : values()) {
            if (r.id.equals(norm) || r.name().equalsIgnoreCase(norm)) {
                return r;
            }
        }
        return FRAGMENT_OSKOLOK;
    }
}
