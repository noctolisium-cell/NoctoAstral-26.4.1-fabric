package com.noctolisium.noctoastral.mixin;

import com.noctolisium.noctoastral.entity.UpgradedMobsHandler;
import com.noctolisium.noctoastral.entity.creeper.SulfurCreeperEntity;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public class CreeperExplodeMixin {
    @Shadow
    private int explosionRadius;

    @Inject(method = "explodeCreeper", at = @At("HEAD"))
    private void x$ex(CallbackInfo ci) {
        Creeper self = (Creeper) (Object) this;
        if (self instanceof SulfurCreeperEntity) {
            // Обычный серный крипер: радиус 12 (сила 12). Заряженный: 60 * 2.0 = 120 (в 5 раз мощнее прежних 24)
            this.explosionRadius = self.isPowered() ? 60 : 12;
        }
        UpgradedMobsHandler.onCreeperExplode(self);
    }
}
