package com.noctolisium.noctoastral.winter.registry;

import com.noctolisium.noctoastral.winter.WinterModule;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class WinterParticles {
    public static final SimpleParticleType LANTERN_SPARK = register("lantern_spark");
    public static final SimpleParticleType WINTER_STAR = register("winter_star");
    public static final SimpleParticleType FROST_BREATH = register("frost_breath");
    public static final SimpleParticleType CELESTIAL_RING = register("celestial_ring");
    public static final SimpleParticleType WINTER_SNOWFLAKE = register("winter_snowflake");
    public static final SimpleParticleType WINTER_SPARK = register("winter_spark");
    public static final SimpleParticleType STARDUST_MOTE = register("stardust_mote");

    private WinterParticles() {
    }

    private static SimpleParticleType register(String name) {
        return (SimpleParticleType)Registry.register(BuiltInRegistries.PARTICLE_TYPE, WinterModule.id(name), FabricParticleTypes.simple(true));
    }

    public static void init() {
    }
}
