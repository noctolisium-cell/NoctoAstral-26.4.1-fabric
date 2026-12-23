package com.noctolisium.noctostarsiege.mixin;

import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctostarsiege.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctostarsiege.cosmetic.vfx.GradientTextHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

/**
 * Применяет выбранный титул, значок мецената и RGB-градиент ника в чате, Tab-листе и над головой игрока.
 * Кэширует собранный Component, чтобы не пересоздавать текст посимвольно на каждый кадр.
 */
@Mixin(Player.class)
public abstract class PlayerDisplayNameMixin {
    @Unique
    private Component noctostarsiege$cachedDisplayName;
    @Unique
    private long noctostarsiege$cachedStateHash;
    @Unique
    private long noctostarsiege$cachedAnimBucket = -1L;

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void noctostarsiege$applyCosmeticDisplayName(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        try {
            PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(self);
            EquippedCosmetic titleEq = comp.getEquipped(CosmeticSlot.TITLE);
            EquippedCosmetic gradEq = comp.getEquipped(CosmeticSlot.NICK_GRADIENT);
            int tier = comp.getSupporterTierLevel();
            int[] customGrad = comp.getCustomGradientRgb();
            boolean hasCustomGrad = tier >= 2 && customGrad.length >= 2;
            boolean hasBadge = tier > 0 && !comp.isHideSupporterBadge();

            if (titleEq == null && gradEq == null && !hasCustomGrad && !hasBadge) {
                noctostarsiege$cachedDisplayName = null;
                return;
            }

            boolean animated = false;
            if (titleEq != null) {
                GradientTextHelper.TitleSpec ts = GradientTextHelper.TITLES.get(titleEq.id().getPath());
                if (ts != null && ts.animated()) animated = true;
            }
            if (!animated && !hasCustomGrad && gradEq != null) {
                GradientTextHelper.GradientSpec gs = GradientTextHelper.GRADIENTS.get(gradEq.id().getPath());
                if (gs != null && gs.animated()) animated = true;
            }

            long animBucket = animated ? (System.currentTimeMillis() / 100L) : 0L;
            String plain = self.getScoreboardName();
            long stateHash = plain.hashCode();
            stateHash = 31L * stateHash + (titleEq != null ? titleEq.id().hashCode() : 0);
            stateHash = 31L * stateHash + (gradEq != null ? gradEq.id().hashCode() : 0);
            stateHash = 31L * stateHash + tier;
            stateHash = 31L * stateHash + (hasBadge ? 1 : 0);
            stateHash = 31L * stateHash + (hasCustomGrad ? Arrays.hashCode(customGrad) : 0);

            if (noctostarsiege$cachedDisplayName != null
                    && noctostarsiege$cachedStateHash == stateHash
                    && noctostarsiege$cachedAnimBucket == animBucket) {
                cir.setReturnValue(noctostarsiege$cachedDisplayName);
                return;
            }

            float phase = animated ? ((animBucket % 40L) / 40.0f) : 0f;
            Component built = GradientTextHelper.formatPlayerDisplayName(plain, comp, phase);
            noctostarsiege$cachedDisplayName = built;
            noctostarsiege$cachedStateHash = stateHash;
            noctostarsiege$cachedAnimBucket = animBucket;
            cir.setReturnValue(built);
        } catch (Exception ignored) {
        }
    }
}
