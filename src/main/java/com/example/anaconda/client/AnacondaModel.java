package com.example.anaconda.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class AnacondaModel extends EntityModel<AnacondaRenderState> {
    private static final int SEGMENTS = 14;
    private static final float LENGTH = 10.0F;

    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart jaw;
    private final ModelPart[] body = new ModelPart[SEGMENTS];

    public AnacondaModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        tongue = head.getChild("tongue");
        jaw = head.getChild("jaw");
        for (int i = 0; i < SEGMENTS; i++) {
            body[i] = root.getChild("body" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Na direção do modelo, -Z é a frente e y=24 é o chão
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 24).addBox(-7, -8, -14, 14, 8, 14),
                PartPose.offset(0, 23, -8));
        head.addOrReplaceChild("eyes",
                CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-7.5F, -7, -11, 2, 2, 2)
                        .texOffs(0, 48).addBox(5.5F, -7, -11, 2, 2, 2),
                PartPose.ZERO);
        head.addOrReplaceChild("fangs",
                CubeListBuilder.create()
                        .texOffs(48, 48).addBox(-5, 0, -13.2F, 1, 7, 1)
                        .texOffs(48, 48).addBox(4, 0, -13.2F, 1, 7, 1)
                        .texOffs(48, 48).addBox(-6, 0, -9, 1, 2, 1)
                        .texOffs(48, 48).addBox(5, 0, -9, 1, 2, 1),
                PartPose.ZERO);
        PartDefinition jaw = head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-6, 0, -13, 12, 2, 13)
                        .texOffs(48, 48).addBox(-5, -2, -12, 1, 2, 1)
                        .texOffs(48, 48).addBox(4, -2, -12, 1, 2, 1)
                        .texOffs(48, 48).addBox(-2, -1, -13, 1, 1, 1)
                        .texOffs(48, 48).addBox(1, -1, -13, 1, 1, 1),
                PartPose.offset(0, 0.1F, 0));
        // Fileiras de dentes: em cima (na cabeça) e embaixo (na mandíbula)
        CubeListBuilder upper = CubeListBuilder.create();
        CubeListBuilder lower = CubeListBuilder.create();
        for (int z = -12; z <= -3; z += 2) {
            upper.texOffs(48, 48).addBox(-6.8F, 0, z, 1, 2, 1).addBox(5.8F, 0, z, 1, 2, 1);
            lower.texOffs(48, 48).addBox(-6, -2, z + 1, 1, 2, 1).addBox(5, -2, z + 1, 1, 2, 1);
        }
        for (int x = -4; x <= 3; x += 2) {
            upper.texOffs(48, 48).addBox(x, 0, -14, 1, 2, 1);
            lower.texOffs(48, 48).addBox(x + 0.5F, -2, -13, 1, 2, 1);
        }
        head.addOrReplaceChild("upper_teeth", upper, PartPose.ZERO);
        jaw.addOrReplaceChild("lower_teeth", lower, PartPose.ZERO);
        head.addOrReplaceChild("horns",
                CubeListBuilder.create()
                        .texOffs(50, 8).addBox(-7.5F, -10, -10, 2, 2, 4)
                        .texOffs(50, 8).addBox(5.5F, -10, -10, 2, 2, 4),
                PartPose.ZERO);
        head.addOrReplaceChild("extra_eyes",
                CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-7.4F, -5, -7, 2, 2, 2)
                        .texOffs(0, 48).addBox(5.4F, -5, -7, 2, 2, 2)
                        .texOffs(0, 48).addBox(-4, -8.6F, -13, 2, 2, 2)
                        .texOffs(0, 48).addBox(2, -8.6F, -13, 2, 2, 2),
                PartPose.ZERO);
        head.addOrReplaceChild("tongue",
                CubeListBuilder.create().texOffs(16, 48).addBox(-1, -3, -20, 2, 1, 6),
                PartPose.ZERO);

        for (int i = 0; i < SEGMENTS; i++) {
            // O corpo vai afinando na direção da cauda
            int width = i < 8 ? 12 : 12 - (i - 7) * 3 / 2;
            int height = i < 8 ? 10 : 10 - (i - 7);
            root.addOrReplaceChild("body" + i,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-width / 2.0F, -height, -1, width, height, (int) LENGTH + 2,
                                    new CubeDeformation(i % 2 == 0 ? 0.0F : -0.15F))
                            .texOffs(50, 0).addBox(-0.5F, -height - 6, 3, 1, 6, 3),
                    PartPose.offset(0, 24, -8 + i * LENGTH));
        }
        return LayerDefinition.create(mesh, 64, 96);
    }

    @Override
    public void setupAnim(AnacondaRenderState state) {
        super.setupAnim(state);

        float[][] joints = state.joints;
        for (int i = 0; i < SEGMENTS; i++) {
            float dx = joints[i + 1][0] - joints[i][0];
            float dy = joints[i + 1][1] - joints[i][1];
            float dz = joints[i + 1][2] - joints[i][2];
            body[i].setPos(joints[i][0], joints[i][1], joints[i][2]);
            body[i].yRot = (float) Math.atan2(dx, dz);
            body[i].xRot = (float) Math.atan2(-dy, Math.sqrt(dx * dx + dz * dz));
        }
        head.setPos(joints[0][0], joints[0][1] - 2.5F, joints[0][2]);

        head.yRot = state.yRot * ((float) Math.PI / 180.0F) * 0.6F;
        head.xRot = body[0].xRot + state.xRot * ((float) Math.PI / 180.0F) * 0.6F;
        // Atacando: mordidas rápidas. Calma: abre e fecha devagar de vez em quando
        if (state.aggressive) {
            jaw.xRot = 0.1F + 0.8F * Math.abs((float) Math.sin(state.ageInTicks * 0.3F));
        } else {
            float cycle = state.ageInTicks % 100.0F;
            jaw.xRot = cycle < 30.0F ? 0.6F * (float) Math.sin(cycle / 30.0F * Math.PI) : 0.04F;
        }
        if (state.swallow > 0 && state.swallow < 50) jaw.xRot = 0.9F;
        tongue.visible = state.ageInTicks % 40.0F < 8.0F;

        if (state.swallow > 0) {
            // Boca escancarada enquanto engole, depois o volume desce até a barriga
            if (state.swallow < 50) head.xRot -= (float) Math.sin(state.swallow / 50.0 * Math.PI) * 1.1F;
            float bulge = Math.max(0.0F, Math.min(6.0F, (state.swallow - 30) / 15.0F));
            float breathe = 1.0F + 0.05F * (float) Math.sin(state.ageInTicks * 0.12F);
            for (int i = 0; i < SEGMENTS; i++) {
                float size = 1.0F + 0.9F * (float) Math.exp(-(i - bulge) * (i - bulge) / 2.0F) * breathe;
                body[i].xScale = size;
                body[i].yScale = size;
            }
        }
    }
}
