package com.noctolisium.noctostarsiege.tree;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.Random;

/**
 * Полная модель данных кастомизации Наряжаемой ёлки (Модуль 08).
 */
public record ChristmasTreeConfig(
        GarlandType garlandType,
        GarlandPalette garlandPalette,
        GarlandAnim garlandAnim,
        TinselType tinselType,
        TinselColor tinselColor,
        OrnamentStyle ornamentStyle,
        OrnamentPalette ornamentPalette,
        OrnamentDensity ornamentDensity,
        TopperType topperType,
        SnowLevel snowLevel,
        BaseStyle baseStyle,
        int customGarlandHex
) {
    public enum GarlandType { NONE, CLASSIC_SPIRAL, VERTICAL_DROPS, STAR_LIGHTS, ICE_CRYSTALS }
    public enum GarlandPalette { WARM_GOLD, MULTICOLOR, ICY_BLUE, AURORA, CANDY_RED_WHITE, CUSTOM }
    public enum GarlandAnim { STATIC, BREATHING, RUNNING, TWINKLE }
    public enum TinselType { NONE, FLUFFY_SPIRAL, THIN_RIBBONS, SNOW_BEADS }
    public enum TinselColor { SILVER, GOLD, CRIMSON, CYAN, VIOLET, WHITE_FROST }
    public enum OrnamentStyle { NONE, CLASSIC_BAUBLES, ICE_CRYSTALS, ELAYA_STARS, CONES_AND_BELLS, MIXED }
    public enum OrnamentPalette { RED_GOLD, BLUE_SILVER, PASTEL_WINTER, RAINBOW, MONO_GOLD, MONO_ICE }
    public enum OrnamentDensity { SPARSE, NORMAL, RICH }
    public enum TopperType { NONE, GOLD_STAR, BLUE_GIANT, SPARK_ANGEL, BIG_BOW }
    public enum SnowLevel { NONE, LIGHT_FROST, HEAVY_SNOW }
    public enum BaseStyle { WOOD_CROSS, DECOR_POT, GIFT_SKIRT }

    public static ChristmasTreeConfig classicPreset() {
        return new ChristmasTreeConfig(
                GarlandType.CLASSIC_SPIRAL, GarlandPalette.WARM_GOLD, GarlandAnim.BREATHING,
                TinselType.FLUFFY_SPIRAL, TinselColor.GOLD,
                OrnamentStyle.CLASSIC_BAUBLES, OrnamentPalette.RED_GOLD, OrnamentDensity.NORMAL,
                TopperType.GOLD_STAR, SnowLevel.LIGHT_FROST, BaseStyle.GIFT_SKIRT, 0xFFD166
        );
    }

    public static ChristmasTreeConfig iceElayaPreset() {
        return new ChristmasTreeConfig(
                GarlandType.ICE_CRYSTALS, GarlandPalette.ICY_BLUE, GarlandAnim.TWINKLE,
                TinselType.SNOW_BEADS, TinselColor.WHITE_FROST,
                OrnamentStyle.ICE_CRYSTALS, OrnamentPalette.BLUE_SILVER, OrnamentDensity.RICH,
                TopperType.BLUE_GIANT, SnowLevel.HEAVY_SNOW, BaseStyle.DECOR_POT, 0x5CE1E6
        );
    }

    public static ChristmasTreeConfig auroraPreset() {
        return new ChristmasTreeConfig(
                GarlandType.STAR_LIGHTS, GarlandPalette.AURORA, GarlandAnim.RUNNING,
                TinselType.THIN_RIBBONS, TinselColor.CYAN,
                OrnamentStyle.ELAYA_STARS, OrnamentPalette.PASTEL_WINTER, OrnamentDensity.RICH,
                TopperType.SPARK_ANGEL, SnowLevel.LIGHT_FROST, BaseStyle.GIFT_SKIRT, 0x38EF7D
        );
    }

    public static ChristmasTreeConfig random(Random rng) {
        return new ChristmasTreeConfig(
                GarlandType.values()[1 + rng.nextInt(GarlandType.values().length - 1)],
                GarlandPalette.values()[rng.nextInt(GarlandPalette.values().length - 1)],
                GarlandAnim.values()[rng.nextInt(GarlandAnim.values().length)],
                TinselType.values()[rng.nextInt(TinselType.values().length)],
                TinselColor.values()[rng.nextInt(TinselColor.values().length)],
                OrnamentStyle.values()[1 + rng.nextInt(OrnamentStyle.values().length - 1)],
                OrnamentPalette.values()[rng.nextInt(OrnamentPalette.values().length)],
                OrnamentDensity.values()[rng.nextInt(OrnamentDensity.values().length)],
                TopperType.values()[1 + rng.nextInt(TopperType.values().length - 1)],
                SnowLevel.values()[rng.nextInt(SnowLevel.values().length)],
                BaseStyle.values()[rng.nextInt(BaseStyle.values().length)],
                0x5CE1E6
        );
    }

    public boolean isLit() {
        return garlandType != GarlandType.NONE
                || topperType == TopperType.GOLD_STAR
                || topperType == TopperType.BLUE_GIANT
                || topperType == TopperType.SPARK_ANGEL;
    }

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("garlandType", garlandType.name());
        o.addProperty("garlandPalette", garlandPalette.name());
        o.addProperty("garlandAnim", garlandAnim.name());
        o.addProperty("tinselType", tinselType.name());
        o.addProperty("tinselColor", tinselColor.name());
        o.addProperty("ornamentStyle", ornamentStyle.name());
        o.addProperty("ornamentPalette", ornamentPalette.name());
        o.addProperty("ornamentDensity", ornamentDensity.name());
        o.addProperty("topperType", topperType.name());
        o.addProperty("snowLevel", snowLevel.name());
        o.addProperty("baseStyle", baseStyle.name());
        o.addProperty("customGarlandHex", customGarlandHex);
        return o.toString();
    }

    public static ChristmasTreeConfig fromJson(String raw) {
        if (raw == null || raw.isBlank()) return classicPreset();
        try {
            JsonObject o = JsonParser.parseString(raw).getAsJsonObject();
            return new ChristmasTreeConfig(
                    parseEnum(o, "garlandType", GarlandType.CLASSIC_SPIRAL),
                    parseEnum(o, "garlandPalette", GarlandPalette.WARM_GOLD),
                    parseEnum(o, "garlandAnim", GarlandAnim.BREATHING),
                    parseEnum(o, "tinselType", TinselType.FLUFFY_SPIRAL),
                    parseEnum(o, "tinselColor", TinselColor.GOLD),
                    parseEnum(o, "ornamentStyle", OrnamentStyle.CLASSIC_BAUBLES),
                    parseEnum(o, "ornamentPalette", OrnamentPalette.RED_GOLD),
                    parseEnum(o, "ornamentDensity", OrnamentDensity.NORMAL),
                    parseEnum(o, "topperType", TopperType.GOLD_STAR),
                    parseEnum(o, "snowLevel", SnowLevel.LIGHT_FROST),
                    parseEnum(o, "baseStyle", BaseStyle.GIFT_SKIRT),
                    o.has("customGarlandHex") ? o.get("customGarlandHex").getAsInt() : 0xFFD166
            );
        } catch (Exception ignored) {
            return classicPreset();
        }
    }

    private static <E extends Enum<E>> E parseEnum(JsonObject o, String key, E fallback) {
        if (!o.has(key)) return fallback;
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), o.get(key).getAsString());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public void writeToBuf(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(toJson(), 1024);
    }

    public static ChristmasTreeConfig readFromBuf(RegistryFriendlyByteBuf buf) {
        return fromJson(buf.readUtf(1024));
    }
}
