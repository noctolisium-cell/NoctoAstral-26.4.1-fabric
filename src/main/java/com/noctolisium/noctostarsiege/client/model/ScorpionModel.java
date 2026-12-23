package com.noctolisium.noctostarsiege.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class ScorpionModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head;
    private final ModelPart leftLeg1;
    private final ModelPart leftLeg2;
    private final ModelPart leftLeg3;
    private final ModelPart leftLeg4;
    private final ModelPart rightLeg1;
    private final ModelPart rightLeg2;
    private final ModelPart rightLeg3;
    private final ModelPart rightLeg4;
    private final ModelPart dard;
    private final ModelPart dard1;
    private final ModelPart dard2;
    private final ModelPart bone11;

    public ScorpionModel(ModelPart root) {
        super(root);
        this.head = root.getChild("Head");
        this.leftLeg1 = root.getChild("cotgauchejambes");
        this.leftLeg2 = root.getChild("cotgauchejambes2");
        this.leftLeg3 = root.getChild("cotgauchejambes3");
        this.leftLeg4 = root.getChild("cotgauchejambes4");
        this.rightLeg1 = root.getChild("jambedroit1");
        this.rightLeg2 = root.getChild("jambedroit2");
        this.rightLeg3 = root.getChild("jambedroit3");
        this.rightLeg4 = root.getChild("jambedroit4");
        this.dard = root.getChild("dard");
        this.dard1 = root.getChild("dard1");
        this.dard2 = root.getChild("dard2");
        this.bone11 = root.getChild("bone11");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Exact geometry ported from Scorpion's [1.15.2] Modelscorpion (32x32 texture)
        root.addOrReplaceChild(
                "Head",
                CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-1.0f, -1.0f, -1.0f, 2.0f, 2.0f, 1.0f),
                PartPose.offset(0.0f, 22.0f, -4.0f)
        );

        root.addOrReplaceChild(
                "Body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0f, -2.0f, -4.0f, 4.0f, 1.0f, 9.0f)
                        .texOffs(0, 10).addBox(-2.0f, -3.0f, -4.0f, 4.0f, 1.0f, 8.0f),
                PartPose.offset(0.0f, 24.0f, 0.0f)
        );

        // Left legs (4 articulated pairs)
        PartDefinition lg1 = root.addOrReplaceChild(
                "cotgauchejambes",
                CubeListBuilder.create().texOffs(23, 11).addBox(-0.2f, 0.0f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.0f, 22.0f, -3.0f, 0.0f, 0.0f, -0.1745f)
        );
        lg1.addOrReplaceChild(
                "bone",
                CubeListBuilder.create().texOffs(16, 19).addBox(-1.6264f, -1.4848f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(1.8264f, 1.9848f, 0.0f, 0.0f, 0.0f, 0.7854f)
        );

        PartDefinition lg2 = root.addOrReplaceChild(
                "cotgauchejambes2",
                CubeListBuilder.create().texOffs(23, 23).addBox(-0.2f, 0.0f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.0f, 22.0f, -1.0f, 0.0f, 0.0f, -0.1745f)
        );
        lg2.addOrReplaceChild(
                "bone2",
                CubeListBuilder.create().texOffs(8, 19).addBox(-1.6264f, -1.4848f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(1.8264f, 1.9848f, 0.0f, 0.0f, 0.0f, 0.7854f)
        );

        PartDefinition lg3 = root.addOrReplaceChild(
                "cotgauchejambes3",
                CubeListBuilder.create().texOffs(17, 23).addBox(-0.2f, 0.0f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.0f, 22.0f, 1.0f, 0.0f, 0.0f, -0.1745f)
        );
        lg3.addOrReplaceChild(
                "bone3",
                CubeListBuilder.create().texOffs(0, 19).addBox(-1.6264f, -1.4848f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(1.8264f, 1.9848f, 0.0f, 0.0f, 0.0f, 0.7854f)
        );

        PartDefinition lg4 = root.addOrReplaceChild(
                "cotgauchejambes4",
                CubeListBuilder.create().texOffs(11, 23).addBox(-0.2f, 0.0f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.0f, 22.0f, 3.0f, 0.0f, 0.0f, -0.1745f)
        );
        lg4.addOrReplaceChild(
                "bone4",
                CubeListBuilder.create().texOffs(17, 6).addBox(-1.6264f, -1.4848f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(1.8264f, 1.9848f, 0.0f, 0.0f, 0.0f, 0.7854f)
        );

        // Right & Left pincer arms + claws
        PartDefinition rightPincer = root.addOrReplaceChild(
                "braspincedroit",
                CubeListBuilder.create().texOffs(17, 4).addBox(-0.1828f, -0.4006f, -0.9732f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-1.0f, 22.0f, -4.0f, -1.9968f, 0.264f, -3.0013f)
        );
        rightPincer.addOrReplaceChild(
                "bone9",
                CubeListBuilder.create().texOffs(17, 2).addBox(-1.9497f, -2.0054f, 0.7902f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.704f, 2.181f, -1.7634f, 0.0f, 0.0f, 0.7854f)
        );

        PartDefinition leftPincer = root.addOrReplaceChild(
                "braspincegauche",
                CubeListBuilder.create().texOffs(17, 0).addBox(-0.1263f, -0.615f, -0.1f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(1.0f, 22.0f, -4.0f, -1.2247f, 0.2008f, -0.0664f)
        );
        leftPincer.addOrReplaceChild(
                "bone10",
                CubeListBuilder.create().texOffs(16, 14).addBox(-1.9497f, -2.0054f, 0.7894f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(2.7606f, 1.9665f, -0.8894f, 0.0f, 0.0f, 0.7854f)
        );
        leftPincer.addOrReplaceChild(
                "bone13",
                CubeListBuilder.create().texOffs(6, 3).addBox(4.1f, 1.4f, -0.12f, 1.0f, 2.0f, 0.0f),
                PartPose.ZERO
        );
        leftPincer.addOrReplaceChild(
                "bone14",
                CubeListBuilder.create().texOffs(6, 0).addBox(4.1f, 0.8491f, -0.12f, 1.0f, 2.0f, 0.0f),
                PartPose.offset(-0.065f, 0.3509f, 0.9342f)
        );
        leftPincer.addOrReplaceChild(
                "bone15",
                CubeListBuilder.create().texOffs(0, 3).addBox(-1.1885f, -0.396f, -0.1781f, 1.0f, 2.0f, 0.0f),
                PartPose.offsetAndRotation(-4.9615f, 3.496f, -0.1219f, 0.0f, -0.3491f, 0.0f)
        );
        leftPincer.addOrReplaceChild(
                "bone16",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.9035f, -0.3451f, -0.3439f, 1.0f, 2.0f, 0.0f),
                PartPose.offsetAndRotation(-4.8965f, 3.1451f, -1.0561f, 0.0f, -0.3491f, 0.0f)
        );

        // Right legs (4 articulated pairs)
        PartDefinition rl1 = root.addOrReplaceChild(
                "jambedroit1",
                CubeListBuilder.create().texOffs(5, 23).addBox(-1.8112f, -0.0495f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-2.0f, 22.0f, 3.0f, 0.0f, 0.0f, 0.1501f)
        );
        rl1.addOrReplaceChild(
                "bone5",
                CubeListBuilder.create().texOffs(16, 12).addBox(-4.6617f, -0.5208f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-0.1495f, -0.9888f, 0.0f, 0.0f, 0.0f, -0.7418f)
        );

        PartDefinition rl2 = root.addOrReplaceChild(
                "jambedroit2",
                CubeListBuilder.create().texOffs(18, 21).addBox(-1.8112f, -0.0495f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-2.0f, 22.0f, 1.0f, 0.0f, 0.0f, 0.1501f)
        );
        rl2.addOrReplaceChild(
                "bone6",
                CubeListBuilder.create().texOffs(16, 10).addBox(-4.6617f, -0.5208f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-0.1495f, -0.9888f, 0.0f, 0.0f, 0.0f, -0.7418f)
        );

        PartDefinition rl3 = root.addOrReplaceChild(
                "jambedroit3",
                CubeListBuilder.create().texOffs(12, 21).addBox(-1.8112f, -0.0495f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-2.0f, 22.0f, -1.0f, 0.0f, 0.0f, 0.1501f)
        );
        rl3.addOrReplaceChild(
                "bone7",
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.6617f, -0.5208f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-0.1495f, -0.9888f, 0.0f, 0.0f, 0.0f, -0.7418f)
        );

        PartDefinition rl4 = root.addOrReplaceChild(
                "jambedroit4",
                CubeListBuilder.create().texOffs(6, 21).addBox(-1.8112f, -0.0495f, 0.0f, 2.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-2.0f, 22.0f, -3.0f, 0.0f, 0.0f, 0.1501f)
        );
        rl4.addOrReplaceChild(
                "bone8",
                CubeListBuilder.create().texOffs(0, 6).addBox(-4.6617f, -0.5208f, 0.0f, 3.0f, 1.0f, 1.0f),
                PartPose.offsetAndRotation(-0.1495f, -0.9888f, 0.0f, 0.0f, 0.0f, -0.7418f)
        );

        // Curved segmented tail + stinger
        root.addOrReplaceChild(
                "dard",
                CubeListBuilder.create().texOffs(0, 3).addBox(-1.0f, 0.0f, 0.0f, 2.0f, 1.0f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 21.0f, 4.0f, 0.5236f, 0.0f, 0.0f)
        );
        root.addOrReplaceChild(
                "dard1",
                CubeListBuilder.create().texOffs(0, 14).addBox(-1.0f, -2.9397f, -0.342f, 2.0f, 3.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, 20.0f, 6.0f, -0.3491f, 0.0f, 0.0f)
        );
        root.addOrReplaceChild(
                "dard2",
                CubeListBuilder.create().texOffs(0, 10).addBox(-1.0f, -3.1f, -0.4f, 2.0f, 3.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, 17.0f, 7.0f, 0.5672f, 0.0f, 0.0f)
        );
        root.addOrReplaceChild(
                "bone11",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0f, -0.0765f, 1.774f, 2.0f, 1.0f, 2.0f)
                        .texOffs(0, 6).addBox(0.0f, -0.04f, 0.0f, 0.0f, 1.0f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 15.0f, 2.0f, 0.48f, 0.0f, 0.0f)
        );

        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);

        this.head.yRot = state.yRot * ((float) Math.PI / 180.0f) * 0.5f;
        this.head.xRot = state.xRot * ((float) Math.PI / 180.0f) * 0.4f;

        float walkPos = state.walkAnimationPos;
        float walkSpeed = state.walkAnimationSpeed;
        float swingA = Mth.cos(walkPos * 0.6662f * 2.0f) * 0.45f * walkSpeed;
        float swingB = Mth.cos(walkPos * 0.6662f * 2.0f + (float) Math.PI) * 0.45f * walkSpeed;

        this.leftLeg1.yRot += swingA;
        this.leftLeg2.yRot += swingB;
        this.leftLeg3.yRot += swingA;
        this.leftLeg4.yRot += swingB;

        this.rightLeg1.yRot += swingB;
        this.rightLeg2.yRot += swingA;
        this.rightLeg3.yRot += swingB;
        this.rightLeg4.yRot += swingA;

        float tailBob = Mth.sin(state.ageInTicks * 0.1f) * 0.05f;
        this.dard.xRot += tailBob;
        this.dard1.xRot += tailBob;
        this.dard2.xRot += tailBob;
        this.bone11.xRot += tailBob;
    }
}
