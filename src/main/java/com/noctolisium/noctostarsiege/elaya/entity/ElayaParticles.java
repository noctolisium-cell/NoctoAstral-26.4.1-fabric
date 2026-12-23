package com.noctolisium.noctostarsiege.elaya.entity;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ElayaParticles {
    public static final Map<String, SimpleParticleType> ALL = new LinkedHashMap<>();

    public static SimpleParticleType FLAME_EMBER_ORBIT;
    public static SimpleParticleType SOLAR_ARC;
    public static SimpleParticleType SUPERNOVA_RING;

    private static final List<String> NAMES = List.of(
            "amber_glyph", "arilo_ember", "astro_rune", "celestial_ring", "celestial_slash",
            "celestial_star", "crimson_slash", "drill_spark", "echo_ripple", "eclipse_wisp",
            "hex_rain", "ink_splatter", "memory_mote", "sculk_cleave", "seraph_feather",
            "sift_pulse", "signal_glitch", "tidal_bubble", "tidal_wave",
            "flame_ember_orbit", "solar_arc", "supernova_ring"
    );

    private ElayaParticles() {
    }

    public static void init() {
        for (String name : NAMES) {
            SimpleParticleType type = Registry.register(
                    BuiltInRegistries.PARTICLE_TYPE,
                    ElayaModule.id(name),
                    FabricParticleTypes.simple()
            );
            ALL.put(name, type);
        }
        FLAME_EMBER_ORBIT = ALL.get("flame_ember_orbit");
        SOLAR_ARC = ALL.get("solar_arc");
        SUPERNOVA_RING = ALL.get("supernova_ring");
    }
}
