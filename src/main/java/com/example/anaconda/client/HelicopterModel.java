package com.example.anaconda.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class HelicopterModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart rotor;
    private final ModelPart tailRotor;

    public HelicopterModel(ModelPart root) {
        super(root);
        rotor = root.getChild("rotor");
        tailRotor = root.getChild("tail_rotor");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Piso, teto, colunas (laterais abertas para o jogador ver), cauda e esquis
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12, 18, -16, 24, 3, 30)
                .texOffs(0, 0).addBox(-12, -10, -12, 24, 3, 24)
                .texOffs(0, 40).addBox(-12, -7, -12, 2, 25, 2)
                .texOffs(0, 40).addBox(10, -7, -12, 2, 25, 2)
                .texOffs(0, 40).addBox(-12, -7, 10, 2, 25, 2)
                .texOffs(0, 40).addBox(10, -7, 10, 2, 25, 2)
                .texOffs(0, 0).addBox(-12, 10, -18, 24, 8, 2)
                .texOffs(0, 40).addBox(-2, 2, 14, 4, 4, 32)
                .texOffs(0, 40).addBox(-1, -8, 44, 2, 12, 4)
                .texOffs(0, 40).addBox(-12, 22, -16, 2, 2, 30)
                .texOffs(0, 40).addBox(10, 22, -16, 2, 2, 30), PartPose.ZERO);
        root.addOrReplaceChild("rotor", CubeListBuilder.create()
                .texOffs(0, 80).addBox(-40, -1, -2, 80, 1, 4)
                .texOffs(0, 88).addBox(-2, -1, -40, 4, 1, 80)
                .texOffs(0, 40).addBox(-1.5F, 0, -1.5F, 3, 4, 3), PartPose.offset(0, -14, 0));
        root.addOrReplaceChild("tail_rotor", CubeListBuilder.create().texOffs(0, 40).addBox(0, -8, -1, 1, 16, 2),
                PartPose.offset(2, 0, 46));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        rotor.yRot = state.ageInTicks * 1.3F;
        tailRotor.xRot = state.ageInTicks * 1.8F;
    }
}
