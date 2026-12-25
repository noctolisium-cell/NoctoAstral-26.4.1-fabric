package com.noctolisium.noctoastral.cosmetic.vfx;

import com.noctolisium.noctoastral.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticSlot;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Посимвольный плавный RGB-градиент (гамма-коррекция + косинусное сглаживание + жирное начертание)
 * для ников и титулов-префиксов (Модуль 05).
 */
public final class GradientTextHelper {
    public record TitleSpec(String displayText, int[] rgbStops, boolean animated, String icon) {}
    public record GradientSpec(int[] rgbStops, boolean animated) {}

    public static final Map<String, TitleSpec> TITLES = new LinkedHashMap<>();
    public static final Map<String, GradientSpec> GRADIENTS = new LinkedHashMap<>();

    static {
        // 16 ивентовых титулов (все с плавными многоточечными градиентами)
        TITLES.put("title_snowball", new TitleSpec("Снежок", new int[]{0xFFFFFF, 0xD9F3FF, 0xA8E0FF}, false, ""));
        TITLES.put("title_winter_traveler", new TitleSpec("Зимний путник", new int[]{0xE8F8FF, 0xA6DCFF, 0x6BB8FF}, false, ""));
        TITLES.put("title_square_guest", new TitleSpec("Гость Площади", new int[]{0xFFF4D6, 0xFFD98E, 0xBEE9FF}, false, ""));
        TITLES.put("title_snowman", new TitleSpec("Снеговик", new int[]{0xFFFFFF, 0xE2F4FF, 0xFFB870}, false, ""));
        TITLES.put("title_garland_keeper", new TitleSpec("Хранитель гирлянд", new int[]{0xFFF099, 0xFFC44D, 0xFF7B54}, false, "❄ "));
        TITLES.put("title_snowflake_catcher", new TitleSpec("Ловец снежинок", new int[]{0xE8FCFF, 0x8CEFFF, 0x43C6E8}, false, "❄ "));
        TITLES.put("title_star_guest", new TitleSpec("Звёздный гость", new int[]{0x7CE8FF, 0xA6C8FF, 0xD29EFF}, false, "✦ "));
        TITLES.put("title_star_catcher", new TitleSpec("Ловец звёзд", new int[]{0xFFE680, 0xFFB86B, 0x6CE6F0}, false, "✦ "));
        TITLES.put("title_wish_keeper", new TitleSpec("Хранитель желаний", new int[]{0xFFE28A, 0xFF9F68, 0xFF6B8B}, false, "✦ "));
        TITLES.put("title_secret_santa", new TitleSpec("Тайный Санта", new int[]{0xFF4757, 0xFF7B6B, 0xFFD93D}, false, "❄ "));
        TITLES.put("title_blizzard_lord", new TitleSpec("Повелитель вьюги", new int[]{0x3B7BFF, 0x74B9FF, 0xD6F1FF}, false, "❄ "));
        TITLES.put("title_from_wasteland", new TitleSpec("Из Пустоши", new int[]{0x5B73FF, 0x67B2FF, 0x9EF5FF}, false, "❄ "));
        TITLES.put("title_shard_seeker", new TitleSpec("Искатель осколков", new int[]{0x5CE1E6, 0x8C9EFF, 0xC688FF}, false, "✦ "));
        TITLES.put("title_elaya_star", new TitleSpec("Звезда Элаи", new int[]{0xFFFFFF, 0x6CEBFF, 0xB892FF, 0xFF9DE2}, true, "✦ "));
        TITLES.put("title_aurora_child", new TitleSpec("Дитя Сияния", new int[]{0x5CFFB8, 0x3AE6FF, 0x9D7BFF, 0xFF7CE5}, true, "✦ "));
        TITLES.put("title_year_keeper", new TitleSpec("Хранитель Года", new int[]{0xFFE680, 0xFFF7D6, 0x80E0FF, 0xB39DFF}, true, "✦ "));

        // 7 базовых/зимних градиентов ников (смягчённые, без резких неоново-синих скачков; мандариновый сохранён)
        GRADIENTS.put("grad_frost", new GradientSpec(new int[]{0xF2FCFF, 0xC4F0FF, 0x8BD9F2}, false));
        GRADIENTS.put("grad_pine", new GradientSpec(new int[]{0x58C98A, 0x9DE084, 0xF2DC7E}, false));
        GRADIENTS.put("grad_tangerine", new GradientSpec(new int[]{0xFFB347, 0xFF7E52, 0xFF4F5E}, false));
        GRADIENTS.put("grad_polar_night", new GradientSpec(new int[]{0x8D82E8, 0xB1A6FF, 0xEAE4FF}, false));
        GRADIENTS.put("grad_primal_ice", new GradientSpec(new int[]{0x8AF0DF, 0x94DAFF, 0xBEC9FF}, false));
        GRADIENTS.put("grad_aurora", new GradientSpec(new int[]{0x84F5BC, 0x86E4FF, 0xC8A4FF, 0xFFA8D6}, true));
        GRADIENTS.put("grad_blue_giant", new GradientSpec(new int[]{0xFFF4D8, 0xBEE8FF, 0x89BEFF, 0xC9B8FF}, true));

        // 8 мягких не-синих градиентов ников (красные, рубиновые, золотые, аметистовые, изумрудные, сакура и т.д.)
        GRADIENTS.put("grad_crimson_flame", new GradientSpec(new int[]{0xE0434E, 0xFF6B57, 0xFFA559, 0xFFE08A}, true));
        GRADIENTS.put("grad_ruby_rose", new GradientSpec(new int[]{0xD9486E, 0xF27493, 0xFFC2D1}, false));
        GRADIENTS.put("grad_sunset_gold", new GradientSpec(new int[]{0xFF6B4A, 0xFFA34D, 0xFFE680}, false));
        GRADIENTS.put("grad_royal_gold", new GradientSpec(new int[]{0xE6B44C, 0xFFE07D, 0xFFF5C8, 0xF5C45E}, true));
        GRADIENTS.put("grad_amethyst_dusk", new GradientSpec(new int[]{0x9B5DE5, 0xD46EC8, 0xFF99C8}, false));
        GRADIENTS.put("grad_emerald_pulse", new GradientSpec(new int[]{0x38C98A, 0x76E8B5, 0xC9FCE0}, false));
        GRADIENTS.put("grad_sakura_blossom", new GradientSpec(new int[]{0xFF7FA8, 0xFFB5CE, 0xFFEBF2}, false));
        GRADIENTS.put("grad_obsidian_ember", new GradientSpec(new int[]{0x7A5C8C, 0xD44D6A, 0xFF7B66, 0xFFB86C}, true));
    }

    private GradientTextHelper() {}

    public static MutableComponent applyGradient(String text, int[] rgbStops, float timePhase) {
        return applyGradient(text, rgbStops, timePhase, true, timePhase != 0f);
    }

    public static MutableComponent applyGradient(String text, int[] rgbStops, float timePhase, boolean bold, boolean cyclic) {
        MutableComponent out = Component.empty();
        if (text == null || text.isEmpty()) return out;
        if (rgbStops == null || rgbStops.length == 0) {
            return Component.literal(text).withStyle(Style.EMPTY.withBold(bold));
        }
        if (rgbStops.length == 1) {
            return Component.literal(text).withStyle(Style.EMPTY.withColor(rgbStops[0] & 0xFFFFFF).withBold(bold));
        }

        int len = text.length();
        for (int i = 0; i < len; i++) {
            float t = len > 1 ? (float) i / (len - 1) : 0f;
            int rgb;
            if (cyclic) {
                float shifted = (t * 0.85f + timePhase) % 1.0f;
                if (shifted < 0f) shifted += 1.0f;
                rgb = sampleCyclicRgb(rgbStops, shifted);
            } else {
                rgb = sampleRgb(rgbStops, t);
            }
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(rgb).withBold(bold)));
        }
        return out;
    }

    /**
     * Плавная перцептивная интерполяция (гамма-коррекция sRGB + косинусное сглаживание),
     * исключающая «грязные» тёмные переходы между контрастными цветами.
     */
    public static int sampleRgb(int[] stops, float t) {
        if (stops.length == 1) return stops[0] & 0xFFFFFF;
        float clamped = Math.max(0f, Math.min(1f, t));
        float scaled = clamped * (stops.length - 1);
        int idx = Math.min((int) scaled, stops.length - 2);
        float frac = smoothCosine(scaled - idx);
        return blendGammaRgb(stops[idx], stops[idx + 1], frac);
    }

    /**
     * Бесшовная циклическая интерполяция для анимированных градиентов (замкнутое кольцо цветов).
     */
    public static int sampleCyclicRgb(int[] stops, float t) {
        if (stops.length == 1) return stops[0] & 0xFFFFFF;
        float wrapped = t % 1.0f;
        if (wrapped < 0f) wrapped += 1.0f;
        float scaled = wrapped * stops.length;
        int idx = ((int) scaled) % stops.length;
        int next = (idx + 1) % stops.length;
        float frac = smoothCosine(scaled - (int) scaled);
        return blendGammaRgb(stops[idx], stops[next], frac);
    }

    private static float smoothCosine(float frac) {
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * Math.max(0f, Math.min(1f, frac))));
    }

    private static int blendGammaRgb(int c1, int c2, float frac) {
        double r1 = Math.pow(((c1 >> 16) & 0xFF) / 255.0, 2.2);
        double g1 = Math.pow(((c1 >> 8) & 0xFF) / 255.0, 2.2);
        double b1 = Math.pow((c1 & 0xFF) / 255.0, 2.2);

        double r2 = Math.pow(((c2 >> 16) & 0xFF) / 255.0, 2.2);
        double g2 = Math.pow(((c2 >> 8) & 0xFF) / 255.0, 2.2);
        double b2 = Math.pow((c2 & 0xFF) / 255.0, 2.2);

        double inv = 1.0 - frac;
        int r = (int) Math.round(Math.pow(r1 * inv + r2 * frac, 1.0 / 2.2) * 255.0);
        int g = (int) Math.round(Math.pow(g1 * inv + g2 * frac, 1.0 / 2.2) * 255.0);
        int b = (int) Math.round(Math.pow(b1 * inv + b2 * frac, 1.0 / 2.2) * 255.0);
        return ((Math.clamp(r, 0, 255) & 0xFF) << 16)
                | ((Math.clamp(g, 0, 255) & 0xFF) << 8)
                | (Math.clamp(b, 0, 255) & 0xFF);
    }

    /**
     * Форматирует отображаемое имя игрока (Титул + значок мецената + Градиент ника) для чата, Tab и Nametag.
     */
    public static Component formatPlayerDisplayName(String plainName, PlayerCosmeticComponent comp, float timePhase) {
        MutableComponent result = Component.empty();

        // Титул-префикс (жирный и плавный)
        EquippedCosmetic titleEq = comp.getEquipped(CosmeticSlot.TITLE);
        if (titleEq != null) {
            TitleSpec spec = TITLES.get(titleEq.id().getPath());
            if (spec != null) {
                float phase = spec.animated() ? timePhase : 0f;
                int bracketColor = spec.rgbStops().length > 0 ? spec.rgbStops()[0] : 0x8A9BB0;
                int endBracketColor = spec.rgbStops().length > 0 ? spec.rgbStops()[spec.rgbStops().length - 1] : 0x8A9BB0;
                result.append(Component.literal("[").withStyle(Style.EMPTY.withColor(bracketColor).withBold(true)));
                result.append(applyGradient(spec.icon() + spec.displayText(), spec.rgbStops(), phase, true, spec.animated()));
                result.append(Component.literal("] ").withStyle(Style.EMPTY.withColor(endBracketColor).withBold(true)));
            }
        }

        // Значок мецената (Tier 1 / Tier 2)
        if (comp.isSupporterActive() && !comp.isHideSupporterBadge()) {
            int badgeColor = comp.getSupporterTierLevel() >= 2 ? 0xD4A5FF : 0xFFD76A;
            result.append(Component.literal("✦ ").withStyle(Style.EMPTY.withColor(badgeColor).withBold(true)));
        }

        // Ник (кастомный градиент Tier 2 или выбранный градиент или обычный)
        int[] customStops = comp.getCustomGradientRgb();
        if (comp.getSupporterTierLevel() >= 2 && customStops != null && customStops.length >= 2) {
            result.append(applyGradient(plainName, customStops, 0f, true, false));
        } else {
            EquippedCosmetic gradEq = comp.getEquipped(CosmeticSlot.NICK_GRADIENT);
            GradientSpec grad = gradEq != null ? GRADIENTS.get(gradEq.id().getPath()) : null;
            if (grad != null) {
                result.append(applyGradient(plainName, grad.rgbStops(), grad.animated() ? timePhase : 0f, true, grad.animated()));
            } else {
                result.append(Component.literal(plainName));
            }
        }
        return result;
    }
}
