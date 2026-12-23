package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.worldgen.biome.ExtremeWastelandBiome;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/**
 * Ensures noctostarsiege:extreme_wasteland is always included in Overworld's possibleBiomes(),
 * even if Suppliers.memoize cached collectPossibleBiomes() before SERVER_STARTING initialized the holder.
 */
@Mixin(BiomeSource.class)
public abstract class BiomeSourceMixin {
    @Inject(method = "possibleBiomes", at = @At("RETURN"), cancellable = true)
    private void nocto$ensureExtremeWastelandInPossibleBiomes(CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        if (!((Object) this instanceof MultiNoiseBiomeSource multi)) {
            return;
        }
        if (!multi.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) {
            return;
        }
        Holder<Biome> wasteland = ExtremeWastelandBiome.getHolder();
        if (wasteland == null) {
            return;
        }
        Set<Holder<Biome>> original = cir.getReturnValue();
        if (!original.contains(wasteland)) {
            Set<Holder<Biome>> copy = new HashSet<>(original);
            copy.add(wasteland);
            cir.setReturnValue(Set.copyOf(copy));
        }
    }
}
