package com.example.anaconda.client;

import com.example.anaconda.AnacondaMod;
import com.example.anaconda.HelicopterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class HelicopterRenderer extends MobRenderer<HelicopterEntity, LivingEntityRenderState, HelicopterModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/helicoptero.png");

    public HelicopterRenderer(EntityRendererProvider.Context context) {
        super(context, new HelicopterModel(context.bakeLayer(AnacondaClient.HELICOPTER)), 1.5F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
