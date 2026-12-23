package com.noctolisium.noctostarsiege.cosmetic.vfx;

import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Посимвольный RGB-градиент для ников и титулов (Модуль 05).
 * Поддерживает статические и анимированные градиенты, а также кастомный градиент подписчика Tier 2.
 */
public final class GradientTextHelper {
    public record TitleSpec(String displayText, int[] rgbStops, boolean animated, String icon) {}
    public record GradientSpec(int[] rgbStops, boolean animated) {}

    public static final Map<String, TitleSpec> TITLES = new LinkedHashMap<>();
    public static final Map<String, GradientSpec> GRADIENTS = new LinkedHashMap<>();

    static {
        // 16 ивентовых титулов
        TITLES.put("title_snowball", new TitleSpec("Снежок", new int[]{0xE6F7FF}, false, ""));
        TITLES.put("title_winter_traveler", new TitleSpec("Зимний путник", new int[]{0xB8E6FF}, false, ""));
        TITLES.put("title_square_guest", new TitleSpec("Гость Площади", new int[]{0xD1EEFF}, false, ""));
        TITLES.put("title_snowman", new TitleSpec("Снеговик", new int[]{0xFFFFFF}, false, ""));
        TITLES.put("title_garland_keeper", new TitleSpec("Хранитель гирлянд", new int[]{0xFFE066, 0xFF9F43}, false, "❄ "));
        TITLES.put("title_snowflake_catcher", new TitleSpec("Ловец снежинок", new int[]{0xA8F0FF, 0x5CE1E6}, false, "❄ "));
        TITLES.put("title_star_guest", new TitleSpec("Звёздный гость", new int[]{0x7CE8FF, 0xC6A8FF}, false, "✦ "));
        TITLES.put("title_star_catcher", new TitleSpec("Ловец звёзд", new int[]{0xFFD97D, 0x5CE1E6}, false, "✦ "));
        TITLES.put("title_wish_keeper", new TitleSpec("Хранитель желаний", new int[]{0xFFCE73, 0xFF8A65}, false, "✦ "));
        TITLES.put("title_secret_santa", new TitleSpec("Тайный Санта", new int[]{0xFF6B6B, 0xFFD93D}, false, "❄ "));
        TITLES.put("title_blizzard_lord", new TitleSpec("Повелитель вьюги", new int[]{0x4D8BFF, 0xB8E6FF}, false, "❄ "));
        TITLES.put("title_from_wasteland", new TitleSpec("Из Пустоши", new int[]{0x5B73FF, 0x8EF0FF}, false, "❄ "));
        TITLES.put("title_shard_seeker", new TitleSpec("Искатель осколков", new int[]{0x6BE7FF, 0xB388FF}, false, "✦ "));
        TITLES.put("title_elaya_star", new TitleSpec("Звезда Элаи", new int[]{0xFFFFFF, 0x5CE1E6, 0xD4A5FF}, true, "✦ "));
        TITLES.put("title_aurora_child", new TitleSpec("Дитя Сияния", new int[]{0x5CFFB8, 0x4DE1FF, 0xC57BFF}, true, "✦ "));
        TITLES.put("title_year_keeper", new TitleSpec("Хранитель Года", new int[]{0xFFE680, 0xFFFFFF, 0x80D4FF}, true, "✦ "));

        // 7 готовых градиентов ников
        GRADIENTS.put("grad_frost", new GradientSpec(new int[]{0xFFFFFF, 0x5CE1E6}, false));
        GRADIENTS.put("grad_pine", new GradientSpec(new int[]{0x2ECC71, 0xF1C40F}, false));
        GRADIENTS.put("grad_tangerine", new GradientSpec(new int[]{0xFFB347, 0xFF4757}, false));
        GRADIENTS.put("grad_polar_night", new GradientSpec(new int[]{0x3B3B98, 0x18DCFF, 0xFFFFFF}, false));
        GRADIENTS.put("grad_primal_ice", new GradientSpec(new int[]{0x00F5D4, 0x3A86FF, 0x778CA3}, false));
        GRADIENTS.put("grad_aurora", new GradientSpec(new int[]{0x38EF7D, 0x00D2FF, 0x9D50BB, 0x38EF7D}, true));
        GRADIENTS.put("grad_blue_giant", new GradientSpec(new int[]{0xFFFFFF, 0x48DBFB, 0x2E86DE, 0xFFFFFF}, true));
    }

    private GradientTextHelper() {}

    public static MutableComponent applyGradient(String text, int[] rgbStops, float timePhase) {
        MutableComponent out = Component.empty();
        if (text == null || text.isEmpty()) return out;
        if (rgbStops == null || rgbStops.length == 0) {
            return Component.literal(text);
        }
        if (rgbStops.length == 1) {
            return Component.literal(text).withStyle(Style.EMPTY.withColor(rgbStops[0] & 0xFFFFFF));
        }

        int len = text.length();
        for (int i = 0; i < len; i++) {
            float t = len > 1 ? (float) i / (len - 1) : 0f;
            float shifted = (t + timePhase) % 1.0f;
            if (shifted < 0f) shifted += 1.0f;
            int rgb = sampleRgb(rgbStops, shifted);
            out.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(Style.EMPTY.withColor(rgb)));
        }
        return out;
    }

    public static int sampleRgb(int[] stops, float t) {
        if (stops.length == 1) return stops[0] & 0xFFFFFF;
        float scaled = Math.max(0f, Math.min(1f, t)) * (stops.length - 1);
        int idx = Math.min((int) scaled, stops.length - 2);
        float frac = scaled - idx;

        int c1 = stops[idx];
        int c2 = stops[idx + 1];
        int r = (int) (((c1 >> 16) & 0xFF) * (1f - frac) + ((c2 >> 16) & 0xFF) * frac);
        int g = (int) (((c1 >> 8) & 0xFF) * (1f - frac) + ((c2 >> 8) & 0xFF) * frac);
        int b = (int) ((c1 & 0xFF) * (1f - frac) + (c2 & 0xFF) * frac);
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    /**
     * Форматирует отображаемое имя игрока (Титул + значок мецената + Градиент ника) для чата, Tab и Nametag.
     */
    public static Component formatPlayerDisplayName(String plainName, PlayerCosmeticComponent comp, float timePhase) {
        MutableComponent result = Component.empty();

        // Титул
        EquippedCosmetic titleEq = comp.getEquipped(CosmeticSlot.TITLE);
        if (titleEq != null) {
            TitleSpec spec = TITLES.get(titleEq.id().getPath());
            if (spec != null) {
                float phase = spec.animated() ? timePhase : 0f;
                result.append(Component.literal("[").withStyle(Style.EMPTY.withColor(0x6D7B8D)));
                result.append(applyGradient(spec.icon() + spec.displayText(), spec.rgbStops(), phase));
                result.append(Component.literal("] ").withStyle(Style.EMPTY.withColor(0x6D7B8D)));
            }
        }

        // Значок мецената (Tier 1 / Tier 2)
        if (comp.isSupporterActive() && !comp.isHideSupporterBadge()) {
            int badgeColor = comp.getSupporterTierLevel() >= 2 ? 0xD4A5FF : 0xFFD76A;
            result.append(Component.literal("✦ ").withStyle(Style.EMPTY.withColor(badgeColor)));
        }

        // Ник (кастомный градиент Tier 2 или выбранный градиент или обычный)
        int[] customStops = comp.getCustomGradientRgb();
        if (comp.getSupporterTierLevel() >= 2 && customStops != null && customStops.length >= 2) {
            result.append(applyGradient(plainName, customStops, 0f));
        } else {
            EquippedCosmetic gradEq = comp.getEquipped(CosmeticSlot.NICK_GRADIENT);
            GradientSpec grad = gradEq != null ? GRADIENTS.get(gradEq.id().getPath()) : null;
            if (grad != null) {
                result.append(applyGradient(plainName, grad.rgbStops(), grad.animated() ? timePhase : 0f));
            } else {
                result.append(Component.literal(plainName));
            }
        }
        return result;
    }
}
