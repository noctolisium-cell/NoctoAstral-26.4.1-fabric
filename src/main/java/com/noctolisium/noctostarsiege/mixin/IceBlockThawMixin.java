package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import com.noctolisium.noctostarsiege.winter.thaw.WinterThawController;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Изолированный миксин оттепели для речного и озёрного льда.
 * При выключенной оттепели мгновенно выходит, не затрагивая ванильное поведение льда.
 */
@Mixin(IceBlock.class)
public abstract class IceBlockThawMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void elayaplus$meltRiverIceDuringThaw(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (!WinterSeasonState.thawActive) {
            return;
        }
        if (WinterThawController.meltBlockIfSeasonal(level, pos)) {
            ci.cancel();
        }
    }
}
