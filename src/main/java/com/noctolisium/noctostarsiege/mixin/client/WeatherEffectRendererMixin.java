package com.noctolisium.noctostarsiege.mixin.client;

import com.noctolisium.noctostarsiege.client.StormWeatherClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dynamically overrides weather rendering inside active Storm Lantern zones
 * to force snowfall regardless of biome (works natively on both Vulkan and OpenGL).
 */
@Mixin(WeatherEffectRenderer.class)
public class WeatherEffectRendererMixin {
    @Unique
    private Vec3 noctostarsiege$cameraPos = Vec3.ZERO;

    @Unique
    private float noctostarsiege$realRainLevel = 0.0f;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void noctostarsiege$captureCamera(ClientLevel level, float partialTick, Vec3 cameraPos, WeatherRenderState state, CallbackInfo ci) {
        this.noctostarsiege$cameraPos = cameraPos;
        this.noctostarsiege$realRainLevel = 0.0f;
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F")
    )
    private float noctostarsiege$boostStormIntensity(ClientLevel level, float partialTick) {
        float realRain = level.getRainLevel(partialTick);
        this.noctostarsiege$realRainLevel = realRain;
        if (!StormWeatherClient.hasActiveStorms()) {
            return realRain;
        }
        float stormIntensity = StormWeatherClient.getCameraStormIntensity(level, this.noctostarsiege$cameraPos);
        return Math.max(realRain, stormIntensity);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;")
    )
    private Biome.Precipitation noctostarsiege$forceSnowInStorm(ClientLevel level, BlockPos pos) {
        if (StormWeatherClient.hasActiveStorms()) {
            if (StormWeatherClient.isInStorm(level, pos.getX() + 0.5, pos.getZ() + 0.5)) {
                return Biome.Precipitation.SNOW;
            }
            if (this.noctostarsiege$realRainLevel <= 0.0f) {
                return Biome.Precipitation.NONE;
            }
        }
        return level.getPrecipitationAt(pos);
    }
}
