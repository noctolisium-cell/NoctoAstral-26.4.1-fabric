package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.worldgen.biome.ExtremeWastelandBiome;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/**
 * Generates noctostarsiege:extreme_wasteland inside the core of minecraft:ice_spikes,
 * ensuring Extreme Wasteland always spawns surrounded by Ice Spikes without external worldgen libraries.
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {
    // 2 quarts = 8 blocks minimum Ice Spikes border on every side
    @Unique
    private static final int BORDER_QUARTS = 2;

    @Shadow
    public abstract boolean stable(ResourceKey<MultiNoiseBiomeSourceParameterList> key);

    @Shadow
    public abstract Holder<Biome> getNoiseBiome(Climate.TargetPoint targetPoint);

    @Inject(method = "collectPossibleBiomes", at = @At("RETURN"), cancellable = true)
    private void nocto$includeExtremeWasteland(CallbackInfoReturnable<Stream<Holder<Biome>>> cir) {
        if (!this.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) return;
        Holder<Biome> wasteland = ExtremeWastelandBiome.getHolder();
        if (wasteland != null) {
            cir.setReturnValue(Stream.concat(cir.getReturnValue(), Stream.of(wasteland)));
        }
    }

    @Inject(
            method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void nocto$directNoiseBiome(
            int qx, int qy, int qz,
            Climate.Sampler sampler,
            CallbackInfoReturnable<Holder<Biome>> cir
    ) {
        if (!this.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) return;
        Holder<Biome> resolved = nocto$maybeReplaceWithWasteland(cir.getReturnValue(), sampler, qx, qy, qz);
        if (resolved != cir.getReturnValue()) {
            cir.setReturnValue(resolved);
        }
    }

    @Inject(method = "createResolver", at = @At("RETURN"), cancellable = true)
    private void nocto$wrapResolver(Climate.Sampler sampler, CallbackInfoReturnable<NoiseBiomeResolver> cir) {
        if (!this.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) return;
        NoiseBiomeResolver original = cir.getReturnValue();
        cir.setReturnValue((qx, qy, qz) -> nocto$maybeReplaceWithWasteland(original.getNoiseBiome(qx, qy, qz), sampler, qx, qy, qz));
    }

    @Inject(method = "createResolverForChunk", at = @At("RETURN"), cancellable = true)
    private void nocto$wrapChunkResolver(
            Climate.Sampler sampler,
            int startX, int startY, int startZ,
            int sizeX, int sizeY, int sizeZ,
            CallbackInfoReturnable<NoiseBiomeResolver> cir
    ) {
        if (!this.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) return;
        NoiseBiomeResolver original = cir.getReturnValue();
        cir.setReturnValue((qx, qy, qz) -> nocto$maybeReplaceWithWasteland(original.getNoiseBiome(qx, qy, qz), sampler, qx, qy, qz));
    }

    @Unique
    private Holder<Biome> nocto$maybeReplaceWithWasteland(
            Holder<Biome> base,
            Climate.Sampler sampler,
            int qx, int qy, int qz
    ) {
        if (!base.is(Biomes.ICE_SPIKES)) {
            return base;
        }
        Holder<Biome> wasteland = ExtremeWastelandBiome.getHolder();
        if (wasteland == null) {
            return base;
        }
        if (this.getNoiseBiome(sampler.sample(qx + BORDER_QUARTS, qy, qz)).is(Biomes.ICE_SPIKES)
                && this.getNoiseBiome(sampler.sample(qx - BORDER_QUARTS, qy, qz)).is(Biomes.ICE_SPIKES)
                && this.getNoiseBiome(sampler.sample(qx, qy, qz + BORDER_QUARTS)).is(Biomes.ICE_SPIKES)
                && this.getNoiseBiome(sampler.sample(qx, qy, qz - BORDER_QUARTS)).is(Biomes.ICE_SPIKES)) {
            return wasteland;
        }
        return base;
    }
}
