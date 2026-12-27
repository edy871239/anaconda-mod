package com.example.anaconda;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Acampamentos espalhados pela Amazônia. */
public class CampFeature extends Feature<NoneFeatureConfiguration> {
    public CampFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos floor = Ruins.ground(level, context.origin().getX(), context.origin().getZ(), 4);
        if (!level.getFluidState(floor).isEmpty()) return false;
        Ruins.camp(level, floor, context.random());
        return true;
    }
}
