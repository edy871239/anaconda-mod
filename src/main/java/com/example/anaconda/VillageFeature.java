package com.example.anaconda;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Vila atacada na beira do mar. */
public class VillageFeature extends Feature<NoneFeatureConfiguration> {
    public VillageFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos floor = Ruins.ground(level, context.origin().getX(), context.origin().getZ(), 6);
        Ruins.village(level, floor, context.random());
        return true;
    }
}
