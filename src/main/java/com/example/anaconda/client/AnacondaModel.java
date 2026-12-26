package com.example.anaconda.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class AnacondaModel extends EntityModel<AnacondaRenderState> {
    private static final int SEGMENTS = 14;
    private static final float LENGTH = 10.0F;

    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart[] body = new ModelPart[SEGMENTS];

    public AnacondaModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        tongue = head.getChild("tongue");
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
                        .texOffs(48, 48).addBox(-5, 0, -13, 1, 4, 1)
                        .texOffs(48, 48).addBox(4, 0, -13, 1, 4, 1),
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
                            .addBox(-width / 2.0F, -height, -1, width, height, (int) LENGTH + 2),
                    PartPose.offset(0, 24, -8 + i * LENGTH));
        }
        return LayerDefinition.create(mesh, 64, 64);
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
        head.setPos(joints[0][0], joints[0][1] - 1.0F, joints[0][2]);

        head.yRot = state.yRot * ((float) Math.PI / 180.0F) * 0.6F;
        head.xRot = body[0].xRot + state.xRot * ((float) Math.PI / 180.0F) * 0.6F;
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
