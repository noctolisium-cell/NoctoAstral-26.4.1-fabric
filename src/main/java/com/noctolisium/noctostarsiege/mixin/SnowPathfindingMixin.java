package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Позволяет мобам не застревать в сезонных сугробах во время активной зимы.
 * При выключенном зимнем режиме немедленно возвращает управление ванильному коду.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class SnowPathfindingMixin {
    @Inject(method = "getPathTypeFromState", at = @At("HEAD"), cancellable = true)
    private static void elayaplus$walkableSnowdrifts(
            BlockGetter level,
            BlockPos pos,
            CallbackInfoReturnable<PathType> cir
    ) {
        if (!WinterSeasonState.isSnowEverywhereEffective()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) <= 4) {
            cir.setReturnValue(PathType.WALKABLE);
        }
    }
}
