package com.noctolisium.noctoastral.winter.client.render;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.winter.block.HologramProjectorBlock;
import com.noctolisium.noctoastral.winter.block.entity.HologramProjectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

public class HologramProjectorRenderer<R extends BlockEntityRenderState & GeoRenderState>
        extends GeoBlockRenderer<HologramProjectorBlockEntity, R> {
    private static final int FULL_BRIGHT = 15728880;
    private static final DataTicket<Integer> HOLO_COLOR = DataTicket.create("elayaplus_holo_color", Integer.class);
    private static final DataTicket<String> HOLO_TEXT = DataTicket.create("elayaplus_holo_text", String.class);
    private static final DataTicket<Boolean> HOLO_HANGING = DataTicket.create("elayaplus_holo_hanging", Boolean.class);
    private static final Identifier GLOWMASK = WinterModule.id("textures/block/hologram_projector_geo_glowmask.png");
    private static final Quaternionf CEILING_FLIP = new Quaternionf().rotationZ((float) Math.PI);

    private static final RenderType HOLO_GLOW = RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, true);
    private static final RenderType HOLO_SOLID = RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, false);

    public HologramProjectorRenderer(Context ctx) {
        super(ctx, new DefaultedBlockGeoModel<HologramProjectorBlockEntity>(WinterModule.id("hologram_projector")) {
            @Override
            public Identifier getTextureResource(GeoRenderState renderState) {
                int idx = Math.floorMod(renderState.getOrDefaultGeckolibData(HologramProjectorRenderer.HOLO_COLOR, 0), 4);
                return WinterModule.id("textures/block/hologram_projector_geo_" + idx + ".png");
            }
        });
        this.withRenderLayer(new HoloGlowLayer<>(this));
    }

    @Override
    public void addRenderData(HologramProjectorBlockEntity be, Void relatedObject, R renderState, float partialTick) {
        renderState.addGeckolibData(HOLO_COLOR, be.getColorIndex());
        renderState.addGeckolibData(HOLO_TEXT, be.getHologramText());
        boolean hanging = be.getBlockState().hasProperty(HologramProjectorBlock.HANGING)
                && be.getBlockState().getValue(HologramProjectorBlock.HANGING);
        renderState.addGeckolibData(HOLO_HANGING, hanging);
    }

    @Override
    public void submit(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean hanging = Boolean.TRUE.equals(renderState.getOrDefaultGeckolibData(HOLO_HANGING, false));

        if (hanging) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 1.0F, 0.5F);
            poseStack.rotate(CEILING_FLIP);
            poseStack.translate(-0.5F, 0.0F, -0.5F);
            super.submit(renderState, poseStack, collector, camera);
            poseStack.popPose();
        } else {
            super.submit(renderState, poseStack, collector, camera);
        }

        int colorIdx = Math.floorMod(renderState.getOrDefaultGeckolibData(HOLO_COLOR, 0), HologramProjectorBlockEntity.HOLO_HEX.length);
        int rgb = HologramProjectorBlockEntity.HOLO_HEX[colorIdx];
        int cr = (rgb >> 16) & 0xFF;
        int cg = (rgb >> 8) & 0xFF;
        int cb = rgb & 0xFF;
        // Осветлённый «неоновый» акцент для ярких граней и текста
        int lr = Math.min(255, (int) Mth.lerp(0.45f, cr, 255));
        int lg = Math.min(255, (int) Mth.lerp(0.45f, cg, 255));
        int lb = Math.min(255, (int) Mth.lerp(0.45f, cb, 255));

        double timeSec = (System.currentTimeMillis() % 628318L) / 1000.0;
        float t = (float) timeSec;
        float bob = (float) Math.sin(t * 2.1f) * 0.045f;
        float pulse = 0.85f + 0.15f * (float) Math.sin(t * 3.4f);

        String text = renderState.getOrDefaultGeckolibData(HOLO_TEXT, "");
        boolean hasText = text != null && !text.isBlank();

        // 1. 3D-аура проекции: вращающиеся рунические кольца, парящие звёздочки и световой конус
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        collector.submitCustomGeometry(poseStack, HOLO_GLOW, (pose, vc) -> {
            float ringY1 = hanging ? (-0.42f - bob * 0.35f) : (1.42f + bob * 0.35f);
            float ringY2 = hanging ? (-0.48f + bob * 0.25f) : (1.48f - bob * 0.25f);
            // Два встречно вращающихся голографических кольца
            addHoloRing(pose, vc, ringY1, 0.36f, 0.022f, 24, 3, t * 0.9f, cr, cg, cb, (int) (175 * pulse));
            addHoloRing(pose, vc, ringY2, 0.24f, 0.015f, 16, 2, -t * 1.45f, lr, lg, lb, (int) (155 * pulse));

            // 4 парящие орбитальные искры-ромбики вокруг проектора
            float sparkBaseY = hanging ? -0.26f : 1.26f;
            for (int i = 0; i < 4; i++) {
                float angle = t * 1.25f + i * (float) (Math.PI * 0.5);
                float orbitR = 0.44f + 0.03f * (float) Math.sin(t * 2.5f + i);
                float sx = (float) Math.cos(angle) * orbitR;
                float sz = (float) Math.sin(angle) * orbitR;
                float sy = sparkBaseY + 0.14f * (float) Math.sin(t * 2.0f + i * 1.57f);
                addFloatingSpark(pose, vc, sx, sy, sz, 0.032f, lr, lg, lb, (int) (210 * pulse));
            }

            if (hasText) {
                if (hanging) {
                    // Световой конус проекции вниз от потолочного кристалла к голографической табличке
                    addProjectionCone(pose, vc, 0.10f, -0.60f + bob, 0.06f, 0.34f, 12, cr, cg, cb, 78, 12);
                    addProjectionCone(pose, vc, 0.12f, -0.56f + bob, 0.020f, 0.045f, 8, lr, lg, lb, 105, 18);
                } else {
                    // Расширяющийся полупрозрачный луч-конус от кристалла (y=0.90) к голографической табличке (y=1.60)
                    addProjectionCone(pose, vc, 0.90f, 1.60f + bob, 0.06f, 0.34f, 12, cr, cg, cb, 78, 12);
                    // Тонкое светящееся ядро луча в центре
                    addProjectionCone(pose, vc, 0.88f, 1.56f + bob, 0.020f, 0.045f, 8, lr, lg, lb, 105, 18);
                }
            }
        });
        poseStack.popPose();

        if (!hasText) {
            return;
        }

        // 2. Голографическая билборд-панель (поддерживает многострочный текст; на потолке висит под проектором без переворота текста)
        Font font = Minecraft.getInstance().font;
        String[] rawLines = text.split("\n", -1);
        int lineCount = Math.min(rawLines.length, 5);
        MutableComponent[] lineComps = new MutableComponent[lineCount];
        float textScale = 0.026f;
        float maxTextWidthWorld = 0.0f;
        for (int i = 0; i < lineCount; i++) {
            lineComps[i] = Component.literal(rawLines[i]);
            float w = font.width(lineComps[i]) * textScale;
            if (w > maxTextWidthWorld) {
                maxTextWidthWorld = w;
            }
        }

        float lineStepPx = 11.0f;
        float totalTextHeightPx = (lineCount - 1) * lineStepPx + 9.0f;
        float halfW = Math.max(0.42f, maxTextWidthWorld * 0.5f + 0.16f);
        float halfH = Math.max(0.175f, totalTextHeightPx * textScale * 0.5f + 0.075f);
        float panelY = hanging ? (-0.66f - halfH + bob) : (1.66f + halfH + bob);

        poseStack.pushPose();
        poseStack.translate(0.5F, panelY, 0.5F);
        if (camera != null && camera.orientation != null) {
            poseStack.rotate(camera.orientation);
        }

        // Полупрозрачная стеклянная подложка + бегущая скан-линия + мягкий ореол рамки
        float scanPhase = (t * 0.65f) % 1.0f;
        float scanY = Mth.lerp(scanPhase, halfH - 0.025f, -halfH + 0.025f);
        int bgR = Math.max(6, cr / 9);
        int bgG = Math.max(8, cg / 9);
        int bgB = Math.max(14, cb / 7);

        collector.submitCustomGeometry(poseStack, HOLO_GLOW, (pose, vc) -> {
            // Основная тёмно-тонированная подложка голограммы
            addQuadDoubleSided(pose, vc,
                    -halfW, -halfH, -0.016f,
                    halfW, -halfH, -0.016f,
                    halfW, halfH, -0.016f,
                    -halfW, halfH, -0.016f,
                    bgR, bgG, bgB, 148);

            // Тонкая внутренняя цветная дымка сверху и снизу панели
            addQuadDoubleSided(pose, vc,
                    -halfW, halfH - 0.045f, -0.013f,
                    halfW, halfH - 0.045f, -0.013f,
                    halfW, halfH, -0.013f,
                    -halfW, halfH, -0.013f,
                    cr, cg, cb, 55);
            addQuadDoubleSided(pose, vc,
                    -halfW, -halfH, -0.013f,
                    halfW, -halfH, -0.013f,
                    halfW, -halfH + 0.045f, -0.013f,
                    -halfW, -halfH + 0.045f, -0.013f,
                    cr, cg, cb, 55);

            // Бегущая горизонтальная скан-линия
            addQuadDoubleSided(pose, vc,
                    -halfW + 0.02f, scanY - 0.012f, -0.010f,
                    halfW - 0.02f, scanY - 0.012f, -0.010f,
                    halfW - 0.02f, scanY + 0.012f, -0.010f,
                    -halfW + 0.02f, scanY + 0.012f, -0.010f,
                    lr, lg, lb, 72);

            // Верхняя и нижняя тонкие неоновые линии рамки
            float borderT = 0.013f;
            addQuadDoubleSided(pose, vc,
                    -halfW, halfH - borderT, -0.008f,
                    halfW, halfH - borderT, -0.008f,
                    halfW, halfH + borderT, -0.008f,
                    -halfW, halfH + borderT, -0.008f,
                    cr, cg, cb, (int) (195 * pulse));
            addQuadDoubleSided(pose, vc,
                    -halfW, -halfH - borderT, -0.008f,
                    halfW, -halfH - borderT, -0.008f,
                    halfW, -halfH + borderT, -0.008f,
                    -halfW, -halfH + borderT, -0.008f,
                    cr, cg, cb, (int) (195 * pulse));
        });

        // Чёткие светящиеся угловые скобки [ ] и боковые ромбы-звёздочки
        collector.submitCustomGeometry(poseStack, HOLO_SOLID, (pose, vc) -> {
            float cLen = 0.095f;
            float cThick = 0.018f;
            float ox = halfW + 0.022f;
            float oy = halfH + 0.018f;
            float cz = -0.005f;

            // 4 угловых скобки (левый-верх, правый-верх, левый-низ, правый-низ)
            addCornerBracket(pose, vc, -ox, oy, 1f, -1f, cLen, cThick, cz, lr, lg, lb, 255);
            addCornerBracket(pose, vc, ox, oy, -1f, -1f, cLen, cThick, cz, lr, lg, lb, 255);
            addCornerBracket(pose, vc, -ox, -oy, 1f, 1f, cLen, cThick, cz, lr, lg, lb, 255);
            addCornerBracket(pose, vc, ox, -oy, -1f, 1f, cLen, cThick, cz, lr, lg, lb, 255);

            // Декоративные ромбы-звёзды по бокам от надписи
            float starSize = 0.036f * (0.9f + 0.15f * (float) Math.sin(t * 4.0f));
            addDiamond2D(pose, vc, -halfW + 0.075f, 0.0f, cz, starSize, lr, lg, lb, 255);
            addDiamond2D(pose, vc, halfW - 0.075f, 0.0f, cz, starSize, lr, lg, lb, 255);

            // Маленький центральный маркер-ромб сверху и снизу рамки
            addDiamond2D(pose, vc, 0.0f, oy + 0.01f, cz, 0.026f, lr, lg, lb, 255);
            addDiamond2D(pose, vc, 0.0f, -oy - 0.01f, cz, 0.026f, lr, lg, lb, 255);
        });

        // Светящиеся строки надписи, отцентрованные внутри панели
        poseStack.scale(textScale, -textScale, textScale);
        int textColor = 0xFF000000 | (lr << 16) | (lg << 8) | lb;
        float startY = -totalTextHeightPx * 0.5f;
        for (int i = 0; i < lineCount; i++) {
            float xOffset = -font.width(lineComps[i]) / 2.0f;
            float lineY = startY + i * lineStepPx;
            collector.submitText(poseStack, xOffset, lineY, lineComps[i].getVisualOrderText(), true, DisplayMode.NORMAL, FULL_BRIGHT, textColor, 0, 0);
        }
        poseStack.popPose();
    }

    // ==================== 3D & 2D ПРИМИТИВЫ ГОЛОГРАММЫ ====================

    private static void addHoloRing(
            PoseStack.Pose pose, VertexConsumer vc,
            float y, float radius, float thickness,
            int segments, int gapMod, float rotOffset,
            int r, int g, int b, int a
    ) {
        if (a <= 1 || radius <= 0.02f) return;
        float rIn = Math.max(0.01f, radius - thickness * 0.5f);
        float rOut = radius + thickness * 0.5f;
        float step = (float) (Math.PI * 2.0 / segments);
        for (int i = 0; i < segments; i++) {
            if (gapMod > 1 && (i % gapMod == 0)) continue;
            float a0 = rotOffset + i * step;
            float a1 = a0 + step * 0.85f;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            addQuadDoubleSided(pose, vc,
                    c0 * rIn, y, s0 * rIn,
                    c0 * rOut, y, s0 * rOut,
                    c1 * rOut, y, s1 * rOut,
                    c1 * rIn, y, s1 * rIn,
                    r, g, b, a);
        }
    }

    private static void addProjectionCone(
            PoseStack.Pose pose, VertexConsumer vc,
            float yBottom, float yTop, float rBottom, float rTop, int sides,
            int r, int g, int b, int alphaBottom, int alphaTop
    ) {
        float step = (float) (Math.PI * 2.0 / sides);
        for (int i = 0; i < sides; i++) {
            float a0 = i * step;
            float a1 = (i + 1) * step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            float bx0 = c0 * rBottom, bz0 = s0 * rBottom;
            float bx1 = c1 * rBottom, bz1 = s1 * rBottom;
            float tx0 = c0 * rTop, tz0 = s0 * rTop;
            float tx1 = c1 * rTop, tz1 = s1 * rTop;

            // Двусторонняя грань конуса с плавным затуханием альфы кверху
            putVertex(pose, vc, bx0, yBottom, bz0, r, g, b, alphaBottom, 0f, 0f);
            putVertex(pose, vc, bx1, yBottom, bz1, r, g, b, alphaBottom, 1f, 0f);
            putVertex(pose, vc, tx1, yTop, tz1, r, g, b, alphaTop, 1f, 1f);
            putVertex(pose, vc, tx0, yTop, tz0, r, g, b, alphaTop, 0f, 1f);

            putVertex(pose, vc, tx0, yTop, tz0, r, g, b, alphaTop, 0f, 1f);
            putVertex(pose, vc, tx1, yTop, tz1, r, g, b, alphaTop, 1f, 1f);
            putVertex(pose, vc, bx1, yBottom, bz1, r, g, b, alphaBottom, 1f, 0f);
            putVertex(pose, vc, bx0, yBottom, bz0, r, g, b, alphaBottom, 0f, 0f);
        }
    }

    private static void addFloatingSpark(
            PoseStack.Pose pose, VertexConsumer vc,
            float cx, float cy, float cz, float s,
            int r, int g, int b, int a
    ) {
        // Два скрещённых вертикальных ромба — смотрится объёмно со всех сторон
        addQuadDoubleSided(pose, vc,
                cx, cy + s, cz,
                cx + s * 0.65f, cy, cz,
                cx, cy - s, cz,
                cx - s * 0.65f, cy, cz,
                r, g, b, a);
        addQuadDoubleSided(pose, vc,
                cx, cy + s, cz,
                cx, cy, cz + s * 0.65f,
                cx, cy - s, cz,
                cx, cy, cz - s * 0.65f,
                r, g, b, a);
    }

    private static void addCornerBracket(
            PoseStack.Pose pose, VertexConsumer vc,
            float x, float y, float dirX, float dirY,
            float len, float thick, float z,
            int r, int g, int b, int a
    ) {
        // Горизонтальная часть уголка
        float hx0 = x;
        float hx1 = x + dirX * len;
        float hy0 = y;
        float hy1 = y + dirY * thick;
        addQuadDoubleSided(pose, vc,
                hx0, hy0, z,
                hx1, hy0, z,
                hx1, hy1, z,
                hx0, hy1, z,
                r, g, b, a);
        // Вертикальная часть уголка
        float vx0 = x;
        float vx1 = x + dirX * thick;
        float vy0 = y;
        float vy1 = y + dirY * len;
        addQuadDoubleSided(pose, vc,
                vx0, vy0, z,
                vx1, vy0, z,
                vx1, vy1, z,
                vx0, vy1, z,
                r, g, b, a);
    }

    private static void addDiamond2D(
            PoseStack.Pose pose, VertexConsumer vc,
            float cx, float cy, float z, float s,
            int r, int g, int b, int a
    ) {
        addQuadDoubleSided(pose, vc,
                cx, cy + s, z,
                cx + s, cy, z,
                cx, cy - s, z,
                cx - s, cy, z,
                r, g, b, a);
    }

    private static void addQuadDoubleSided(
            PoseStack.Pose pose, VertexConsumer vc,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            int r, int g, int b, int a
    ) {
        putVertex(pose, vc, x1, y1, z1, r, g, b, a, 0.0f, 0.0f);
        putVertex(pose, vc, x2, y2, z2, r, g, b, a, 1.0f, 0.0f);
        putVertex(pose, vc, x3, y3, z3, r, g, b, a, 1.0f, 1.0f);
        putVertex(pose, vc, x4, y4, z4, r, g, b, a, 0.0f, 1.0f);

        putVertex(pose, vc, x4, y4, z4, r, g, b, a, 0.0f, 1.0f);
        putVertex(pose, vc, x3, y3, z3, r, g, b, a, 1.0f, 1.0f);
        putVertex(pose, vc, x2, y2, z2, r, g, b, a, 1.0f, 0.0f);
        putVertex(pose, vc, x1, y1, z1, r, g, b, a, 0.0f, 0.0f);
    }

    private static void putVertex(
            PoseStack.Pose pose, VertexConsumer vc,
            float x, float y, float z,
            int r, int g, int b, int a,
            float u, float v
    ) {
        vc.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }

    private static final class HoloGlowLayer<S extends GeoRenderState>
            extends AutoGlowingGeoLayer<HologramProjectorBlockEntity, Void, S> {
        HoloGlowLayer(GeoRenderer<HologramProjectorBlockEntity, Void, S> renderer) {
            super(renderer);
        }

        @Override
        protected Identifier getTextureResource(S state) {
            return GLOWMASK;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<S> pass, SubmitNodeCollector collector) {
            S state = pass.renderState();
            int colorIdx = Math.floorMod(state.getOrDefaultGeckolibData(HOLO_COLOR, 0), HologramProjectorBlockEntity.HOLO_HEX.length);
            int prevColor = pass.renderColor();
            try {
                state.addGeckolibData(DataTickets.RENDER_COLOR, 0xFF000000 | HologramProjectorBlockEntity.HOLO_HEX[colorIdx]);
                super.submitRenderTask(pass, collector);
            } finally {
                state.addGeckolibData(DataTickets.RENDER_COLOR, prevColor);
            }
        }
    }
}
