package com.example.anaconda.client;

import com.example.anaconda.AnacondaMod;
import com.example.anaconda.story.TargetPayload;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = AnacondaMod.MODID, value = Dist.CLIENT)
public class AnacondaClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "anaconda"), "main");

    public static final ModelLayerLocation CAPYBARA = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "capivara"), "main");

    public static final ModelLayerLocation HELICOPTER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "helicoptero"), "main");

    @SubscribeEvent
    public static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "localizador"), LocatorHud::render);
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(TargetPayload.TYPE, (payload, context) -> LocatorScreen.point(payload.pos()));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, AnacondaModel::createBodyLayer);
        event.registerLayerDefinition(CAPYBARA, CapybaraModel::createBodyLayer);
        event.registerLayerDefinition(HELICOPTER, HelicopterModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AnacondaMod.ANACONDA.get(), AnacondaRenderer::new);
        event.registerEntityRenderer(AnacondaMod.CAPIVARA.get(), CapybaraRenderer::new);
        event.registerEntityRenderer(AnacondaMod.HELICOPTER.get(), HelicopterRenderer::new);
    }
}
