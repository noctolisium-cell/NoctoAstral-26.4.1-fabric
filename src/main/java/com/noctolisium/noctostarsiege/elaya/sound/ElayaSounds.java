package com.noctolisium.noctostarsiege.elaya.sound;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Оригинальные звуковые события ElayaPlus 1.2.3.
 */
public final class ElayaSounds {
    public static final SoundEvent YARILO_DASH1 = register("yarilo_dash1");
    public static final SoundEvent YARILO_OVERHEAT = register("yarilo_overheat");
    public static final SoundEvent YARILO_SLASH = register("yarilo_slash");
    public static final SoundEvent YARILO_TRAIL = register("yarilo_trail");

    public static final SoundEvent TIDE_HEART_CAST = register("tide_heart_cast");
    public static final SoundEvent TIDE_HEART_IMPLODE = register("tide_heart_implode");
    public static final SoundEvent TIDE_CRADLE_OPEN = register("tide_cradle_open");
    public static final SoundEvent TIDE_CRADLE_CLOSE = register("tide_cradle_close");
    public static final SoundEvent TIDE_PULSE_HIT = register("tide_pulse_hit");

    public static final SoundEvent SPARK_FLAME_HIT = register("spark_flame_hit");
    public static final SoundEvent SPARK_FLAME_DASH = register("spark_flame_dash");
    public static final SoundEvent SPARK_FLAME_SUPERNOVA = register("spark_flame_supernova");
    public static final SoundEvent SPARK_FLAME_MAX_HEAT = register("spark_flame_max_heat");

    public static final SoundEvent JUDGMENT_ORBITAL_FULL = register("judgment_orbital_full");
    public static final SoundEvent JUDGMENT_APERTURE_OPEN = register("judgment_aperture_open");
    public static final SoundEvent JUDGMENT_CHARGE_BUILDUP = register("judgment_charge_buildup");
    public static final SoundEvent JUDGMENT_LASER_FIRE = register("judgment_laser_fire");
    public static final SoundEvent JUDGMENT_EXPLOSION_GLOBAL = register("judgment_explosion_global");

    private ElayaSounds() {
    }

    private static SoundEvent register(String path) {
        Identifier id = ElayaModule.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        // Триггерит статическую инициализацию и регистрацию звуков
    }
}
