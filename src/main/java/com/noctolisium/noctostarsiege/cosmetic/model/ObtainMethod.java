package com.noctolisium.noctostarsiege.cosmetic.model;

import java.util.Locale;

/**
 * Способ получения косметического предмета для отображения подсказки под замочком в GUI.
 */
public enum ObtainMethod {
    CRATE_BASE("crate_base", "cosmetic.noctostarsiege.hint.crate_base"),
    CRATE_WINTER("crate_winter", "cosmetic.noctostarsiege.hint.crate_winter"),
    CRATE_STYLE("crate_style", "cosmetic.noctostarsiege.hint.crate_style"),
    NPC_TRADE("npc_trade", "cosmetic.noctostarsiege.hint.npc_trade"),
    ACHIEVEMENT("achievement", "cosmetic.noctostarsiege.hint.achievement"),
    SUPPORTER_SUB("supporter_sub", "cosmetic.noctostarsiege.hint.supporter_sub"),
    MANUAL("manual", "cosmetic.noctostarsiege.hint.manual");

    private final String id;
    private final String defaultHintKey;

    ObtainMethod(String id, String defaultHintKey) {
        this.id = id;
        this.defaultHintKey = defaultHintKey;
    }

    public String getId() {
        return id;
    }

    public String getDefaultHintKey() {
        return defaultHintKey;
    }

    public static ObtainMethod fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return MANUAL;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (ObtainMethod method : values()) {
            if (method.id.equals(norm) || method.name().equalsIgnoreCase(norm)) {
                return method;
            }
        }
        return MANUAL;
    }
}
