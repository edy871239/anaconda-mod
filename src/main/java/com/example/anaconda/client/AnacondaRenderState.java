package com.example.anaconda.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class AnacondaRenderState extends LivingEntityRenderState {
    public static final int SEGMENTS = 14;
    public boolean charmed;
    public boolean aggressive;
    public int swallow;
    // Pontos da coluna, em unidades do modelo (x, y, z)
    public final float[][] joints = new float[SEGMENTS + 1][3];
}
