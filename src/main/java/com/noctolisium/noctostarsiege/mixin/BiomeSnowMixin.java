package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Biome.class})
public class BiomeSnowMixin {
    private static final int WINTER_GRASS_TINT = 11716815;
    private static final int WINTER_FOLIAGE_TINT = 10204352;
    private static final int WINTER_DRY_FOLIAGE_TINT = 10926788;

    @Inject(
        method = {"hasPrecipitation"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$forceHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = {"getPrecipitationAt"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$forceSnowPrecipitation(BlockPos pos, int seaLevel, CallbackInfoReturnable<Precipitation> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(Precipitation.SNOW);
        }
    }

    @Inject(
        method = {"coldEnoughToSnow"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$forceColdEnough(BlockPos pos, int seaLevel, CallbackInfoReturnable<Boolean> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = {"warmEnoughToRain"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$neverWarmEnoughToRain(BlockPos pos, int seaLevel, CallbackInfoReturnable<Boolean> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
        method = {"getGrassColor"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$winterGrassColor(double x, double z, CallbackInfoReturnable<Integer> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(11716815);
        }
    }

    @Inject(
        method = {"getFoliageColor"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$winterFoliageColor(CallbackInfoReturnable<Integer> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(10204352);
        }
    }

    @Inject(
        method = {"getDryFoliageColor"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void elayaplus$winterDryFoliageColor(CallbackInfoReturnable<Integer> cir) {
        if ((WinterSeasonState.isSnowEverywhereEffective() && !WinterSeasonState.thawActive)) {
            cir.setReturnValue(10926788);
        }
    }
}
