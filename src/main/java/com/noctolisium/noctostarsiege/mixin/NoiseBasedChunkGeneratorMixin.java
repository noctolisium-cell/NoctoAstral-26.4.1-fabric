package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.worldgen.biome.WastelandSurfaceModifier;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Replaces soil with mixed ice types and water bodies with plain ice
 * inside noctostarsiege:extreme_wasteland right after vanilla terrain generation.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
    @Shadow
    public abstract int getSeaLevel();

    @Inject(method = "buildTerrain", at = @At("RETURN"), cancellable = true)
    private void nocto$applyWastelandIceSurface(
            ChunkAccess chunk,
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            WorldGenRegion region,
            Set<Holder<Biome>> biomes,
            CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        int seaLevel = this.getSeaLevel();
        cir.setReturnValue(cir.getReturnValue().thenApply(builtChunk -> {
            WastelandSurfaceModifier.apply(builtChunk, region, biomes, seaLevel);
            return builtChunk;
        }));
    }
}
