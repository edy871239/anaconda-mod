package com.example.anaconda.client;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AnacondaRenderer extends MobRenderer<AnacondaEntity, AnacondaRenderState, AnacondaModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/anaconda.png");
    private static final float SIZE = 1.8F;
    private static final double SEGMENT = 10.0 * SIZE / 16.0; // comprimento em blocos

    public AnacondaRenderer(EntityRendererProvider.Context context) {
        super(context, new AnacondaModel(context.bakeLayer(AnacondaClient.LAYER)), 1.0F);
    }

    @Override
    public AnacondaRenderState createRenderState() {
        return new AnacondaRenderState();
    }

    @Override
    public void extractRenderState(AnacondaEntity entity, AnacondaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);

        double yaw = Math.toRadians(state.bodyRot);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        Vec3 forward = new Vec3(-sin, 0, cos);
        Vec3 origin = entity.getPosition(partialTick);

        // Caminho: pescoço, posição atual e depois o rastro antigo
        List<Vec3> path = new ArrayList<>();
        path.add(origin.add(forward.scale(0.75)));
        path.add(origin);
        for (Vec3 point : entity.trail) {
            if (path.size() > 2 || point.distanceToSqr(origin) > 0.06) path.add(point);
        }
        path.add(path.get(path.size() - 1).subtract(forward.scale(20)));

        int index = 0;
        double before = 0;
        for (int i = 0; i <= AnacondaRenderState.SEGMENTS; i++) {
            double wanted = i * SEGMENT;
            while (index < path.size() - 2 && before + path.get(index).distanceTo(path.get(index + 1)) < wanted) {
                before += path.get(index).distanceTo(path.get(index + 1));
                index++;
            }
            Vec3 a = path.get(index);
            Vec3 b = path.get(index + 1);
            double length = a.distanceTo(b);
            Vec3 point = length < 1.0E-4 ? a : a.lerp(b, (wanted - before) / length);

            // Serpenteio: a onda fica presa ao chão, como numa cobra de verdade
            Vec3 side = new Vec3(-(b.z - a.z), 0, b.x - a.x).normalize();
            double fade = Math.min(1.0, i / 4.0);
            double wave = Math.sin((entity.travelled - wanted) * 1.4 + state.ageInTicks * 0.03) * 0.35 * fade;
            Vec3 offset = point.add(side.scale(wave)).subtract(origin);

            float scale = 16.0F / SIZE;
            state.joints[i][0] = (float) (offset.x * cos + offset.z * sin) * scale;
            state.joints[i][1] = 24.0F - (float) offset.y * scale;
            state.joints[i][2] = (float) (offset.x * sin - offset.z * cos) * scale;
        }
        state.charmed = entity.isCharmed();
        state.swallow = entity.getSwallowTicks();
        if (state.charmed) raise(state);
    }

    // Encantada: ergue a frente do corpo e balança no ritmo
    private static void raise(AnacondaRenderState state) {
        float sway = (float) Math.sin(state.ageInTicks * 0.15F) * 7.0F;
        for (int i = 0; i < 5; i++) {
            state.joints[i][0] += sway * (5 - i) / 5.0F;
            state.joints[i][1] -= (5 - i) * 6.0F;
        }
    }

    @Override
    public Identifier getTextureLocation(AnacondaRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(AnacondaRenderState state, PoseStack poseStack) {
        poseStack.scale(SIZE, SIZE, SIZE);
    }

    @Override
    protected AABB getBoundingBoxForCulling(AnacondaEntity entity) {
        return super.getBoundingBoxForCulling(entity).inflate(15.0);
    }
}
