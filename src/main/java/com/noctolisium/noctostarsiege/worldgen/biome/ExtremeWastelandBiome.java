package com.noctolisium.noctostarsiege.worldgen.biome;


import com.noctolisium.noctostarsiege.worldgen.event.StormHeartManager;
import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Custom biome registry key and runtime holder cache for Extreme Wasteland.
 */
public final class ExtremeWastelandBiome {
    public static final ResourceKey<Biome> EXTREME_WASTELAND = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "extreme_wasteland")
    );

    private static volatile Holder<Biome> extremeWastelandHolder;

    private ExtremeWastelandBiome() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            extremeWastelandHolder = server.registryAccess()
                    .lookupOrThrow(Registries.BIOME)
                    .get(EXTREME_WASTELAND)
                    .orElse(null);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> extremeWastelandHolder = null);
        StormHeartManager.register();
    }

    public static Holder<Biome> getHolder() {
        return extremeWastelandHolder;
    }
}
