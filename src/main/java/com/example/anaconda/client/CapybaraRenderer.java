package com.example.anaconda.client;

import com.example.anaconda.AnacondaMod;
import com.example.anaconda.CapybaraEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class CapybaraRenderer extends MobRenderer<CapybaraEntity, LivingEntityRenderState, CapybaraModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/capivara.png");

    public CapybaraRenderer(EntityRendererProvider.Context context) {
        super(context, new CapybaraModel(context.bakeLayer(AnacondaClient.CAPYBARA)), 0.5F);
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
