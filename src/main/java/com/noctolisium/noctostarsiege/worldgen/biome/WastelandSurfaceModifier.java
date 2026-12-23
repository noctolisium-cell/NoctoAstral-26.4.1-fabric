package com.noctolisium.noctostarsiege.worldgen.biome;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/**
 * Replaces all soil/dirt/surface ground in noctostarsiege:extreme_wasteland with
 * blended glacial ice types (packed ice, blue ice, plain ice), and freezes all
 * surface water bodies into plain ice while preserving vanilla terrain shape.
 */
public final class WastelandSurfaceModifier {
    private WastelandSurfaceModifier() {}

    public static void apply(ChunkAccess chunk, WorldGenRegion region, Set<Holder<Biome>> chunkBiomes, int seaLevel) {
        if (chunkBiomes == null || chunkBiomes.isEmpty()) return;

        boolean containsWasteland = false;
        for (Holder<Biome> biome : chunkBiomes) {
            if (biome.is(ExtremeWastelandBiome.EXTREME_WASTELAND)) {
                containsWasteland = true;
                break;
            }
        }
        if (!containsWasteland) return;

        int minY = chunk.getMinY();
        int maxY = minY + chunk.getHeight() - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int lx = 0; lx < 16; lx++) {
            int worldX = chunk.getPos().getBlockX(lx);
            for (int lz = 0; lz < 16; lz++) {
                int worldZ = chunk.getPos().getBlockZ(lz);
                int topY = Math.min(maxY, chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz) + 1);
                if (topY < minY) continue;

                pos.set(worldX, topY, worldZ);
                if (!region.getBiome(pos).is(ExtremeWastelandBiome.EXTREME_WASTELAND)) {
                    continue;
                }

                int bottomY = Math.max(minY, Math.min(topY - 14, seaLevel - 20));
                int surfaceStoneDepth = 0;
                boolean hitSolidSurface = false;

                for (int y = topY; y >= bottomY; y--) {
                    pos.set(worldX, y, worldZ);
                    BlockState state = chunk.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }

                    // All water in lakes/rivers/pools becomes plain ice
                    if (state.is(Blocks.WATER)) {
                        chunk.setBlockState(pos, Blocks.ICE.defaultBlockState());
                        continue;
                    }

                    // All soil / dirt / grass / snow / sand / gravel / clay becomes mixed ice types
                    if (isSoilOrLooseSurface(state)) {
                        chunk.setBlockState(pos, pickIceVariant(worldX, y, worldZ));
                        hitSolidSurface = true;
                        surfaceStoneDepth++;
                        continue;
                    }

                    // Replace top 3 exposed stone blocks on cliffs/hills with ice crust so no bare soil/rock breaks the wasteland
                    if (!hitSolidSurface && isSurfaceStone(state)) {
                        chunk.setBlockState(pos, pickIceVariant(worldX, y, worldZ));
                        surfaceStoneDepth++;
                        if (surfaceStoneDepth >= 3) {
                            hitSolidSurface = true;
                        }
                        continue;
                    }

                    hitSolidSurface = true;
                }
            }
        }
    }

    private static boolean isSoilOrLooseSurface(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    private static boolean isSurfaceStone(BlockState state) {
        return state.is(Blocks.STONE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.DEEPSLATE);
    }

    /**
     * Smooth deterministic multi-wave glacial pattern:
     * ~55% packed ice, ~25% blue ice veins, ~20% plain ice patches.
     */
    private static BlockState pickIceVariant(int x, int y, int z) {
        double wave1 = Math.sin(x * 0.085 + z * 0.055 + y * 0.12);
        double wave2 = Math.cos(x * 0.045 - z * 0.095 + y * 0.07);
        double detail = Math.sin((x + z) * 0.21 + y * 0.17) * 0.35;
        double value = (wave1 + wave2) * 0.5 + detail;

        if (value > 0.42) {
            return Blocks.BLUE_ICE.defaultBlockState();
        }
        if (value < -0.45) {
            return Blocks.ICE.defaultBlockState();
        }
        return Blocks.PACKED_ICE.defaultBlockState();
    }
}
