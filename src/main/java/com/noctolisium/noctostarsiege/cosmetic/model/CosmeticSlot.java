package com.noctolisium.noctostarsiege.cosmetic.model;

import java.util.Locale;

/**
 * Слоты косметики игрока (строго без оружия и без крыльев).
 */
public enum CosmeticSlot {
    HEAD("head", "cosmetic.noctostarsiege.slot.head", true, "Голова"),
    EARS("ears", "cosmetic.noctostarsiege.slot.ears", true, "Ушки"),
    FACE("face", "cosmetic.noctostarsiege.slot.face", true, "Лицо"),
    NECK("neck", "cosmetic.noctostarsiege.slot.neck", true, "Шея"),
    SHOULDER("shoulder", "cosmetic.noctostarsiege.slot.shoulder", true, "Плечо"),
    BACK("back", "cosmetic.noctostarsiege.slot.back", true, "Спина"),
    TAIL("tail", "cosmetic.noctostarsiege.slot.tail", true, "Хвост"),
    AURA("aura", "cosmetic.noctostarsiege.slot.aura", false, "Аура"),
    TRAIL("trail", "cosmetic.noctostarsiege.slot.trail", false, "След"),
    TITLE("title", "cosmetic.noctostarsiege.slot.title", false, "Титул"),
    NICK_GRADIENT("nick_gradient", "cosmetic.noctostarsiege.slot.nick_gradient", false, "Ник");

    private final String id;
    private final String translationKey;
    private final boolean rendered3D;
    private final String shortLabel;

    CosmeticSlot(String id, String translationKey, boolean rendered3D, String shortLabel) {
        this.id = id;
        this.translationKey = translationKey;
        this.rendered3D = rendered3D;
        this.shortLabel = shortLabel;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public boolean isRendered3D() {
        return rendered3D;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public static CosmeticSlot fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (CosmeticSlot slot : values()) {
            if (slot.id.equals(norm) || slot.name().equalsIgnoreCase(norm)) {
                return slot;
            }
        }
        return null;
    }
}
