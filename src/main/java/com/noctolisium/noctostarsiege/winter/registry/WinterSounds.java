package com.noctolisium.noctostarsiege.winter.registry;

import com.noctolisium.noctostarsiege.winter.WinterModule;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class WinterSounds {
    public static final SoundEvent STARFALL_AMBIENT = reg("starfall_ambient");
    public static final SoundEvent STARFALL_PRELUDE = reg("starfall_prelude");
    public static final SoundEvent STARFALL_WHOOSH = reg("starfall_whoosh");
    public static final SoundEvent STARFALL_IMPACT_FLAME = reg("starfall_impact_flame");
    public static final SoundEvent STARFALL_IMPACT_TIDE = reg("starfall_impact_tide");
    public static final SoundEvent STARFALL_IMPACT_ECHO = reg("starfall_impact_echo");
    public static final SoundEvent STARFALL_IMPACT_STORM = reg("starfall_impact_storm");
    public static final SoundEvent STARFALL_FINALE = reg("starfall_finale");
    public static final SoundEvent STARFALL_SHARD_PICKUP = reg("starfall_shard_pickup");
    public static final SoundEvent WINTER_PLAZA_AMBIENT = reg("winter_plaza_ambient");
    public static final SoundEvent WINTER_BLIZZARD_GUST = reg("winter_blizzard_gust");
    public static final SoundEvent WINTER_FROST_CHIME = reg("winter_frost_chime");
    public static final SoundEvent WINTER_THAW_MELT = reg("winter_thaw_melt");
    public static final SoundEvent WINTER_WISH_CAST = reg("winter_wish_cast");
    public static final SoundEvent WINTER_LANTERN_RELEASE = reg("winter_lantern_release");
    public static final SoundEvent WINTER_CONSTELLATION_FORGE = reg("winter_constellation_forge");
    public static final SoundEvent COSMETIC_JOIN_CHIME = reg("cosmetic_join_chime");
    public static final SoundEvent COSMETIC_GUI_OPEN = reg("cosmetic_gui_open");
    public static final SoundEvent COSMETIC_AURA_EQUIP = reg("cosmetic_aura_equip");
    public static final SoundEvent COSMETIC_AURA_CLEAR = reg("cosmetic_aura_clear");
    public static final SoundEvent COSMETIC_HOLO_PLACE = reg("cosmetic_holo_place");

    private static SoundEvent reg(String path) {
        Identifier id = WinterModule.id(path);
        return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
    }
}
