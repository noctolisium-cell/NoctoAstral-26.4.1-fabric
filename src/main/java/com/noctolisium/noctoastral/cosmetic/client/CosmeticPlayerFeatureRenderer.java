package com.noctolisium.noctoastral.cosmetic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.noctolisium.noctoastral.core.ModComponents;
import com.noctolisium.noctoastral.cosmetic.component.PlayerCosmeticComponent;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.CosmeticVariant;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.EquippedCosmetic;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition.ModelSpec;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticSlot;
import com.noctolisium.noctoastral.cosmetic.registry.CosmeticRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/**
 * Слой рендера 3D-косметики поверх модели игрока (Steve / Alex) с учётом костей и приседания.
 */
public class CosmeticPlayerFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public CosmeticPlayerFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            AvatarRenderState state,
            float yRot,
            float xRot
    ) {
        if (state.isSpectator || state.isInvisible) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Entity entity = mc.level.getEntity(state.id);
        if (!(entity instanceof Player player)) {
            return;
        }

        PlayerCosmeticComponent comp = ModComponents.PLAYER_COSMETICS.get(player);
        Map<CosmeticSlot, EquippedCosmetic> equipped = comp.getEquipped();
        if (equipped.isEmpty()) {
            return;
        }

        CosmeticAnimatable.MotionState motion = resolveMotionState(player, state);
        boolean hasVanillaHelmet = state.headEquipment != null && !state.headEquipment.isEmpty() && !comp.shouldHideVanillaHelmet();

        for (Map.Entry<CosmeticSlot, EquippedCosmetic> entry : equipped.entrySet()) {
            CosmeticSlot slot = entry.getKey();
            if (!slot.isRendered3D()) {
                continue;
            }
            CosmeticDefinition def = CosmeticRegistry.get(entry.getValue().id());
            if (def == null || def.model() == null) {
                continue;
            }
            if (def.hideWhenHelmetEquipped() && hasVanillaHelmet) {
                continue;
            }

            ModelSpec model = def.model();
            CosmeticVariant variant = def.resolveVariant(entry.getValue().variantId());
            Identifier texture = variant != null ? variant.texture() : null;
            if (model.geo() == null || texture == null) {
                continue;
            }

            CosmeticAnimatable animatable = CosmeticGeoRenderer.getOrCreateAnimatable(player.getUUID(), def);
            animatable.updateState(def, motion);

            poseStack.pushPose();
            applyAnchorTransform(poseStack, slot, model, state);
            CosmeticGeoRenderer renderer = CosmeticGeoRenderer.get(model.emissive());
            float partialTick = state.ageInTicks - (float) Math.floor(state.ageInTicks);
            renderer.renderCosmetic(
                    animatable,
                    new CosmeticGeoRenderer.RenderContext(model.geo(), texture, model.scale()),
                    poseStack,
                    collector,
                    packedLight,
                    partialTick
            );
            poseStack.popPose();
        }
    }

    private void applyAnchorTransform(PoseStack poseStack, CosmeticSlot slot, ModelSpec model, AvatarRenderState state) {
        PlayerModel parentModel = this.getParentModel();
        String anchor = model.anchorBone() != null ? model.anchorBone() : "body";

        switch (anchor) {
            case "head", "floating_head" -> {
                parentModel.head.translateAndRotate(poseStack);
                if ("floating_head".equals(anchor)) {
                    float bob = (float) Math.sin((state.ageInTicks) * 0.12F) * 0.04F;
                    poseStack.translate(0.0F, -0.58F + bob, 0.0F);
                } else {
                    // Смещаем точку опоры от шеи к центру головы (-4/16 вверх), с точной подгонкой старых высоких шапок
                    String geoPath = model.geo() != null ? model.geo().getPath() : "";
                    float headY = -0.25F;
                    if (geoPath.contains("fur_winter_ushanka")) {
                        headY = -0.02F; // -3.7 px вниз: ушанка глубоко садится на лоб над бровями, уши до подбородка
                    } else if (geoPath.contains("santa_hat")) {
                        headY = -0.20F; // -0.8 px вниз: колпак плотнее садится на голову
                    }
                    poseStack.translate(0.0F, headY, 0.0F);
                }
            }
            case "pelvis" -> {
                parentModel.body.translateAndRotate(poseStack);
                if (slot == CosmeticSlot.TAIL) {
                    // Хвосты смоделированы с корнем на y=6.6..8.0: опускаем на поясницу и выводим за спину
                    if (state.isCrouching) {
                        poseStack.translate(0.0F, 1.06F, 0.30F);
                        poseStack.rotateDegrees(Axis.XP, 20.0F);
                    } else {
                        poseStack.translate(0.0F, 1.12F, 0.22F);
                    }
                } else {
                    if (state.isCrouching) {
                        poseStack.translate(0.0F, 0.68F, 0.14F);
                        poseStack.rotateDegrees(Axis.XP, 20.0F);
                    } else {
                        poseStack.translate(0.0F, 0.72F, 0.0F);
                    }
                }
            }
            case "shoulder_left" -> {
                parentModel.body.translateAndRotate(poseStack);
                poseStack.translate(0.38F, -0.02F, 0.0F);
            }
            case "shoulder_right" -> {
                parentModel.body.translateAndRotate(poseStack);
                poseStack.translate(-0.38F, -0.02F, 0.0F);
            }
            case "floating_body" -> {
                parentModel.body.translateAndRotate(poseStack);
                float bob = (float) Math.sin((state.ageInTicks) * 0.10F) * 0.05F;
                poseStack.translate(0.0F, 0.45F + bob, 0.10F);
            }
            default -> {
                parentModel.body.translateAndRotate(poseStack);
                if (slot == CosmeticSlot.BACK) {
                    boolean isWreath = model.geo() != null && model.geo().getPath().contains("winter_back_wreath");
                    float backZ = state.isCrouching ? 0.22F : 0.16F;
                    poseStack.translate(0.0F, isWreath ? 0.74F : 0.65F, backZ);
                    if (isWreath) {
                        poseStack.scale(0.66F, 0.66F, 0.66F);
                    }
                } else if (slot == CosmeticSlot.NECK) {
                    poseStack.translate(0.0F, 0.65F, 0.0F);
                } else if (slot == CosmeticSlot.TAIL) {
                    poseStack.translate(0.0F, state.isCrouching ? 1.06F : 1.12F, state.isCrouching ? 0.30F : 0.22F);
                }
            }
        }

        // Инвертируем X и Y (сохраняя определитель +1), чтобы -Z оставался лицом, а +Z — спиной/хвостом
        poseStack.translate(model.offsetX(), model.offsetY(), model.offsetZ());
        if (model.rotX() != 0f) poseStack.rotateDegrees(Axis.XP, model.rotX());
        if (model.rotY() != 0f) poseStack.rotateDegrees(Axis.YP, model.rotY());
        if (model.rotZ() != 0f) poseStack.rotateDegrees(Axis.ZP, model.rotZ());

        float scale = model.scale() > 0f ? model.scale() : 1.0f;
        poseStack.scale(-scale, -scale, scale);
    }

    private static CosmeticAnimatable.MotionState resolveMotionState(Player player, AvatarRenderState state) {
        if (!player.onGround() && !player.isInWater() && Math.abs(player.getDeltaMovement().y) > 0.08) {
            return CosmeticAnimatable.MotionState.JUMP;
        }
        if (state.isCrouching) {
            return CosmeticAnimatable.MotionState.SNEAK;
        }
        double horizSpeedSqr = player.getDeltaMovement().horizontalDistanceSqr();
        if (player.isSprinting() && horizSpeedSqr > 0.02) {
            return CosmeticAnimatable.MotionState.SPRINT;
        }
        if (horizSpeedSqr > 0.0025 || state.walkAnimationSpeed > 0.08F) {
            return CosmeticAnimatable.MotionState.WALK;
        }
        return CosmeticAnimatable.MotionState.IDLE;
    }
}
