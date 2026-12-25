package com.noctolisium.noctoastral.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.noctolisium.noctoastral.client.WatcherSkyboxRenderer;
import com.noctolisium.noctoastral.core.WatcherSkyboxManager;
import com.noctolisium.noctoastral.winter.client.config.WinterClientConfig;
import com.noctolisium.noctoastral.winter.state.WinterSeasonState;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.SkyRenderer.SkyElement;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.RenderPipelines.SkyParameters;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Кастомный 360°-скайбокс «Ночь Звездопада» и многослойное северное сияние (Aurora Borealis).
 *
 * Все квады строятся двусторонними (оба winding order), чтобы гарантированно проходить
 * backface culling на Vulkan / RenderPearl в Minecraft 26.4.1 без потери видимости.
 */
@Mixin({SkyRenderer.class})
public abstract class AuroraSkyMixin {
    @Unique
    private static final int VERTS_PER_QUAD = 4;
    // Каждый видимый квад пишется в буфер как 2 квада (лицевая + обратная сторона)
    @Unique
    private static final int QUADS_PER_DOUBLE_SIDED = 2;

    // ─── Параметры 360° кастомного скайбокса «Ночь Звездопада» ───
    @Unique
    private static final int SKY_LON_SEGS = 32;
    @Unique
    private static final int SKY_LAT_BANDS = 7; // от -36° до +90° (полностью замкнутый купол)
    @Unique
    private static final int SKY_DOME_RAW_QUADS = SKY_LON_SEGS * SKY_LAT_BANDS * QUADS_PER_DOUBLE_SIDED;

    @Unique
    private static final int MILKY_WAY_SEGS = 40;
    @Unique
    private static final int MILKY_WAY_LAYERS = 2; // внешняя дымка + яркое ядро туманности
    @Unique
    private static final int MILKY_WAY_RAW_QUADS = MILKY_WAY_SEGS * MILKY_WAY_LAYERS * QUADS_PER_DOUBLE_SIDED;

    @Unique
    private static final int STAR_GROUP_A_COUNT = 140;
    @Unique
    private static final int STAR_GROUP_B_COUNT = 140;
    @Unique
    private static final int STAR_A_RAW_QUADS = STAR_GROUP_A_COUNT * QUADS_PER_DOUBLE_SIDED;
    @Unique
    private static final int STAR_B_RAW_QUADS = STAR_GROUP_B_COUNT * QUADS_PER_DOUBLE_SIDED;

    @Unique
    private static final int MOON_LAYERS = 4;
    @Unique
    private static final int MOON_RAW_QUADS = MOON_LAYERS * QUADS_PER_DOUBLE_SIDED;

    // ─── Параметры северного сияния (6 двухъярусных волнообразных занавесов) ───
    @Unique
    private static final int SEGMENTS_PER_RIBBON = 48;
    @Unique
    private static final int TIERS_PER_RIBBON = 2; // нижняя яркая кромка + верхний тающий шлейф
    @Unique
    private static final int RIBBON_COUNT = 6;
    @Unique
    private static final int RAW_QUADS_PER_RIBBON = SEGMENTS_PER_RIBBON * TIERS_PER_RIBBON * QUADS_PER_DOUBLE_SIDED;

    @Unique
    private GpuBuffer elaya$auroraBuffer;
    @Unique
    private GpuBuffer elaya$starfallSkyboxBuffer;
    @Unique
    private float elaya$starfallBlend = 0.0F;
    @Unique
    private float elaya$watcherBlend = 0.0F;
    @Unique
    private long elaya$lastFrameMs = 0L;

    @Inject(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSunMoonAndStars(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V",
            shift = Shift.AFTER
        )}
    )
    private void elaya$renderAuroraAndStarfallNight(SkyRenderState state, RenderPass renderPass, Vector4f fogColor, CallbackInfo ci) {
        if (state.skybox != Skybox.OVERWORLD) {
            return;
        }

        // Плавное включение/выключение «Ночи Звездопада» и «Ока Перехвата» (~2.0 сек)
        long nowMs = System.currentTimeMillis();
        float dt = (this.elaya$lastFrameMs == 0L) ? 0.016F : Math.min(0.1F, (nowMs - this.elaya$lastFrameMs) / 1000.0F);
        this.elaya$lastFrameMs = nowMs;
        double timeSec = (nowMs % 600000L) / 1000.0;

        float targetWatcher = WatcherSkyboxManager.active ? 1.0F : 0.0F;
        if (this.elaya$watcherBlend < targetWatcher) {
            this.elaya$watcherBlend = Math.min(targetWatcher, this.elaya$watcherBlend + dt * 0.52F);
        } else if (this.elaya$watcherBlend > targetWatcher) {
            this.elaya$watcherBlend = Math.max(targetWatcher, this.elaya$watcherBlend - dt * 0.50F);
        }
        if (this.elaya$watcherBlend > 0.005F) {
            WatcherSkyboxRenderer.render(renderPass, this.elaya$watcherBlend, timeSec);
            if (this.elaya$watcherBlend >= 0.99F) {
                return;
            }
        }

        float targetBlend = WinterSeasonState.starfallActive ? 1.0F : 0.0F;
        if (this.elaya$starfallBlend < targetBlend) {
            this.elaya$starfallBlend = Math.min(targetBlend, this.elaya$starfallBlend + dt * 0.48F);
        } else if (this.elaya$starfallBlend > targetBlend) {
            this.elaya$starfallBlend = Math.max(targetBlend, this.elaya$starfallBlend - dt * 0.45F);
        }

        boolean starfallNight = this.elaya$starfallBlend > 0.005F;
        if (!starfallNight && !WinterSeasonState.auroraEnabled) {
            return;
        }

        int intensityCfg = WinterClientConfig.auroraIntensity;
        if (intensityCfg <= 0 && !starfallNight) {
            return;
        }

        float nightFactor = Math.min(1.0F, state.starBrightness * 2.4F);
        if (starfallNight) {
            nightFactor = Math.max(nightFactor, this.elaya$starfallBlend);
        }
        if (nightFactor <= 0.02F) {
            return;
        }

        if (this.elaya$auroraBuffer == null) {
            this.elaya$auroraBuffer = elaya$buildAuroraBuffer();
        }
        if (starfallNight && this.elaya$starfallSkyboxBuffer == null) {
            this.elaya$starfallSkyboxBuffer = elaya$buildStarfallSkyboxBuffer();
        }

        CompiledRenderPipeline pipeline = RenderSystem.getCompiledPipeline(
            RenderPipelines.sky(new SkyParameters(SkyElement.SUNRISE_SUNSET)), renderPass.activeSubpass()
        );
        renderPass.pushDebugGroup(() -> "NoctoAstral Starfall Night & Aurora");
        renderPass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(renderPass);
        Matrix4fStack mvStack = RenderSystem.getModelViewStack();

        // ─── 1. Отдельный кастомный 360°-скайбокс ночи звездопада ───
        if (starfallNight && this.elaya$starfallSkyboxBuffer != null) {
            float blend = this.elaya$starfallBlend;
            renderPass.setVertexBuffer(0, this.elaya$starfallSkyboxBuffer.slice());

            // 1A. Замкнутый 360° ночной купол (полностью перекрывает ванильное небо)
            mvStack.pushMatrix();
            GpuBufferSlice domeSlice = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, blend));
            renderPass.setUniform("DynamicTransforms", domeSlice);
            for (int q = 0; q < SKY_DOME_RAW_QUADS; q++) {
                renderPass.draw(4, 1, q * 4, 0);
            }
            mvStack.popMatrix();

            // 1B. Медленно вращающийся космос: Млечный Путь + 2 фазы мерцающих звёзд + астральная луна
            PoseStack cosmosPose = new PoseStack();
            cosmosPose.rotateDegrees(Axis.YP, (float) (timeSec * 0.42));
            mvStack.pushMatrix();
            mvStack.mul(cosmosPose.last().pose());

            int offset = SKY_DOME_RAW_QUADS;

            // Млечный Путь / астральная туманность
            float milkyAlpha = blend * (0.78F + 0.14F * (float) Math.sin(timeSec * 0.55));
            GpuBufferSlice milkySlice = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, milkyAlpha));
            renderPass.setUniform("DynamicTransforms", milkySlice);
            for (int q = 0; q < MILKY_WAY_RAW_QUADS; q++) {
                renderPass.draw(4, 1, (offset + q) * 4, 0);
            }
            offset += MILKY_WAY_RAW_QUADS;

            // Звёздное поле — фаза A
            float starTwinkleA = blend * (0.80F + 0.20F * (float) Math.sin(timeSec * 2.2));
            GpuBufferSlice starSliceA = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, starTwinkleA));
            renderPass.setUniform("DynamicTransforms", starSliceA);
            for (int q = 0; q < STAR_A_RAW_QUADS; q++) {
                renderPass.draw(4, 1, (offset + q) * 4, 0);
            }
            offset += STAR_A_RAW_QUADS;

            // Звёздное поле — фаза B (в противофазе для живого мерцания, включая 4 стихии со скалк-Эхом)
            float starTwinkleB = blend * (0.80F + 0.20F * (float) Math.cos(timeSec * 2.7 + 1.1));
            GpuBufferSlice starSliceB = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, starTwinkleB));
            renderPass.setUniform("DynamicTransforms", starSliceB);
            for (int q = 0; q < STAR_B_RAW_QUADS; q++) {
                renderPass.draw(4, 1, (offset + q) * 4, 0);
            }
            offset += STAR_B_RAW_QUADS;

            // Астральная луна с 4-слойным ореолом
            float moonPulse = blend * (0.92F + 0.08F * (float) Math.sin(timeSec * 0.95));
            GpuBufferSlice moonSlice = RenderSystem.getDynamicUniforms()
                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, moonPulse));
            renderPass.setUniform("DynamicTransforms", moonSlice);
            for (int q = 0; q < MOON_RAW_QUADS; q++) {
                renderPass.draw(4, 1, (offset + q) * 4, 0);
            }
            mvStack.popMatrix();
        }

        // ─── 2. Ленты северного сияния (3 обычных / 6 сочных двухъярусных в ночь звездопада) ───
        float configScale = starfallNight
            ? 1.15F
            : Math.max(0.55F, Math.min(1.30F, intensityCfg / 3.5F));
        float baseAlpha = Math.min(0.95F, nightFactor * configScale * (starfallNight ? 0.88F : 0.65F));

        if (baseAlpha > 0.01F) {
            renderPass.setVertexBuffer(0, this.elaya$auroraBuffer.slice());
            int activeRibbons = starfallNight ? RIBBON_COUNT : 3;
            for (int r = 0; r < activeRibbons; r++) {
                float speed = switch (r) {
                    case 0 -> 1.45F;
                    case 1 -> -1.15F;
                    case 2 -> 0.82F;
                    case 3 -> -1.60F;
                    case 4 -> 0.68F;
                    default -> -0.95F;
                };
                float yawDrift = (float) (timeSec * speed + r * 58.0);
                float pitchSway = (float) Math.sin(timeSec * (0.34 + r * 0.07) + r * 2.1) * 4.8F;
                float rollSway = (float) Math.cos(timeSec * (0.26 + r * 0.06) + r * 1.4) * 3.4F;
                float pulse = 0.80F + 0.20F * (float) Math.sin(timeSec * (0.72 + r * 0.23) + r * 1.7);
                float layerWeight = switch (r) {
                    case 0 -> 1.00F;
                    case 1 -> 0.92F;
                    case 2 -> starfallNight ? 0.94F : 0.62F;
                    case 3 -> 0.95F * this.elaya$starfallBlend;
                    case 4 -> 0.86F * this.elaya$starfallBlend;
                    default -> 0.82F * this.elaya$starfallBlend;
                };
                float ribbonAlpha = Math.min(1.0F, baseAlpha * pulse * layerWeight);
                if (ribbonAlpha <= 0.01F) {
                    continue;
                }

                PoseStack pose = new PoseStack();
                pose.rotateDegrees(Axis.YP, yawDrift);
                pose.rotateDegrees(Axis.XP, pitchSway);
                pose.rotateDegrees(Axis.ZP, rollSway);
                mvStack.pushMatrix();
                mvStack.mul(pose.last().pose());
                GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                    .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, ribbonAlpha));
                renderPass.setUniform("DynamicTransforms", transforms);
                int startQuad = r * RAW_QUADS_PER_RIBBON;
                for (int q = 0; q < RAW_QUADS_PER_RIBBON; q++) {
                    renderPass.draw(4, 1, (startQuad + q) * 4, 0);
                }
                mvStack.popMatrix();
            }
        }

        renderPass.popDebugGroup();
    }

    @Inject(
        method = {"close"},
        at = {@At("TAIL")}
    )
    private void elaya$closeAuroraBuffer(CallbackInfo ci) {
        if (this.elaya$auroraBuffer != null) {
            this.elaya$auroraBuffer.close();
            this.elaya$auroraBuffer = null;
        }
        if (this.elaya$starfallSkyboxBuffer != null) {
            this.elaya$starfallSkyboxBuffer.close();
            this.elaya$starfallSkyboxBuffer = null;
        }
        WatcherSkyboxRenderer.close();
    }

    /**
     * Записывает квад с обоими направлениями обхода вершин (CCW + CW),
     * чтобы он гарантированно отображался независимо от режима backface culling в Vulkan/RenderPearl.
     */
    @Unique
    private static void elaya$addDoubleSidedQuad(
        BufferBuilder builder,
        float x0, float y0, float z0, int c0,
        float x1, float y1, float z1, int c1,
        float x2, float y2, float z2, int c2,
        float x3, float y3, float z3, int c3
    ) {
        // Внутренняя сторона (CCW при взгляде из центра)
        builder.addVertex(x0, y0, z0).setColor(c0);
        builder.addVertex(x3, y3, z3).setColor(c3);
        builder.addVertex(x2, y2, z2).setColor(c2);
        builder.addVertex(x1, y1, z1).setColor(c1);
        // Обратная сторона (CW)
        builder.addVertex(x0, y0, z0).setColor(c0);
        builder.addVertex(x1, y1, z1).setColor(c1);
        builder.addVertex(x2, y2, z2).setColor(c2);
        builder.addVertex(x3, y3, z3).setColor(c3);
    }

    @Unique
    private static GpuBuffer elaya$buildStarfallSkyboxBuffer() {
        int totalQuads = SKY_DOME_RAW_QUADS + MILKY_WAY_RAW_QUADS + STAR_A_RAW_QUADS + STAR_B_RAW_QUADS + MOON_RAW_QUADS;
        int totalVerts = totalQuads * VERTS_PER_QUAD;
        int stride = DefaultVertexFormat.POSITION_COLOR.getVertexSize();

        try (ByteBufferBuilder byteBuf = ByteBufferBuilder.exactlySized(totalVerts * stride)) {
            BufferBuilder builder = new BufferBuilder(byteBuf, PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);

            // ─── 1. Замкнутый 360° сферический ночной купол (от -36° до +90°, радиус 98) ───
            float domeR = 98.0F;
            float[] latDeg = { -36.0F, -6.0F, 4.0F, 18.0F, 38.0F, 62.0F, 80.0F, 90.0F };
            int[][] latRgb = {
                {  4,   7,  18 }, // глубоко ниже горизонта
                {  8,  18,  40 }, // под горизонтом
                { 14,  38,  72 }, // линия горизонта: полярное сапфирово-бирюзовое свечение
                { 10,  26,  58 }, // нижнее небо: астральный сапфир
                {  7,  15,  42 }, // среднее небо: глубокий индиго
                {  5,   9,  28 }, // верхнее небо: космический обсидиан
                {  4,   6,  20 }, // под зенитом
                {  3,   5,  15 }  // зенит
            };

            for (int b = 0; b < SKY_LAT_BANDS; b++) {
                double el0 = Math.toRadians(latDeg[b]);
                double el1 = Math.toRadians(latDeg[b + 1]);
                float y0 = (float) Math.sin(el0) * domeR;
                float r0 = (float) Math.cos(el0) * domeR;
                float y1 = (float) Math.sin(el1) * domeR;
                float r1 = (float) Math.cos(el1) * domeR;

                for (int i = 0; i < SKY_LON_SEGS; i++) {
                    double a0 = (Math.PI * 2.0 * i) / SKY_LON_SEGS;
                    double a1 = (Math.PI * 2.0 * (i + 1)) / SKY_LON_SEGS;
                    float x00 = (float) Math.sin(a0) * r0;
                    float z00 = (float) Math.cos(a0) * r0;
                    float x10 = (float) Math.sin(a1) * r0;
                    float z10 = (float) Math.cos(a1) * r0;
                    float x01 = (float) Math.sin(a0) * r1;
                    float z01 = (float) Math.cos(a0) * r1;
                    float x11 = (float) Math.sin(a1) * r1;
                    float z11 = (float) Math.cos(a1) * r1;

                    // Плавное полярное свечение по азимуту вдоль горизонта (бирюзово-фиолетовый перелив)
                    float azGlow0 = (b >= 1 && b <= 3) ? (float) (0.5 + 0.5 * Math.cos(a0)) * 16.0F : 0.0F;
                    float azGlow1 = (b >= 1 && b <= 3) ? (float) (0.5 + 0.5 * Math.cos(a1)) * 16.0F : 0.0F;
                    float azViolet0 = (b >= 2 && b <= 4) ? (float) (0.5 + 0.5 * Math.sin(a0 + 0.8)) * 12.0F : 0.0F;
                    float azViolet1 = (b >= 2 && b <= 4) ? (float) (0.5 + 0.5 * Math.sin(a1 + 0.8)) * 12.0F : 0.0F;

                    int c00 = ARGB.color(255,
                        Math.min(255, latRgb[b][0] + (int) azViolet0),
                        Math.min(255, latRgb[b][1] + (int) (azGlow0 * 0.85F)),
                        Math.min(255, latRgb[b][2] + (int) (azGlow0 + azViolet0 * 0.6F)));
                    int c10 = ARGB.color(255,
                        Math.min(255, latRgb[b][0] + (int) azViolet1),
                        Math.min(255, latRgb[b][1] + (int) (azGlow1 * 0.85F)),
                        Math.min(255, latRgb[b][2] + (int) (azGlow1 + azViolet1 * 0.6F)));
                    int c01 = ARGB.color(255,
                        Math.min(255, latRgb[b + 1][0] + (int) (azViolet0 * 0.6F)),
                        Math.min(255, latRgb[b + 1][1] + (int) (azGlow0 * 0.45F)),
                        Math.min(255, latRgb[b + 1][2] + (int) (azGlow0 * 0.55F)));
                    int c11 = ARGB.color(255,
                        Math.min(255, latRgb[b + 1][0] + (int) (azViolet1 * 0.6F)),
                        Math.min(255, latRgb[b + 1][1] + (int) (azGlow1 * 0.45F)),
                        Math.min(255, latRgb[b + 1][2] + (int) (azGlow1 * 0.55F)));

                    elaya$addDoubleSidedQuad(
                        builder,
                        x00, y0, z00, c00,
                        x10, y0, z10, c10,
                        x11, y1, z11, c11,
                        x01, y1, z01, c01
                    );
                }
            }

            // ─── 2. Двухслойный Млечный Путь / астральная туманность через всё небо ───
            float mwR = 94.0F;
            double tilt = Math.toRadians(32.0);
            for (int layer = 0; layer < MILKY_WAY_LAYERS; layer++) {
                float halfW = (layer == 0) ? 16.0F : 7.0F;
                float layerR = mwR - layer * 0.8F;
                for (int i = 0; i < MILKY_WAY_SEGS; i++) {
                    float t0 = i / (float) MILKY_WAY_SEGS;
                    float t1 = (i + 1) / (float) MILKY_WAY_SEGS;
                    double arc0 = Math.toRadians(5.0 + t0 * 170.0);
                    double arc1 = Math.toRadians(5.0 + t1 * 170.0);
                    float fade0 = (float) Math.sin(t0 * Math.PI);
                    float fade1 = (float) Math.sin(t1 * Math.PI);

                    float cx0 = (float) (Math.cos(arc0) * layerR);
                    float cy0 = (float) (Math.sin(arc0) * Math.cos(tilt) * layerR);
                    float cz0 = (float) (Math.sin(arc0) * Math.sin(tilt) * layerR);
                    float cx1 = (float) (Math.cos(arc1) * layerR);
                    float cy1 = (float) (Math.sin(arc1) * Math.cos(tilt) * layerR);
                    float cz1 = (float) (Math.sin(arc1) * Math.sin(tilt) * layerR);

                    float wy = (float) (-Math.sin(tilt)) * halfW;
                    float wz = (float) (Math.cos(tilt)) * halfW;

                    int rCol0 = (layer == 0)
                        ? (int) (55 + 70 * (0.5F + 0.5F * (float) Math.sin(t0 * Math.PI * 2.5)))
                        : (int) (110 + 85 * fade0);
                    int gCol0 = (layer == 0)
                        ? (int) (115 + 65 * fade0)
                        : (int) (195 + 45 * (0.5F + 0.5F * (float) Math.cos(t0 * Math.PI * 3.0)));
                    int bCol0 = (layer == 0) ? 235 : 255;

                    int rCol1 = (layer == 0)
                        ? (int) (55 + 70 * (0.5F + 0.5F * (float) Math.sin(t1 * Math.PI * 2.5)))
                        : (int) (110 + 85 * fade1);
                    int gCol1 = (layer == 0)
                        ? (int) (115 + 65 * fade1)
                        : (int) (195 + 45 * (0.5F + 0.5F * (float) Math.cos(t1 * Math.PI * 3.0)));
                    int bCol1 = bCol0;

                    int aEdge0 = Math.max(0, Math.min(255, (int) (fade0 * (layer == 0 ? 18.0F : 28.0F))));
                    int aMid0 = Math.max(0, Math.min(255, (int) (fade0 * (layer == 0 ? 68.0F : 92.0F))));
                    int aEdge1 = Math.max(0, Math.min(255, (int) (fade1 * (layer == 0 ? 18.0F : 28.0F))));
                    int aMid1 = Math.max(0, Math.min(255, (int) (fade1 * (layer == 0 ? 68.0F : 92.0F))));

                    elaya$addDoubleSidedQuad(
                        builder,
                        cx0, cy0 - wy, cz0 - wz, ARGB.color(aEdge0, rCol0, gCol0, bCol0),
                        cx1, cy1 - wy, cz1 - wz, ARGB.color(aEdge1, rCol1, gCol1, bCol1),
                        cx1, cy1 + wy, cz1 + wz, ARGB.color(aMid1, rCol1, gCol1, bCol1),
                        cx0, cy0 + wy, cz0 + wz, ARGB.color(aMid0, rCol0, gCol0, bCol0)
                    );
                }
            }

            // ─── 3. Звёздное поле: 280 звёзд в 2 фазах (включая яркие звёзды 4 стихий со скалк-Эхом) ───
            int[][] elementPalette = {
                {255, 222, 128}, // FLAME — тёплое золото
                {122, 240, 255}, // TIDE — ледяной циан
                { 41, 240, 227}, // ECHO — биолюминесцентный скалк
                {130, 255, 200}  // STORM — изумрудная искра
            };
            int[][] starPalette = {
                {245, 250, 255},
                {196, 228, 255},
                {255, 244, 214},
                {180, 248, 255},
                {226, 212, 255}
            };
            int totalStars = STAR_GROUP_A_COUNT + STAR_GROUP_B_COUNT;
            for (int i = 0; i < totalStars; i++) {
                double theta = ((i * 137.508) % 360.0) * (Math.PI / 180.0);
                double elev = Math.toRadians(5.0 + ((i * 37.3 + (i % 7) * 5.1) % 82.0));
                float r = 90.0F;
                float cx = (float) (Math.cos(elev) * Math.sin(theta) * r);
                float cy = (float) (Math.sin(elev) * r);
                float cz = (float) (Math.cos(elev) * Math.cos(theta) * r);

                boolean isElementStar = (i >= totalStars - 56);
                float half = isElementStar ? 1.15F : ((i % 6 == 0) ? 0.72F : 0.44F);
                float rx = (float) Math.cos(theta) * half;
                float rz = (float) -Math.sin(theta) * half;
                float ux = (float) (-Math.sin(elev) * Math.sin(theta)) * half;
                float uy = (float) Math.cos(elev) * half;
                float uz = (float) (-Math.sin(elev) * Math.cos(theta)) * half;

                int[] c = isElementStar
                    ? elementPalette[i % elementPalette.length]
                    : starPalette[i % starPalette.length];
                int alpha = isElementStar ? 245 : (170 + (i % 4) * 20);
                int col = ARGB.color(alpha, c[0], c[1], c[2]);

                elaya$addDoubleSidedQuad(
                    builder,
                    cx - rx - ux, cy - uy, cz - rz - uz, col,
                    cx + rx - ux, cy - uy, cz + rz - uz, col,
                    cx + rx + ux, cy + uy, cz + rz + uz, col,
                    cx - rx + ux, cy + uy, cz - rz + uz, col
                );
            }

            // ─── 4. Астральная луна с 4 слоями мягкого сияния ───
            double moonTheta = Math.toRadians(28.0);
            double moonElev = Math.toRadians(44.0);
            float moonR = 86.0F;
            float mcx = (float) (Math.cos(moonElev) * Math.sin(moonTheta) * moonR);
            float mcy = (float) (Math.sin(moonElev) * moonR);
            float mcz = (float) (Math.cos(moonElev) * Math.cos(moonTheta) * moonR);
            float[] moonSizes = { 15.5F, 10.5F, 6.8F, 4.1F };
            int[] moonColors = {
                ARGB.color(32,  65, 195, 255),
                ARGB.color(68, 125, 225, 255),
                ARGB.color(135, 195, 248, 255),
                ARGB.color(250, 244, 252, 255)
            };
            for (int m = 0; m < MOON_LAYERS; m++) {
                float half = moonSizes[m];
                float rx = (float) Math.cos(moonTheta) * half;
                float rz = (float) -Math.sin(moonTheta) * half;
                float ux = (float) (-Math.sin(moonElev) * Math.sin(moonTheta)) * half;
                float uy = (float) Math.cos(moonElev) * half;
                float uz = (float) (-Math.sin(moonElev) * Math.cos(moonTheta)) * half;
                int col = moonColors[m];
                elaya$addDoubleSidedQuad(
                    builder,
                    mcx - rx - ux, mcy - uy, mcz - rz - uz, col,
                    mcx + rx - ux, mcy - uy, mcz + rz - uz, col,
                    mcx + rx + ux, mcy + uy, mcz + rz + uz, col,
                    mcx - rx + ux, mcy + uy, mcz - rz + uz, col
                );
            }

            try (MeshData mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "NoctoAstral Starfall Custom Skybox", 32, mesh.vertexBuffer());
            }
        }
    }

    @Unique
    private static GpuBuffer elaya$buildAuroraBuffer() {
        int totalVerts = RIBBON_COUNT * RAW_QUADS_PER_RIBBON * VERTS_PER_QUAD;
        int stride = DefaultVertexFormat.POSITION_COLOR.getVertexSize();
        try (ByteBufferBuilder byteBuf = ByteBufferBuilder.exactlySized(totalVerts * stride)) {
            BufferBuilder builder = new BufferBuilder(byteBuf, PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);

            for (int r = 0; r < RIBBON_COUNT; r++) {
                float radius = switch (r) {
                    case 0 -> 80.0F;
                    case 1 -> 84.0F;
                    case 2 -> 77.0F;
                    case 3 -> 82.0F;
                    case 4 -> 74.0F;
                    default -> 79.0F;
                };
                float baseY = switch (r) {
                    case 0 -> 16.0F;
                    case 1 -> 26.0F;
                    case 2 -> 36.0F;
                    case 3 -> 13.0F;
                    case 4 -> 44.0F;
                    default -> 30.0F;
                };
                float curtainHeight = switch (r) {
                    case 0 -> 34.0F;
                    case 1 -> 30.0F;
                    case 2 -> 28.0F;
                    case 3 -> 32.0F;
                    case 4 -> 25.0F;
                    default -> 29.0F;
                };
                float arcSpan = switch (r) {
                    case 0 -> 280.0F;
                    case 1 -> 250.0F;
                    case 2 -> 230.0F;
                    case 3 -> 270.0F;
                    case 4 -> 220.0F;
                    default -> 240.0F;
                };
                float startAngleDeg = switch (r) {
                    case 0 -> -140.0F;
                    case 1 -> -55.0F;
                    case 2 -> -165.0F;
                    case 3 -> 30.0F;
                    case 4 -> -100.0F;
                    default -> 110.0F;
                };

                // Нижняя яркая кромка: изумруд, скалк-бирюза, ледяной циан
                int botR = switch (r) {
                    case 0 -> 32;
                    case 1 -> 35;
                    case 2 -> 95;
                    case 3 -> 41;   // скалк-бирюза Эха
                    case 4 -> 185;
                    default -> 55;
                };
                int botG = switch (r) {
                    case 0 -> 255;
                    case 1 -> 242;
                    case 2 -> 175;
                    case 3 -> 240;
                    case 4 -> 130;
                    default -> 255;
                };
                int botB = switch (r) {
                    case 0 -> 175;
                    case 1 -> 235;
                    case 2 -> 255;
                    case 3 -> 227;
                    case 4 -> 255;
                    default -> 210;
                };

                // Средний переходный пояс: яркий электрик-циан / аметист
                int midR = switch (r) {
                    case 0 -> 48;
                    case 1 -> 95;
                    case 2 -> 155;
                    case 3 -> 52;
                    case 4 -> 235;
                    default -> 115;
                };
                int midG = switch (r) {
                    case 0 -> 215;
                    case 1 -> 165;
                    case 2 -> 110;
                    case 3 -> 195;
                    case 4 -> 125;
                    default -> 195;
                };
                int midB = 255;

                // Верхняя тающая кромка: астральный фиолет и маджента
                int topR = switch (r) {
                    case 0 -> 115;
                    case 1 -> 165;
                    case 2 -> 215;
                    case 3 -> 110;
                    case 4 -> 255;
                    default -> 175;
                };
                int topG = switch (r) {
                    case 0 -> 80;
                    case 1 -> 75;
                    case 2 -> 70;
                    case 3 -> 95;
                    case 4 -> 165;
                    default -> 85;
                };
                int topB = switch (r) {
                    case 0 -> 255;
                    case 1 -> 255;
                    case 2 -> 245;
                    case 3 -> 255;
                    case 4 -> 215;
                    default -> 255;
                };

                for (int i = 0; i < SEGMENTS_PER_RIBBON; i++) {
                    float t0 = i / (float) SEGMENTS_PER_RIBBON;
                    float t1 = (i + 1) / (float) SEGMENTS_PER_RIBBON;
                    float edgeFade0 = (float) Math.sin(t0 * Math.PI);
                    float edgeFade1 = (float) Math.sin(t1 * Math.PI);

                    // Вертикальные световые «столбы» внутри занавеса для живой текстуры авроры
                    float ray0 = 0.68F + 0.32F * (float) Math.sin(t0 * Math.PI * 19.0 + r * 2.3);
                    float ray1 = 0.68F + 0.32F * (float) Math.sin(t1 * Math.PI * 19.0 + r * 2.3);

                    float wave0 = (float) Math.sin(t0 * Math.PI * 5.0 + r * 1.9);
                    float wave1 = (float) Math.sin(t1 * Math.PI * 5.0 + r * 1.9);
                    double a0 = Math.toRadians(startAngleDeg + t0 * arcSpan);
                    double a1 = Math.toRadians(startAngleDeg + t1 * arcSpan);
                    float r0 = radius + wave0 * 10.5F;
                    float r1 = radius + wave1 * 10.5F;

                    float x0 = (float) Math.sin(a0) * r0;
                    float z0 = (float) Math.cos(a0) * r0;
                    float x1 = (float) Math.sin(a1) * r1;
                    float z1 = (float) Math.cos(a1) * r1;

                    float yBot0 = baseY + (float) Math.cos(t0 * Math.PI * 3.0 + r) * 5.0F;
                    float yBot1 = baseY + (float) Math.cos(t1 * Math.PI * 3.0 + r) * 5.0F;
                    float h0 = curtainHeight * (0.72F + 0.28F * edgeFade0);
                    float h1 = curtainHeight * (0.72F + 0.28F * edgeFade1);

                    float yMid0 = yBot0 + h0 * 0.42F;
                    float yMid1 = yBot1 + h1 * 0.42F;
                    float yTop0 = yBot0 + h0;
                    float yTop1 = yBot1 + h1;

                    float midScale = 0.93F;
                    float topScale = 0.83F;
                    float mx0 = x0 * midScale, mz0 = z0 * midScale;
                    float mx1 = x1 * midScale, mz1 = z1 * midScale;
                    float tx0 = x0 * topScale, tz0 = z0 * topScale;
                    float tx1 = x1 * topScale, tz1 = z1 * topScale;

                    int aBot0 = Math.max(0, Math.min(255, (int) (edgeFade0 * ray0 * 195.0F)));
                    int aBot1 = Math.max(0, Math.min(255, (int) (edgeFade1 * ray1 * 195.0F)));
                    int aMid0 = Math.max(0, Math.min(255, (int) (edgeFade0 * ray0 * 125.0F)));
                    int aMid1 = Math.max(0, Math.min(255, (int) (edgeFade1 * ray1 * 125.0F)));
                    int aTop0 = Math.max(0, Math.min(255, (int) (edgeFade0 * 14.0F)));
                    int aTop1 = Math.max(0, Math.min(255, (int) (edgeFade1 * 14.0F)));

                    int colBot0 = ARGB.color(aBot0, botR, botG, botB);
                    int colBot1 = ARGB.color(aBot1, botR, botG, botB);
                    int colMid0 = ARGB.color(aMid0, midR, midG, midB);
                    int colMid1 = ARGB.color(aMid1, midR, midG, midB);
                    int colTop0 = ARGB.color(aTop0, topR, topG, topB);
                    int colTop1 = ARGB.color(aTop1, topR, topG, topB);

                    // Нижний яркий ярус (bot -> mid)
                    elaya$addDoubleSidedQuad(
                        builder,
                        x0, yBot0, z0, colBot0,
                        x1, yBot1, z1, colBot1,
                        mx1, yMid1, mz1, colMid1,
                        mx0, yMid0, mz0, colMid0
                    );
                    // Верхний тающий шлейф (mid -> top)
                    elaya$addDoubleSidedQuad(
                        builder,
                        mx0, yMid0, mz0, colMid0,
                        mx1, yMid1, mz1, colMid1,
                        tx1, yTop1, tz1, colTop1,
                        tx0, yTop0, tz0, colTop0
                    );
                }
            }

            try (MeshData mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "NoctoAstral Aurora Borealis", 32, mesh.vertexBuffer());
            }
        }
    }
}
