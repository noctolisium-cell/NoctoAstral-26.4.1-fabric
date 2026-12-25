package com.noctolisium.noctoastral.cosmetic.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.noctolisium.noctoastral.core.NoctoAstralMod;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кэшируемый GeckoLib 5.6 рендерер 3D-косметики на модели игрока (обычный + emissive слой).
 * Не создаёт новых рендереров на каждый кадр; безопасно пропускает отсутствующие ассеты.
 */
public final class CosmeticGeoRenderer extends GeoObjectRenderer<CosmeticAnimatable, CosmeticGeoRenderer.RenderContext, GeoRenderState> {
    private static final Logger LOGGER = LoggerFactory.getLogger("NoctoAstral-CosmeticRender");

    private static final Identifier FALLBACK_GEO = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "geckolib/models/cosmetics/placeholder.geo.json");
    private static final Identifier FALLBACK_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/misc/white.png");
    private static final Identifier FALLBACK_ANIM = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "geckolib/animations/cosmetics/placeholder.animation.json");

    public static final DataTicket<Identifier> GEO_TICKET = DataTicket.create("noctostarsiege_cosmetic_geo", Identifier.class);
    public static final DataTicket<Identifier> TEX_TICKET = DataTicket.create("noctostarsiege_cosmetic_tex", Identifier.class);

    public record RenderContext(Identifier geo, Identifier texture, float scale) {}

    private static CosmeticGeoRenderer standardInstance;
    private static CosmeticGeoRenderer emissiveInstance;

    private static final Map<String, CosmeticAnimatable> ANIMATABLES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Boolean> RESOURCE_EXISTS_CACHE = new ConcurrentHashMap<>();

    private CosmeticGeoRenderer(boolean emissive) {
        super(new DynamicCosmeticGeoModel());
        if (emissive) {
            this.withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    public static CosmeticGeoRenderer get(boolean emissive) {
        if (emissive) {
            if (emissiveInstance == null) {
                emissiveInstance = new CosmeticGeoRenderer(true);
            }
            return emissiveInstance;
        }
        if (standardInstance == null) {
            standardInstance = new CosmeticGeoRenderer(false);
        }
        return standardInstance;
    }

    public static CosmeticAnimatable getOrCreateAnimatable(UUID playerId, CosmeticDefinition def) {
        String key = playerId.toString() + "|" + def.id().toString();
        return ANIMATABLES.computeIfAbsent(key, k -> new CosmeticAnimatable(def));
    }

    public static void clearCaches() {
        ANIMATABLES.clear();
        RESOURCE_EXISTS_CACHE.clear();
    }

    public static boolean hasModelAsset(Identifier geoId) {
        if (geoId == null) return false;
        return RESOURCE_EXISTS_CACHE.computeIfAbsent(geoId, id -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getResourceManager() == null) return false;
            return mc.getResourceManager().getResource(id).isPresent();
        });
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
        // Отменяем стандартное смещение GeoObjectRenderer (0.5, 0.51, 0.5), чтобы косметика сидела точно по кости игрока
    }

    public void renderCosmetic(
            CosmeticAnimatable animatable,
            RenderContext ctx,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            float partialTick
    ) {
        if (!hasModelAsset(ctx.geo())) {
            return;
        }
        try {
            CameraRenderState cameraState = new CameraRenderState();
            this.performRenderPass(animatable, ctx, poseStack, collector, cameraState, packedLight, partialTick);
        } catch (Exception e) {
            LOGGER.debug("Skipped cosmetic render {}: {}", ctx.geo(), e.getMessage());
        }
    }

    private static final class DynamicCosmeticGeoModel extends GeoModel<CosmeticAnimatable> {
        @Override
        public void addAdditionalStateData(CosmeticAnimatable animatable, Object relatedObject, GeoRenderState renderState) {
            if (relatedObject instanceof RenderContext ctx) {
                if (ctx.geo() != null) {
                    renderState.addGeckolibData(GEO_TICKET, ctx.geo());
                }
                if (ctx.texture() != null) {
                    renderState.addGeckolibData(TEX_TICKET, ctx.texture());
                }
            }
        }

        private static Identifier toGeckoModelId(Identifier id) {
            if (id == null) return Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "cosmetics/placeholder");
            String path = id.getPath();
            if (path.startsWith("geckolib/models/")) path = path.substring("geckolib/models/".length());
            if (path.endsWith(".geo.json")) path = path.substring(0, path.length() - ".geo.json".length());
            return Identifier.fromNamespaceAndPath(id.getNamespace(), path);
        }

        private static Identifier toGeckoAnimId(Identifier id) {
            if (id == null) return Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "cosmetics/placeholder");
            String path = id.getPath();
            if (path.startsWith("geckolib/animations/")) path = path.substring("geckolib/animations/".length());
            if (path.endsWith(".animation.json")) path = path.substring(0, path.length() - ".animation.json".length());
            return Identifier.fromNamespaceAndPath(id.getNamespace(), path);
        }

        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            Identifier geo = renderState.getGeckolibData(GEO_TICKET);
            return toGeckoModelId(geo != null ? geo : FALLBACK_GEO);
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            Identifier tex = renderState.getGeckolibData(TEX_TICKET);
            return tex != null ? tex : FALLBACK_TEX;
        }

        @Override
        public Identifier getAnimationResource(CosmeticAnimatable animatable) {
            Identifier anim = animatable.getAnimationResource();
            return toGeckoAnimId(anim != null ? anim : FALLBACK_ANIM);
        }
    }
}
