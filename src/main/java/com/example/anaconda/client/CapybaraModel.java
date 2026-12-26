package com.example.anaconda.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CapybaraModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head;
    private final ModelPart[] legs = new ModelPart[4];

    public CapybaraModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -5, -8, 10, 9, 16),
                PartPose.offset(0, 15, 0));
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 28).addBox(-4, -5, -8, 8, 7, 9), PartPose.offset(0, 12, -7));
        head.addOrReplaceChild("ears", CubeListBuilder.create()
                .texOffs(36, 28).addBox(-4, -7, -2, 2, 2, 1)
                .texOffs(36, 28).addBox(2, -7, -2, 2, 2, 1), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(44, 28).addBox(-1.5F, 0, -1.5F, 3, 5, 3),
                    PartPose.offset(i % 2 == 0 ? -3 : 3, 19, i < 2 ? -5 : 6));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        head.yRot = state.yRot * ((float) Math.PI / 180.0F);
        head.xRot = state.xRot * ((float) Math.PI / 180.0F);
        for (int i = 0; i < 4; i++) {
            float phase = i == 0 || i == 3 ? 0.0F : (float) Math.PI;
            legs[i].xRot = (float) Math.cos(state.walkAnimationPos * 0.66F + phase) * state.walkAnimationSpeed;
        }
    }
}
