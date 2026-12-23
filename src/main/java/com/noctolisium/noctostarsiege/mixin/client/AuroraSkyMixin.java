package com.noctolisium.noctostarsiege.mixin.client;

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
import com.noctolisium.noctostarsiege.winter.client.config.WinterClientConfig;
import com.noctolisium.noctostarsiege.winter.state.WinterSeasonState;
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

@Mixin({SkyRenderer.class})
public abstract class AuroraSkyMixin {
    @Unique
    private static final int SEGMENTS_PER_RIBBON = 36;
    @Unique
    private static final int RIBBON_COUNT = 3;
    @Unique
    private static final int VERTS_PER_QUAD = 4;
    @Unique
    private static final int TOTAL_QUADS = 108;
    @Unique
    private GpuBuffer elaya$auroraBuffer;

    @Inject(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSunMoonAndStars(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V",
            shift = Shift.AFTER
        )}
    )
    private void elaya$renderAuroraCurtains(SkyRenderState state, RenderPass renderPass, Vector4f fogColor, CallbackInfo ci) {
        if (state.skybox == Skybox.OVERWORLD && (WinterSeasonState.auroraEnabled || WinterSeasonState.starfallActive)) {
            int intensityCfg = WinterClientConfig.auroraIntensity;
            if (intensityCfg > 0 || WinterSeasonState.starfallActive) {
                float nightFactor = Math.min(1.0F, state.starBrightness * 2.2F);
                if (WinterSeasonState.starfallActive) {
                    nightFactor = Math.max(nightFactor, 0.85F);
                }

                if (!(nightFactor <= 0.02F)) {
                    float configScale = Math.max(0.35F, Math.min(1.35F, intensityCfg / 4.0F));
                    float starfallBoost = WinterSeasonState.starfallActive ? 1.45F : 1.0F;
                    float baseAlpha = Math.min(0.92F, nightFactor * configScale * starfallBoost * 0.62F);
                    if (!(baseAlpha <= 0.01F)) {
                        if (this.elaya$auroraBuffer == null) {
                            this.elaya$auroraBuffer = elaya$buildAuroraBuffer();
                        }

                        double timeSec = System.currentTimeMillis() % 600000L / 1000.0;
                        CompiledRenderPipeline pipeline = RenderSystem.getCompiledPipeline(
                            RenderPipelines.sky(new SkyParameters(SkyElement.SUNRISE_SUNSET)), renderPass.activeSubpass()
                        );
                        renderPass.pushDebugGroup(() -> "ElayaPlus Aurora Borealis");
                        renderPass.setPipeline(pipeline);
                        RenderSystem.bindDefaultUniforms(renderPass);
                        renderPass.setVertexBuffer(0, this.elaya$auroraBuffer.slice());
                        Matrix4fStack mvStack = RenderSystem.getModelViewStack();

                        for (int r = 0; r < 3; r++) {
                            float yawDrift = (float)(timeSec * (r == 0 ? 1.2 : (r == 1 ? -0.9 : 0.65)) + r * 42.0);
                            float pitchSway = (float)Math.sin(timeSec * (0.28 + r * 0.09) + r * 2.1) * 3.5F;
                            float rollSway = (float)Math.cos(timeSec * (0.22 + r * 0.07) + r * 1.4) * 2.5F;
                            float pulse = 0.82F + 0.18F * (float)Math.sin(timeSec * (0.65 + r * 0.25) + r * 1.7);
                            float ribbonAlpha = baseAlpha * pulse * (r == 0 ? 1.0F : (r == 1 ? 0.78F : (WinterSeasonState.starfallActive ? 0.85F : 0.55F)));
                            PoseStack pose = new PoseStack();
                            pose.rotateDegrees(Axis.YP, yawDrift);
                            pose.rotateDegrees(Axis.XP, pitchSway);
                            pose.rotateDegrees(Axis.ZP, rollSway);
                            mvStack.pushMatrix();
                            mvStack.mul(pose.last().pose());
                            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                                .writeTransform(new Matrix4f(mvStack), new Vector4f(1.0F, 1.0F, 1.0F, ribbonAlpha));
                            renderPass.setUniform("DynamicTransforms", transforms);
                            int startQuad = r * 36;

                            for (int q = 0; q < 36; q++) {
                                renderPass.draw(4, 1, (startQuad + q) * 4, 0);
                            }

                            mvStack.popMatrix();
                        }

                        renderPass.popDebugGroup();
                    }
                }
            }
        }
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
    }

    @Unique
    private static GpuBuffer elaya$buildAuroraBuffer() {
        int totalVerts = 432;
        int stride = DefaultVertexFormat.POSITION_COLOR.getVertexSize();
        ByteBufferBuilder byteBuf = ByteBufferBuilder.exactlySized(totalVerts * stride);

        GpuBuffer var55;
        try {
            BufferBuilder builder = new BufferBuilder(byteBuf, PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);

            for (int r = 0; r < 3; r++) {
                float radius = r == 0 ? 92.0F : (r == 1 ? 96.0F : 88.0F);
                float baseY = r == 0 ? 28.0F : (r == 1 ? 38.0F : 48.0F);
                float curtainHeight = r == 0 ? 28.0F : (r == 1 ? 24.0F : 22.0F);
                float arcSpan = r == 0 ? 230.0F : (r == 1 ? 200.0F : 180.0F);
                float startAngleDeg = r == 0 ? -115.0F : (r == 1 ? -65.0F : -140.0F);
                int botR = r == 0 ? 32 : (r == 1 ? 28 : 110);
                int botG = r == 0 ? 255 : (r == 1 ? 235 : 95);
                int botB = r == 0 ? 150 : (r == 1 ? 220 : 255);
                int topR = r == 0 ? 90 : (r == 1 ? 130 : 195);
                int topG = r == 0 ? 95 : (r == 1 ? 75 : 65);
                int topB = r == 0 ? 255 : (r == 1 ? 255 : 240);

                for (int i = 0; i < 36; i++) {
                    float t0 = i / 36.0F;
                    float t1 = (i + 1) / 36.0F;
                    float edgeFade0 = (float)Math.sin(t0 * Math.PI);
                    float edgeFade1 = (float)Math.sin(t1 * Math.PI);
                    float wave0 = (float)Math.sin(t0 * Math.PI * 5.0 + r * 1.9);
                    float wave1 = (float)Math.sin(t1 * Math.PI * 5.0 + r * 1.9);
                    double a0 = Math.toRadians(startAngleDeg + t0 * arcSpan);
                    double a1 = Math.toRadians(startAngleDeg + t1 * arcSpan);
                    float r0 = radius + wave0 * 11.0F;
                    float r1 = radius + wave1 * 11.0F;
                    float x0 = (float)Math.sin(a0) * r0;
                    float z0 = (float)Math.cos(a0) * r0;
                    float x1 = (float)Math.sin(a1) * r1;
                    float z1 = (float)Math.cos(a1) * r1;
                    float yBot0 = baseY + (float)Math.cos(t0 * Math.PI * 3.0 + r) * 5.5F;
                    float yBot1 = baseY + (float)Math.cos(t1 * Math.PI * 3.0 + r) * 5.5F;
                    float yTop0 = yBot0 + curtainHeight * (0.75F + 0.25F * edgeFade0);
                    float yTop1 = yBot1 + curtainHeight * (0.75F + 0.25F * edgeFade1);
                    float topScale = 0.86F;
                    float tx0 = x0 * topScale;
                    float tz0 = z0 * topScale;
                    float tx1 = x1 * topScale;
                    float tz1 = z1 * topScale;
                    int aBot0 = Math.clamp((int)(edgeFade0 * (150.0F + wave0 * 35.0F)), 0, 255);
                    int aBot1 = Math.clamp((int)(edgeFade1 * (150.0F + wave1 * 35.0F)), 0, 255);
                    int aTop0 = Math.clamp((int)(edgeFade0 * 18.0F), 0, 255);
                    int aTop1 = Math.clamp((int)(edgeFade1 * 18.0F), 0, 255);
                    int colBot0 = ARGB.color(aBot0, botR, botG, botB);
                    int colBot1 = ARGB.color(aBot1, botR, botG, botB);
                    int colTop0 = ARGB.color(aTop0, topR, topG, topB);
                    int colTop1 = ARGB.color(aTop1, topR, topG, topB);
                    builder.addVertex(x0, yBot0, z0).setColor(colBot0);
                    builder.addVertex(x1, yBot1, z1).setColor(colBot1);
                    builder.addVertex(tx1, yTop1, tz1).setColor(colTop1);
                    builder.addVertex(tx0, yTop0, tz0).setColor(colTop0);
                }
            }

            MeshData mesh = builder.buildOrThrow();

            try {
                var55 = RenderSystem.getDevice().createBuffer(() -> "ElayaPlus Aurora Curtains", 32, mesh.vertexBuffer());
            } catch (Throwable var531) {
                if (mesh != null) {
                    try {
                        mesh.close();
                    } catch (Throwable var521) {
                        var531.addSuppressed(var521);
                    }
                }

                throw var531;
            }

            if (mesh != null) {
                mesh.close();
            }
        } catch (Throwable var54) {
            if (byteBuf != null) {
                try {
                    byteBuf.close();
                } catch (Throwable var511) {
                    var54.addSuppressed(var511);
                }
            }

            throw var54;
        }

        if (byteBuf != null) {
            byteBuf.close();
        }

        return var55;
    }
}
