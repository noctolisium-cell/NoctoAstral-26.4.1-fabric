package com.noctolisium.noctoastral.cosmetic.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import net.minecraft.resources.Identifier;

import java.util.Map;

/**
 * Встроенный каталог всей косметики NoctoStarSiege 2.8.0 (Модули 02–05: 88 предметов):
 * - 18 базовых «Фрагментов» (Осколок 6, Грань 7, Талисман 5)
 * - 22 сезонных «Иней» (12) + «Мерцание» (10)
 * - 15 высших «Буря» (7) + «Эфир» (4) + «Исток» (4)
 * - 16 титулов, 7 градиентов ников, 5 следов шагов, 5 аур
 * Любой предмет можно переопределить JSON-файлом в data/noctostarsiege/cosmetics/.
 */
public final class BuiltinCosmeticCatalog {
    private BuiltinCosmeticCatalog() {}

    public static void populate(Map<Identifier, CosmeticDefinition> loaded, Map<Identifier, String> rawMap) {
        // =========================================================================
        // МОДУЛЬ 02: Базовая коллекция «Фрагменты» (18 шт.)
        // =========================================================================
        // Осколок (6)
        add3D(loaded, rawMap, "beanie_hat", "HEAD", null, "fragment_oskolok", "base", null, "crate_base", false, false, "head", false, null,
                v("black", "#1E1E24"), v("white", "#F0F2F5"), v("gray", "#7B848E"), v("red", "#C93B3B"),
                v("blue", "#3B6BC9"), v("green", "#3B8C57"), v("purple", "#7E4BB8"), v("mustard", "#D9A234"));
        add3D(loaded, rawMap, "backward_cap", "HEAD", null, "fragment_oskolok", "base", null, "crate_base", false, false, "head", false, null,
                v("black", "#202226"), v("red", "#C93B3B"), v("navy", "#23395D"), v("white", "#F0F2F5"),
                v("olive", "#6B7B3C"), v("orange", "#E67E22"), v("striped_red_white", "#D94A4A"), v("striped_black_gold", "#D4AF37"));
        add3D(loaded, rawMap, "bow_headband", "HEAD", null, "fragment_oskolok", "base", null, "crate_base", false, false, "head", false, null,
                v("red", "#D63A3A"), v("pink", "#F48FB1"), v("white", "#F5F7FA"), v("black", "#232329"), v("sky_blue", "#64B5F6"), v("lavender", "#B39DDB"));
        add3D(loaded, rawMap, "forehead_bandana", "HEAD", null, "fragment_oskolok", "base", null, "crate_base", false, false, "head", true, null,
                v("red", "#C93B3B"), v("black", "#222228"), v("white", "#F0F2F5"), v("blue", "#3B6BC9"), v("emerald", "#2ECC71"));
        add3D(loaded, rawMap, "round_glasses", "FACE", null, "fragment_oskolok", "base", null, "crate_base", false, true, "head", false, null,
                v("gold", "#E5B94E"), v("silver", "#C4CDD6"), v("black", "#26262B"));
        add3D(loaded, rawMap, "fabric_halfmask", "FACE", null, "fragment_oskolok", "base", null, "crate_base", false, false, "head", false, null,
                v("black", "#1F1F24"), v("white", "#EEF2F5"), v("crimson", "#A92334"), v("fangs_print", "#2B2B33"));

        // Грань (7)
        add3D(loaded, rawMap, "artist_beret", "HEAD", null, "fragment_gran", "base", null, "crate_base", false, false, "head", false, null,
                v("burgundy", "#7A1F33"), v("black", "#222329"), v("cream", "#EFE4CE"), v("cobalt", "#2B54B8"));
        add3D(loaded, rawMap, "frog_bucket_hat", "HEAD", null, "fragment_gran", "base", null, "crate_base", false, false, "head", true, null,
                v("green", "#58B957"), v("pink", "#F28CB1"), v("yellow", "#F2CA4E"), v("mushroom", "#D93838"));
        add3D(loaded, rawMap, "gentleman_top_hat", "HEAD", null, "fragment_gran", "base", null, "crate_base", false, false, "head", false, null,
                v("black_red_ribbon", "#23232A"), v("white_gold_ribbon", "#F2F2F2"), v("purple_silver_ribbon", "#5E3C8A"));
        add3D(loaded, rawMap, "everyday_ushanka", "HEAD", new String[]{"EARS"}, "fragment_gran", "base", null, "crate_base", false, false, "head", true, null,
                v("gray", "#7E8791"), v("brown", "#7A5438"), v("black", "#24242A"));
        add3D(loaded, rawMap, "cowboy_hat", "HEAD", null, "fragment_gran", "base", null, "crate_base", false, false, "head", false, null,
                v("leather_brown", "#8B5A2B"), v("sand_light", "#D9BE8B"), v("midnight_black", "#1E1E26"));
        add3D(loaded, rawMap, "mini_backpack", "BACK", null, "fragment_gran", "base", null, "crate_base", false, false, "body", true, null,
                v("brown_leather", "#8C5A32"), v("red", "#C83E3E"), v("navy", "#263E68"), v("mint", "#6ED6B5"), v("black", "#232429"));
        add3D(loaded, rawMap, "knitted_scarf", "NECK", null, "fragment_gran", "base", null, "crate_base", false, false, "body", true, null,
                v("red", "#C93838"), v("blue", "#3B6BC9"), v("cream", "#EFE4CE"), v("green", "#3B8C57"), v("striped_red_gold", "#D95338"), v("striped_blue_white", "#4F86D9"));

        // Талисман (5)
        add3D(loaded, rawMap, "raccoon_tail", "TAIL", null, "fragment_talisman", "base", null, "crate_base", false, false, "pelvis", true, null,
                v("classic_gray", "#7A828C"), v("snow_raccoon", "#E5EEF5"), v("ginger_raccoon", "#C87038"));
        add3D(loaded, rawMap, "cat_tail", "TAIL", null, "fragment_talisman", "base", null, "crate_base", false, false, "pelvis", true, null,
                v("black", "#1E1E24"), v("white", "#F2F4F8"), v("ginger", "#DF8438"), v("calico", "#E3A869"), v("siamese", "#D8C8B4"));
        add3D(loaded, rawMap, "cat_ears", "EARS", null, "fragment_talisman", "base", null, "crate_base", false, false, "head", true, null,
                v("black", "#1E1E24"), v("white", "#F2F4F8"), v("ginger", "#DF8438"), v("gray_tabby", "#828B94"), v("calico", "#E3A869"), v("siamese", "#D8C8B4"));
        add3D(loaded, rawMap, "fox_ears", "EARS", null, "fragment_talisman", "base", null, "crate_base", false, false, "head", true, null,
                v("red_fox", "#D96528"), v("arctic_white", "#EEF6FC"), v("black_silver", "#323740"), v("fennec", "#E3C391"));
        add3D(loaded, rawMap, "mage_hat", "HEAD", null, "fragment_talisman", "base", null, "crate_base", false, false, "head", true, null,
                v("midnight_blue", "#22356B"), v("forest_green", "#275B3D"), v("amethyst_purple", "#6B3FA0"), v("obsidian_black", "#1A1824"));

        // =========================================================================
        // МОДУЛЬ 03: Сезонные «Иней» (12) + «Мерцание» (10)
        // =========================================================================
        // Иней (12)
        add3D(loaded, rawMap, "santa_hat", "HEAD", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", true, null,
                v("red", "#D93838"), v("blue", "#3B7BD9"), v("green", "#389652"), v("purple", "#824EC2"));
        add3D(loaded, rawMap, "pompom_beanie", "HEAD", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", false, null,
                v("nordic_red", "#C93B3B"), v("nordic_blue", "#3B6BC9"), v("nordic_white", "#EDF3F8"), v("nordic_pine", "#2E6F4E"));
        add3D(loaded, rawMap, "fur_winter_ushanka", "HEAD", new String[]{"EARS"}, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", true, null,
                v("snow_white", "#EFF5FA"), v("frost_blue", "#6CAEE6"), v("burgundy", "#7D2236"));
        add3D(loaded, rawMap, "snowflake_beret", "HEAD", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", false, null,
                v("ice_blue", "#8ED8F8"), v("white", "#F2F6FA"), v("scarlet", "#C9323C"));
        add3D(loaded, rawMap, "ice_diadem", "HEAD", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, true, "head", false, null);
        add3D(loaded, rawMap, "reindeer_antlers_headband", "HEAD", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", false, null,
                v("classic", "#8B5E3C"), v("red_bow", "#D93838"), v("jingle_bell", "#F2C94C"));
        add3D(loaded, rawMap, "fur_hood", "HEAD", new String[]{"EARS"}, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", false, null,
                v("white", "#F2F5F8"), v("wolf_gray", "#7D8690"), v("midnight_blue", "#233459"));
        add3D(loaded, rawMap, "frost_ears", "EARS", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "head", true, null,
                v("icy_blue", "#90DCFF"), v("snow_white", "#F0F8FF"));
        add3D(loaded, rawMap, "frosted_aviators", "FACE", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, true, "head", false, null,
                v("copper", "#C87D4B"), v("steel", "#9BA7B4"));
        add3D(loaded, rawMap, "arctic_fox_tail", "TAIL", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "pelvis", true, null,
                v("pure_white", "#F4F9FD"), v("smoky_blue", "#8CA8C4"));
        add3D(loaded, rawMap, "snowman_scarf", "NECK", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "body", true, null,
                v("red_white", "#D93838"), v("blue_cyan", "#38B6E6"), v("green_gold", "#389652"), v("purple_silver", "#8C5BD9"));
        add3D(loaded, rawMap, "winter_back_wreath", "BACK", null, "winter_iney", "winter_2026", "winter_2026", "crate_winter", false, false, "body", false, null);

        // Мерцание (10)
        add3D(loaded, rawMap, "garland_hat", "HEAD", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, false, "head", false, null,
                v("warm_gold", "#FFD166"), v("multicolor", "#FF6B9D"), v("ice_blue_white", "#7CE8FF"));
        add3D(loaded, rawMap, "lantern_top_hat", "HEAD", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, true, "head", true, null,
                v("black_iron", "#2A2D34"), v("aged_copper", "#B56F45"));
        add3D(loaded, rawMap, "icicle_crown", "HEAD", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, true, "head", false,
                p("minecraft:snowflake", 18, 0.42f, false));
        add3D(loaded, rawMap, "bauble_antlers", "HEAD", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, false, "head", true, null,
                v("gold_baubles", "#F5C542"), v("red_baubles", "#E03E3E"), v("blue_baubles", "#3E95E0"));
        add3D(loaded, rawMap, "star_circlet", "HEAD", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, false, "head", true, null,
                v("gold", "#FFD966"), v("silver", "#D8E6F2"));
        add3D(loaded, rawMap, "owl_hat", "HEAD", new String[]{"EARS"}, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, false, "head", true, null,
                v("snowy_owl", "#F2F6FA"), v("tawny_owl", "#8A6242"));
        add3D(loaded, rawMap, "crystal_halfmask", "FACE", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, true, "head", false, null,
                v("sapphire", "#3A7BD5"), v("amethyst", "#9B59B6"), v("frost_ice", "#7FE8FF"));
        add3D(loaded, rawMap, "snow_leopard_tail", "TAIL", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", false, false, "pelvis", true, null);
        add3D(loaded, rawMap, "shoulder_mini_snowman", "SHOULDER", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", false, false, "shoulder_right", true, null,
                v("red_cap", "#D93838"), v("blue_cap", "#3B82D9"));
        add3D(loaded, rawMap, "mini_lantern_belt", "NECK", null, "winter_mertsanie", "winter_2026", "winter_2026", "crate_winter", true, false, "pelvis", true, null,
                v("warm_amber", "#FFB84D"), v("icy_cyan", "#5CE1E6"));

        // =========================================================================
        // МОДУЛЬ 04: Высшие «Буря» (7), «Эфир» (4), «Исток» (4)
        // =========================================================================
        // Буря (7)
        add3D(loaded, rawMap, "storm_ice_top_hat", "HEAD", null, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "head", false, null);
        add3D(loaded, rawMap, "wasteland_visor_helm", "HEAD", new String[]{"EARS", "FACE"}, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "head", false,
                p("minecraft:cloud", 22, 0.2f, false));
        add3D(loaded, rawMap, "ice_creeper_crown", "HEAD", null, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "head", false,
                p("minecraft:electric_spark", 6, 0.40f, false));
        add3D(loaded, rawMap, "stellar_halo", "HEAD", null, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "floating_head", true, null,
                v("ice_cyan", "#6BE7FF"), v("celestial_gold", "#FFD466"));
        add3D(loaded, rawMap, "blizzard_scarf", "NECK", null, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "body", true,
                p("minecraft:snowflake", 2, 0.45f, true));
        add3D(loaded, rawMap, "shoulder_ice_creeperling", "SHOULDER", null, "winter_burya", "winter_2026", "winter_2026", "crate_winter", true, false, "shoulder_left", true, null);

        // Эфир (3 — строго без расцветок, winter_2026_exclusive)
        add3D(loaded, rawMap, "blue_giant_crown", "HEAD", null, "winter_efir", "winter_2026", "winter_2026_exclusive", "crate_winter", true, true, "floating_head", true,
                p("minecraft:end_rod", 5, 0.52f, false));
        add3D(loaded, rawMap, "four_elements_orbit", "SHOULDER", null, "winter_efir", "winter_2026", "winter_2026_exclusive", "crate_winter", true, false, "floating_body", true,
                p("minecraft:end_rod", 4, 1.32f, false));
        add3D(loaded, rawMap, "floating_sky_lantern", "SHOULDER", null, "winter_efir", "winter_2026", "winter_2026_exclusive", "crate_winter", true, false, "shoulder_right", true,
                p("minecraft:flame", 5, 0.25f, false));

        // Исток (4 — только manual/whitelist)
        add3D(loaded, rawMap, "pioneer_medallion", "NECK", null, "veteran_istok", "veteran", null, "manual", true, false, "body", false, null,
                v("bronze", "#CD7F32"), v("silver", "#D8E2EC"), v("gold", "#FFD76A"));
        add3D(loaded, rawMap, "oldtimer_hat", "HEAD", null, "veteran_istok", "veteran", null, "manual", true, false, "head", false, null);
        add3D(loaded, rawMap, "chronicler_circlet", "HEAD", null, "veteran_istok", "veteran", null, "manual", true, false, "head", true, null);
        add3D(loaded, rawMap, "first_spark_wisp", "SHOULDER", null, "veteran_istok", "veteran", null, "manual", true, false, "shoulder_left", true, null,
                v("warm_gold", "#FFD76A"), v("crimson", "#FF4757"), v("emerald", "#2ED573"), v("azure", "#1E90FF"), v("violet", "#9B59B6"), v("pure_white", "#FFFFFF"));

        // =========================================================================
        // МОДУЛЬ 05: Титулы (16), Градиенты (7), Следы (5), Ауры (5)
        // =========================================================================
        // Титулы (16 — obtain_method: achievement)
        addVfx(loaded, rawMap, "title_snowball", "TITLE", "winter_iney", "winter_2026", "achievement", "#E6F7FF");
        addVfx(loaded, rawMap, "title_winter_traveler", "TITLE", "winter_iney", "winter_2026", "achievement", "#B8E6FF");
        addVfx(loaded, rawMap, "title_square_guest", "TITLE", "winter_iney", "winter_2026", "achievement", "#D1EEFF");
        addVfx(loaded, rawMap, "title_snowman", "TITLE", "winter_iney", "winter_2026", "achievement", "#FFFFFF");
        addVfx(loaded, rawMap, "title_garland_keeper", "TITLE", "winter_mertsanie", "winter_2026", "achievement", "#FFE066");
        addVfx(loaded, rawMap, "title_snowflake_catcher", "TITLE", "winter_mertsanie", "winter_2026", "achievement", "#5CE1E6");
        addVfx(loaded, rawMap, "title_star_guest", "TITLE", "winter_mertsanie", "winter_2026", "achievement", "#C6A8FF");
        addVfx(loaded, rawMap, "title_star_catcher", "TITLE", "winter_mertsanie", "winter_2026", "achievement", "#FFD97D");
        addVfx(loaded, rawMap, "title_wish_keeper", "TITLE", "winter_burya", "winter_2026", "achievement", "#FFCE73");
        addVfx(loaded, rawMap, "title_secret_santa", "TITLE", "winter_burya", "winter_2026", "achievement", "#FF6B6B");
        addVfx(loaded, rawMap, "title_blizzard_lord", "TITLE", "winter_burya", "winter_2026", "achievement", "#4D8BFF");
        addVfx(loaded, rawMap, "title_from_wasteland", "TITLE", "winter_burya", "winter_2026", "achievement", "#8EF0FF");
        addVfx(loaded, rawMap, "title_shard_seeker", "TITLE", "winter_burya", "winter_2026", "achievement", "#B388FF");
        addVfx(loaded, rawMap, "title_elaya_star", "TITLE", "winter_efir", "winter_2026", "achievement", "#D4A5FF");
        addVfx(loaded, rawMap, "title_aurora_child", "TITLE", "winter_efir", "winter_2026", "achievement", "#5CFFB8");
        addVfx(loaded, rawMap, "title_year_keeper", "TITLE", "winter_efir", "winter_2026", "achievement", "#FFE680");

        // Градиенты ников (15 — 7 зимних + 8 разноцветных, npc_trade)
        addVfx(loaded, rawMap, "grad_frost", "NICK_GRADIENT", "winter_mertsanie", "winter_2026", "npc_trade", "#5CE1E6");
        addVfx(loaded, rawMap, "grad_pine", "NICK_GRADIENT", "winter_mertsanie", "winter_2026", "npc_trade", "#2ECC71");
        addVfx(loaded, rawMap, "grad_tangerine", "NICK_GRADIENT", "winter_mertsanie", "winter_2026", "npc_trade", "#FFB347");
        addVfx(loaded, rawMap, "grad_polar_night", "NICK_GRADIENT", "winter_burya", "winter_2026", "npc_trade", "#18DCFF");
        addVfx(loaded, rawMap, "grad_primal_ice", "NICK_GRADIENT", "winter_burya", "winter_2026", "npc_trade", "#00F5D4");
        addVfx(loaded, rawMap, "grad_aurora", "NICK_GRADIENT", "winter_efir", "winter_2026", "npc_trade", "#38EF7D");
        addVfx(loaded, rawMap, "grad_blue_giant", "NICK_GRADIENT", "winter_efir", "winter_2026", "npc_trade", "#48DBFB");
        addVfx(loaded, rawMap, "grad_crimson_flame", "NICK_GRADIENT", "winter_efir", "base", "npc_trade", "#FF2E3B");
        addVfx(loaded, rawMap, "grad_ruby_rose", "NICK_GRADIENT", "winter_burya", "base", "npc_trade", "#E63963");
        addVfx(loaded, rawMap, "grad_sunset_gold", "NICK_GRADIENT", "winter_mertsanie", "base", "npc_trade", "#FF8F1F");
        addVfx(loaded, rawMap, "grad_royal_gold", "NICK_GRADIENT", "winter_efir", "base", "npc_trade", "#FFD700");
        addVfx(loaded, rawMap, "grad_amethyst_dusk", "NICK_GRADIENT", "winter_burya", "base", "npc_trade", "#B5179E");
        addVfx(loaded, rawMap, "grad_emerald_pulse", "NICK_GRADIENT", "winter_mertsanie", "base", "npc_trade", "#2EE59D");
        addVfx(loaded, rawMap, "grad_sakura_blossom", "NICK_GRADIENT", "winter_mertsanie", "base", "npc_trade", "#FF9EBB");
        addVfx(loaded, rawMap, "grad_obsidian_ember", "NICK_GRADIENT", "winter_efir", "base", "npc_trade", "#FF4D4D");

        // Следы шагов (5 — crate_style / npc_trade)
        addVfx(loaded, rawMap, "trail_snowprints", "TRAIL", "winter_mertsanie", "winter_2026", "crate_style", "#E0F7FF");
        addVfx(loaded, rawMap, "trail_ice_crystals", "TRAIL", "winter_mertsanie", "winter_2026", "crate_style", "#7FE8FF");
        addVfx(loaded, rawMap, "trail_candle_sparks", "TRAIL", "winter_mertsanie", "winter_2026", "crate_style", "#FFD166");
        addVfx(loaded, rawMap, "trail_freezing_path", "TRAIL", "winter_burya", "winter_2026", "crate_style", "#4D8BFF");
        addVfx(loaded, rawMap, "trail_stardust", "TRAIL", "winter_burya", "winter_2026", "crate_style", "#C57BFF");

        // Ауры (5 — npc_trade / crate_style)
        addVfx(loaded, rawMap, "aura_blizzard_vortex", "AURA", "winter_burya", "winter_2026", "crate_style", "#B8E6FF");
        addVfx(loaded, rawMap, "aura_ice_orbit", "AURA", "winter_burya", "winter_2026", "crate_style", "#5CE1E6");
        addVfx(loaded, rawMap, "aura_mini_stars", "AURA", "winter_burya", "winter_2026", "crate_style", "#FFE680");
        addVfx(loaded, rawMap, "aura_aurora_ribbon", "AURA", "winter_efir", "winter_2026", "npc_trade", "#38EF7D");
        addVfx(loaded, rawMap, "aura_starfall_constellation", "AURA", "winter_efir", "winter_2026", "npc_trade", "#D4A5FF");
    }

    private static String[] v(String id, String hex) {
        return new String[]{id, hex};
    }

    private static JsonObject p(String type, int rateTicks, float radius, boolean onlyWhenMoving) {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", type);
        obj.addProperty("rate_ticks", rateTicks);
        obj.addProperty("radius", radius);
        obj.addProperty("only_when_moving", onlyWhenMoving);
        return obj;
    }

    private static void add3D(
            Map<Identifier, CosmeticDefinition> loaded,
            Map<Identifier, String> rawMap,
            String id,
            String slot,
            String[] conflicts,
            String rarity,
            String collection,
            String seasonLock,
            String obtainMethod,
            boolean emissive,
            boolean translucent,
            String anchor,
            boolean hasAnim,
            JsonObject particles,
            String[]... variants
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("id", "noctostarsiege:" + id);
        root.addProperty("display_name_key", "cosmetic.noctostarsiege." + id + ".name");
        root.addProperty("lore_key", "cosmetic.noctostarsiege." + id + ".lore");
        root.addProperty("slot", slot);
        JsonArray conf = new JsonArray();
        if (conflicts != null) {
            for (String c : conflicts) conf.add(c);
        }
        root.add("conflicts_with", conf);
        root.addProperty("rarity", rarity);
        root.addProperty("collection", collection);
        if (seasonLock != null) root.addProperty("season_lock", seasonLock);
        root.addProperty("obtain_method", obtainMethod);
        root.addProperty("obtain_hint_key", "cosmetic.noctostarsiege.hint." + obtainMethod);
        root.addProperty("hide_when_helmet_equipped", false);

        JsonObject model = new JsonObject();
        model.addProperty("geo", "noctostarsiege:geckolib/models/cosmetics/" + id + ".geo.json");
        if (hasAnim) {
            model.addProperty("animation", "noctostarsiege:geckolib/animations/cosmetics/" + id + ".animation.json");
        }
        model.addProperty("emissive", emissive);
        model.addProperty("translucent", translucent);
        model.addProperty("anchor_bone", anchor);
        root.add("model", model);

        JsonArray vars = new JsonArray();
        if (variants == null || variants.length == 0) {
            JsonObject defVar = new JsonObject();
            defVar.addProperty("id", "default");
            defVar.addProperty("name_key", "cosmetic.noctostarsiege.variant.default");
            defVar.addProperty("texture", "noctostarsiege:textures/cosmetics/" + id + ".png");
            defVar.addProperty("preview_hex", "#FFFFFF");
            defVar.addProperty("unlocked_by_default", true);
            vars.add(defVar);
        } else {
            for (int i = 0; i < variants.length; i++) {
                JsonObject vo = new JsonObject();
                vo.addProperty("id", variants[i][0]);
                vo.addProperty("name_key", "cosmetic.noctostarsiege.variant." + variants[i][0]);
                vo.addProperty("texture", "noctostarsiege:textures/cosmetics/" + id + "_" + variants[i][0] + ".png");
                vo.addProperty("preview_hex", variants[i][1]);
                vo.addProperty("unlocked_by_default", i == 0);
                vars.add(vo);
            }
        }
        root.add("variants", vars);
        if (particles != null) {
            root.add("particles", particles);
        }

        String raw = root.toString();
        CosmeticDefinition def = CosmeticDefinition.fromJson(root);
        loaded.put(def.id(), def);
        rawMap.put(def.id(), raw);
    }

    private static void addVfx(
            Map<Identifier, CosmeticDefinition> loaded,
            Map<Identifier, String> rawMap,
            String id,
            String slot,
            String rarity,
            String collection,
            String obtainMethod,
            String previewHex
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("id", "noctostarsiege:" + id);
        root.addProperty("display_name_key", "cosmetic.noctostarsiege." + id + ".name");
        root.addProperty("lore_key", "cosmetic.noctostarsiege." + id + ".lore");
        root.addProperty("slot", slot);
        root.add("conflicts_with", new JsonArray());
        root.addProperty("rarity", rarity);
        root.addProperty("collection", collection);
        root.addProperty("obtain_method", obtainMethod);
        root.addProperty("obtain_hint_key", "cosmetic.noctostarsiege.hint." + obtainMethod);
        root.addProperty("hide_when_helmet_equipped", false);

        JsonArray vars = new JsonArray();
        JsonObject vo = new JsonObject();
        vo.addProperty("id", "default");
        vo.addProperty("name_key", "cosmetic.noctostarsiege.variant.default");
        vo.addProperty("preview_hex", previewHex);
        vo.addProperty("unlocked_by_default", true);
        vars.add(vo);
        root.add("variants", vars);

        String raw = root.toString();
        CosmeticDefinition def = CosmeticDefinition.fromJson(root);
        loaded.put(def.id(), def);
        rawMap.put(def.id(), raw);
    }
}
