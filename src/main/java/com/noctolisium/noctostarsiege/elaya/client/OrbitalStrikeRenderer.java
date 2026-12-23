package com.noctolisium.noctostarsiege.elaya.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.noctolisium.noctostarsiege.elaya.entity.OrbitalStrikeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * 3D-рендерер «Орбитальной Коррекции» (ElayaPlus 1.2.3 + Orbital Railgun), 100% Vulkan + OpenGL safe:
 * - Использует НЕПРОЗРАЧНЫЙ RenderTypes.beaconBeam(..., false) с полноценной записью в буфер глубины (depth write),
 *   поэтому кольца, направляющие полосы и ядро луча плотные, яркие, чёткие и НЕ просвечивают сквозь воду и лёд!
 * - Полупрозрачный слой RenderTypes.beaconBeam(..., true) используется только для мягкого внешнего ореола луча.
 */
public class OrbitalStrikeRenderer extends EntityRenderer<OrbitalStrikeEntity, OrbitalStrikeRenderer.StrikeRenderState> {
    private static final float MID_AIR_Y = 30.0f;
    private static final float HIGH_AIR_Y = 76.0f;
    private static final float BEAM_BOTTOM_Y = -128.0f;
    private static final float BEAM_TOP_Y = 310.0f;
    private static final int FULL_BRIGHT = 15728880;

    private static final RenderType SOLID_TECH_LAYER = RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, false);
    private static final RenderType GLOW_HALO_LAYER = RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, true);

    public OrbitalStrikeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    @Override
    protected boolean affectedByCulling(OrbitalStrikeEntity entity) {
        return false;
    }

    @Override
    public StrikeRenderState createRenderState() {
        return new StrikeRenderState();
    }

    @Override
    public void extractRenderState(OrbitalStrikeEntity entity, StrikeRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.radius = entity.getRadius();
        state.ageExact = entity.getAgeTicks() + partialTick;
        state.blockX = entity.getBlockX();
        state.blockY = entity.getBlockY();
        state.blockZ = entity.getBlockZ();
        state.destructive = entity.isDestructive();
    }

    @Override
    public void submit(StrikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.ageExact;
        if (age < OrbitalStrikeEntity.PHASE3_STRIKE_TICK) {
            renderTargetingSystem(state, poseStack, collector, camera);
        } else if (age < OrbitalStrikeEntity.PHASE4_SCAR_TICK + 42.0f) {
            renderOrbitalBeam(state, poseStack, collector);
        }
    }

    // ==================== ФАЗЫ 1, 2 И 2.5: ПЛОТНАЯ ВЫСОКОТЕХНОЛОГИЧНАЯ ПОМЕТКА (СНИЗУ И В ВОЗДУХЕ) ====================

    private void renderTargetingSystem(StrikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.ageExact;
        float progress = Math.clamp(age / (float) OrbitalStrikeEntity.PHASE3_STRIKE_TICK, 0.0f, 1.0f);
        boolean inPinch = age >= OrbitalStrikeEntity.PHASE2_PINCH_TICK;
        float pinchT = inPinch
                ? Math.clamp((age - OrbitalStrikeEntity.PHASE2_PINCH_TICK) / 12.0f, 0.0f, 1.0f)
                : 0.0f;

        float time = age * 0.05f;
        float r = state.radius;
        float thickScale = Math.clamp(r / 16.0f, 0.9f, 2.6f);
        float openFactor = Math.clamp(age / 35.0f, 0.25f, 1.0f);

        // Насыщенная палитра ElayaPlus + Orbital Railgun (непрозрачные цвета с пульсацией яркости)
        int colR, colG, colB;
        if (age < OrbitalStrikeEntity.PHASE2_CHARGE_TICK) {
            float t = age / (float) OrbitalStrikeEntity.PHASE2_CHARGE_TICK;
            colR = (int) Mth.lerp(t, 57, 0);
            colG = (int) Mth.lerp(t, 230, 229);
            colB = (int) Mth.lerp(t, 122, 255);
        } else if (!inPinch) {
            float t = (age - OrbitalStrikeEntity.PHASE2_CHARGE_TICK) / (float) (OrbitalStrikeEntity.PHASE2_PINCH_TICK - OrbitalStrikeEntity.PHASE2_CHARGE_TICK);
            if (t < 0.65f) {
                float u = t / 0.65f;
                colR = (int) Mth.lerp(u, 0, 255);
                colG = (int) Mth.lerp(u, 229, 179);
                colB = (int) Mth.lerp(u, 255, 24);
            } else {
                float u = (t - 0.65f) / 0.35f;
                colR = (int) Mth.lerp(u, 255, 224);
                colG = (int) Mth.lerp(u, 179, 82);
                colB = (int) Mth.lerp(u, 24, 82);
            }
        } else {
            colR = (int) Mth.lerp(pinchT, 224, 255);
            colG = (int) Mth.lerp(pinchT, 82, 245);
            colB = (int) Mth.lerp(pinchT, 82, 245);
        }

        float pulse = inPinch
                ? (0.82f + 0.18f * (float) Math.sin(age * 1.9f))
                : (age >= OrbitalStrikeEntity.PHASE2_CHARGE_TICK
                ? (0.80f + 0.20f * (float) Math.sin(age * 0.75f))
                : (0.88f + 0.12f * (float) Math.sin(age * 0.22f)));

        final int fR = Math.clamp((int) (colR * pulse), 0, 255);
        final int fG = Math.clamp((int) (colG * pulse), 0, 255);
        final int fB = Math.clamp((int) (colB * pulse), 0, 255);
        final int subR = Math.clamp((int) (colR * 0.62f + 85), 0, 255);
        final int subG = Math.clamp((int) (colG * 0.62f + 95), 0, 255);
        final int subB = Math.clamp((int) (colB * 0.62f + 95), 0, 255);
        final float scanY = (float) ((Math.sin(time * 1.35f) * 0.5 + 0.5) * HIGH_AIR_Y);

        // НЕПРОЗРАЧНЫЙ слой с записью глубины (SOLID_TECH_LAYER): чёткие полосы, не просвечивают сквозь воду и лёд!
        collector.submitCustomGeometry(poseStack, SOLID_TECH_LAYER, (pose, vc) -> {
            // 1. СНИЗУ (на земле): внешнее сегментированное кольцо, внутренний контр-контур, кольцо захвата, перекрестие
            float groundR = r * (inPinch ? Mth.lerp(pinchT, 1.0f, 0.88f) : 1.0f);
            addSegmentedRing(pose, vc, 0.24f, groundR, 0.58f * thickScale, 48, 3, time * 0.55f, fR, fG, fB, 255);
            addSegmentedRing(pose, vc, 0.30f, groundR * 0.68f, 0.34f * thickScale, 32, 2, -time * 1.05f, subR, subG, subB, 255);

            float lockR = inPinch
                    ? Mth.lerp(pinchT, r * 0.18f, 0.6f)
                    : Mth.lerp(progress, r * 0.96f, r * 0.18f);
            addSegmentedRing(pose, vc, 0.36f, lockR, 0.30f * thickScale, 32, 1, time * 1.9f, 255, 255, 255, 255);
            addCrosshair(pose, vc, 0.26f, r * 0.94f, 0.16f * thickScale, fR, fG, fB, 255);

            // 2. В ВОЗДУХЕ — Средний фокусирующий контур (+30м)
            float midR = r * 0.82f * openFactor * (inPinch ? Mth.lerp(pinchT, 1.0f, 0.45f) : 1.0f);
            addSegmentedRing(pose, vc, MID_AIR_Y, midR, 0.64f * thickScale, 36, 4, -time * 0.85f, fR, fG, fB, 255);
            addSegmentedRing(pose, vc, MID_AIR_Y + 0.6f, midR * 0.54f, 0.34f * thickScale, 24, 2, time * 1.55f, subR, subG, subB, 255);

            // 3. В ВОЗДУХЕ — Верхняя орбитальная апертура (+76м)
            float highR = r * 0.95f * openFactor * (inPinch ? Mth.lerp(pinchT, 1.0f, 0.55f) : 1.0f);
            addSegmentedRing(pose, vc, HIGH_AIR_Y, highR, 1.10f * thickScale, 48, 4, time * 0.48f, fR, fG, fB, 255);
            addSegmentedRing(pose, vc, HIGH_AIR_Y - 1.5f, highR * 0.65f, 0.55f * thickScale, 32, 3, -time * 1.25f, 255, 255, 255, 255);

            // 4. 4 вертикальных лазерных направляющих от земли до орбитального затвора (+76м)
            float guideR = inPinch ? Mth.lerp(pinchT, r, r * 0.35f) : r;
            for (int i = 0; i < 4; i++) {
                float angle = (float) (i * Math.PI * 0.5 + time * 0.16f);
                float lx = (float) Math.cos(angle) * guideR;
                float lz = (float) Math.sin(angle) * guideR;
                addVerticalBeamRibbon(pose, vc, lx, lz, 0.24f, HIGH_AIR_Y, 0.20f * thickScale, fR, fG, fB, 255);
            }

            // 5. Центральный прицельный луч (в фазе 2.5 — «вакуумный вдох» в тончайшую белую иглу)
            float pilotWidth = inPinch
                    ? Mth.lerp(pinchT, 0.72f * thickScale, 0.08f)
                    : (0.12f + progress * 0.52f) * thickScale;
            addVerticalCylinder(pose, vc, 0.24f, BEAM_TOP_Y, pilotWidth, 12, fR, fG, fB, 255);

            // 6. Сканирующее кольцо, бегающее между землёй и небом
            if (!inPinch) {
                addSegmentedRing(pose, vc, scanY, r * 0.96f, 0.28f * thickScale, 36, 1, time * 2.1f, 200, 255, 250, 255);
            }
        });

        // 7. 3D-ЦИФЕРКИ, КООРДИНАТЫ И ТЕЛЕМЕТРИЯ (и снизу, и в воздухе)
        renderHolographicTelemetry(state, poseStack, collector, camera, progress, inPinch, colR, colG, colB);
    }

    private void renderHolographicTelemetry(
            StrikeRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera,
            float progress,
            boolean inPinch,
            int colR, int colG, int colB
    ) {
        Font font = Minecraft.getInstance().font;
        if (font == null || camera == null || camera.orientation == null) return;

        int argb = (0xFF << 24) | (colR << 16) | (colG << 8) | colB;
        int whiteArgb = 0xFFFFFFFF;
        int cyanArgb = 0xFFB9FFFA;
        int bgColor = 0x99040D14;

        float remainingSec = Math.max(0.0f, (OrbitalStrikeEntity.PHASE3_STRIKE_TICK - state.ageExact) / 20.0f);
        float powerPct = progress * 100.0f;
        int tickInt = (int) state.ageExact;
        int hexCode = ((tickInt * 7919) ^ (state.blockX * 31) ^ (state.blockZ * 17)) & 0xFFFF;
        int syncDec = Math.abs((tickInt * 13) % 10);

        String statusLine = inPinch
                ? "[72:00:00 // VACUUM PINCH — FIRING]"
                : (state.ageExact >= OrbitalStrikeEntity.PHASE2_CHARGE_TICK
                ? "[72:00:00 // RAILGUN OVERCHARGE]"
                : "[72:00:00 // ORBITAL CORRECTION]");
        String coordLine = String.format("X:%d  Y:%d  Z:%d  R:%.0fm", state.blockX, state.blockY, state.blockZ, state.radius);
        String timerLine = String.format("T-%05.2fs   PWR:%05.1f%%", remainingSec, powerPct);
        String hexLine = String.format("0x%04X // SYNC:99.%d%% // %s", hexCode, syncDec, state.destructive ? "LIVE" : "SIM");

        float rScale = Math.clamp(state.radius / 20.0f, 0.85f, 2.2f);

        // НИЖНИЕ ГОЛОГРАФИЧЕСКИЕ ПАНЕЛИ (4 стороны по периметру у земли)
        float labelDist = state.radius + 1.8f;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5 + Math.PI * 0.25;
            float tx = (float) Math.cos(a) * labelDist;
            float tz = (float) Math.sin(a) * labelDist;
            submitFloatingLines(poseStack, collector, camera, font, tx, 4.2f, tz, 0.045f * rScale, bgColor,
                    new String[]{ statusLine, coordLine, timerLine, hexLine },
                    new int[]{ argb, whiteArgb, argb, cyanArgb });
        }

        // ЦЕНТРАЛЬНАЯ НИЖНЯЯ ОТМЕТКА У ЭПИЦЕНТРА
        submitFloatingLines(poseStack, collector, camera, font, 0.0f, 3.8f, 0.0f, 0.042f, bgColor,
                new String[]{ statusLine, timerLine, hexLine },
                new int[]{ argb, whiteArgb, cyanArgb });

        // ВОЗДУШНЫЕ ГОЛОГРАФИЧЕСКИЕ ПАНЕЛИ (+30м и +76м)
        String midAirLine1 = String.format("ALT:+%.0fm  LOCK:ACTIVE  [0x%04X]", MID_AIR_Y, (hexCode ^ 0x3A9C) & 0xFFFF);
        String midAirLine2 = String.format("CHARGE // %05.1f%%   T-%05.2fs", powerPct, remainingSec);
        float midDist = state.radius * 0.86f;
        submitFloatingLines(poseStack, collector, camera, font, midDist, MID_AIR_Y + 2.0f, 0.0f, 0.072f * rScale, bgColor,
                new String[]{ midAirLine1, midAirLine2 },
                new int[]{ argb, whiteArgb });
        submitFloatingLines(poseStack, collector, camera, font, -midDist, MID_AIR_Y + 2.0f, 0.0f, 0.072f * rScale, bgColor,
                new String[]{ midAirLine1, midAirLine2 },
                new int[]{ argb, whiteArgb });

        String highAirLine1 = String.format("ORBITAL APERTURE // ALT:+%.0fm", HIGH_AIR_Y);
        String highAirLine2 = String.format("72:00:00  [0x%04X]  T-%05.2fs", (hexCode ^ 0xF105) & 0xFFFF, remainingSec);
        float highDist = state.radius * 0.95f;
        submitFloatingLines(poseStack, collector, camera, font, 0.0f, HIGH_AIR_Y + 3.2f, highDist, 0.095f * rScale, bgColor,
                new String[]{ highAirLine1, highAirLine2 },
                new int[]{ argb, whiteArgb });
        submitFloatingLines(poseStack, collector, camera, font, 0.0f, HIGH_AIR_Y + 3.2f, -highDist, 0.095f * rScale, bgColor,
                new String[]{ highAirLine1, highAirLine2 },
                new int[]{ argb, whiteArgb });

        // Вертикальные высотные отметки (+18м, +52м)
        submitFloatingLines(poseStack, collector, camera, font, 0.0f, 18.0f, state.radius + 1.0f, 0.052f * rScale, bgColor,
                new String[]{ String.format("[+18m] // 0x%04X", (hexCode + 18) & 0xFFFF) },
                new int[]{ cyanArgb });
        submitFloatingLines(poseStack, collector, camera, font, 0.0f, 52.0f, state.radius + 1.0f, 0.062f * rScale, bgColor,
                new String[]{ String.format("[+52m] // 0x%04X", (hexCode + 52) & 0xFFFF) },
                new int[]{ cyanArgb });
    }

    private void submitFloatingLines(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera,
            Font font,
            float x, float y, float z,
            float scale,
            int bgColor,
            String[] lines,
            int[] colors
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.rotate(camera.orientation);
        poseStack.scale(-scale, -scale, scale);

        for (int i = 0; i < lines.length; i++) {
            Component comp = Component.literal(lines[i]);
            float w = -font.width(comp) * 0.5f;
            float lineY = i * 11.0f;
            collector.submitText(poseStack, w, lineY, comp.getVisualOrderText(), false, Font.DisplayMode.NORMAL, FULL_BRIGHT, colors[i], bgColor, 0);
        }
        poseStack.popPose();
    }

    // ==================== ФАЗЫ 3 И 4: ПЛОТНОЕ ЯДРО ЛУЧА + СВЕЧЕНИЕ ОБОЛОЧКИ ====================

    private void renderOrbitalBeam(StrikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float age = state.ageExact;
        float r = state.radius;
        float strikeElapsed = age - OrbitalStrikeEntity.PHASE3_STRIKE_TICK;
        float time = age * 0.05f;

        float beamScale;
        float beamFade;
        if (age < OrbitalStrikeEntity.PHASE4_SCAR_TICK) {
            float pulse = 0.94f + 0.06f * (float) Math.sin(age * 0.9f);
            beamScale = pulse;
            beamFade = 1.0f;
        } else {
            float collapseT = Math.clamp((age - OrbitalStrikeEntity.PHASE4_SCAR_TICK) / 20.0f, 0.0f, 1.0f);
            beamScale = Math.max(0.0f, 1.0f - collapseT);
            beamFade = (float) Math.pow(1.0f - collapseT, 1.3);
        }

        float apertureCloseT = age >= OrbitalStrikeEntity.PHASE4_SCAR_TICK
                ? Math.clamp((age - OrbitalStrikeEntity.PHASE4_SCAR_TICK) / 40.0f, 0.0f, 1.0f)
                : 0.0f;
        float apertureFade = 1.0f - apertureCloseT;

        float coreR = r * 0.16f * beamScale;
        float midR = r * 0.28f * beamScale;
        float outerR = r * 0.38f * beamScale;

        float shockT = Math.clamp(strikeElapsed / 45.0f, 0.0f, 1.0f);
        float shockR = r * (0.4f + shockT * 1.45f);
        int shockAlpha = (int) (225.0f * (float) Math.pow(1.0f - shockT, 1.6));

        int midAlpha = (int) (185.0f * beamFade);
        int outerAlpha = (int) (125.0f * beamFade);

        // 1. НЕПРОЗРАЧНЫЙ слой: белое ядро, 8 вращающихся рёбер и орбитальная апертура в небе
        collector.submitCustomGeometry(poseStack, SOLID_TECH_LAYER, (pose, vc) -> {
            if (beamScale > 0.02f) {
                addVerticalCylinder(pose, vc, BEAM_BOTTOM_Y, BEAM_TOP_Y, coreR, 18, 255, 255, 255, 255);

                float ribR = outerR * 1.15f;
                float ribW = Math.max(0.30f, r * 0.026f) * beamScale;
                for (int i = 0; i < 8; i++) {
                    float a = (float) (i * Math.PI * 0.25 + time * 1.25f);
                    float rx = (float) Math.cos(a) * ribR;
                    float rz = (float) Math.sin(a) * ribR;
                    addVerticalBeamRibbon(pose, vc, rx, rz, BEAM_BOTTOM_Y, BEAM_TOP_Y, ribW, 180, 255, 240, 255);
                }
            }

            if (apertureFade > 0.03f) {
                float apR = r * 0.95f * (1.0f - apertureCloseT * 0.82f);
                addSegmentedRing(pose, vc, HIGH_AIR_Y, apR, 1.85f, 48, 4, time * 1.1f, 57, 230, 122, 255);
                addSegmentedRing(pose, vc, HIGH_AIR_Y - 1.5f, apR * 0.68f, 0.95f, 32, 2, -time * 1.9f, 220, 255, 255, 255);
            }
        });

        // 2. ПОЛУПРОЗРАЧНЫЙ ореол: внешняя плазменная оболочка луча и ударная волна на земле
        collector.submitCustomGeometry(poseStack, GLOW_HALO_LAYER, (pose, vc) -> {
            if (beamFade > 0.01f) {
                addVerticalCylinder(pose, vc, BEAM_BOTTOM_Y, BEAM_TOP_Y, midR, 18, 95, 245, 210, midAlpha);
                addVerticalCylinder(pose, vc, BEAM_BOTTOM_Y, BEAM_TOP_Y, outerR, 18, 35, 215, 165, outerAlpha);
            }
            if (shockAlpha > 2) {
                addSegmentedRing(pose, vc, 0.40f, shockR, 2.2f * (1.0f - shockT * 0.4f), 48, 1, time * 2.5f, 215, 255, 250, shockAlpha);
                addSegmentedRing(pose, vc, 1.4f, shockR * 0.72f, 1.2f, 36, 2, -time * 4.0f, 57, 230, 122, (int) (shockAlpha * 0.85f));
            }
        });
    }

    // ==================== ГЕОМЕТРИЧЕСКИЕ ПРИМИТИВЫ (Формат RenderTypes.beaconBeam) ====================

    private static void addSegmentedRing(
            PoseStack.Pose pose, VertexConsumer vc,
            float y, float radius, float thickness,
            int segments, int gapMod, float rotOffset,
            int r, int g, int b, int a
    ) {
        if (a <= 1 || radius <= 0.02f) return;
        float rIn = Math.max(0.02f, radius - thickness * 0.5f);
        float rOut = radius + thickness * 0.5f;
        float step = (float) (Math.PI * 2.0 / segments);

        for (int i = 0; i < segments; i++) {
            if (gapMod > 1 && (i % gapMod == 0)) continue;
            float a0 = rotOffset + i * step;
            float a1 = a0 + step * 0.92f;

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

    private static void addCrosshair(
            PoseStack.Pose pose, VertexConsumer vc,
            float y, float length, float halfWidth,
            int r, int g, int b, int a
    ) {
        addQuadDoubleSided(pose, vc,
                -length, y, -halfWidth,
                length, y, -halfWidth,
                length, y, halfWidth,
                -length, y, halfWidth,
                r, g, b, a);
        addQuadDoubleSided(pose, vc,
                -halfWidth, y, -length,
                halfWidth, y, -length,
                halfWidth, y, length,
                -halfWidth, y, length,
                r, g, b, a);
    }

    private static void addVerticalBeamRibbon(
            PoseStack.Pose pose, VertexConsumer vc,
            float cx, float cz, float yMin, float yMax, float halfW,
            int r, int g, int b, int a
    ) {
        if (a <= 1 || halfW <= 0.005f) return;
        addQuadDoubleSided(pose, vc,
                cx - halfW, yMin, cz,
                cx + halfW, yMin, cz,
                cx + halfW, yMax, cz,
                cx - halfW, yMax, cz,
                r, g, b, a);
        addQuadDoubleSided(pose, vc,
                cx, yMin, cz - halfW,
                cx, yMin, cz + halfW,
                cx, yMax, cz + halfW,
                cx, yMax, cz - halfW,
                r, g, b, a);
    }

    private static void addVerticalCylinder(
            PoseStack.Pose pose, VertexConsumer vc,
            float yMin, float yMax, float radius, int sides,
            int r, int g, int b, int a
    ) {
        if (a <= 1 || radius <= 0.01f) return;
        float step = (float) (Math.PI * 2.0 / sides);
        for (int i = 0; i < sides; i++) {
            float a0 = i * step;
            float a1 = (i + 1) * step;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;

            addQuadDoubleSided(pose, vc,
                    x0, yMin, z0,
                    x1, yMin, z1,
                    x1, yMax, z1,
                    x0, yMax, z0,
                    r, g, b, a);
        }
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

    public static final class StrikeRenderState extends EntityRenderState {
        public float radius = OrbitalStrikeEntity.DEFAULT_RADIUS;
        public float ageExact = 0.0f;
        public int blockX;
        public int blockY;
        public int blockZ;
        public boolean destructive = true;
    }
}
