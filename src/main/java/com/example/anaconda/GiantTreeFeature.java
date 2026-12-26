package com.example.anaconda;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Árvore com tronco 2x2 e galhos de 3 blocos de largura, para a anaconda andar. */
public class GiantTreeFeature extends Feature<NoneFeatureConfiguration> {
    public GiantTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos base = context.origin();

        BlockState ground = level.getBlockState(base.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)) return false;

        int height = 11 + random.nextInt(4);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    log(level, base.offset(x, y, z), Direction.Axis.Y);
                }
            }
        }

        int start = 5 + random.nextInt(2);
        int turn = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Direction side = direction.getClockWise();
            BlockPos from = base.above(start + turn++);
            int length = 6 + random.nextInt(3);
            for (int i = 1; i <= length; i++) {
                int rise = i > length / 2 ? 1 : 0;
                for (int w = -1; w <= 1; w++) {
                    log(level, from.relative(direction, i).relative(side, w).above(rise), direction.getAxis());
                }
            }
            leaves(level, from.relative(direction, length + 1), 3);
        }

        leaves(level, base.above(height), 5);
        leaves(level, base.above(height + 1), 3);
        return true;
    }

    private void log(WorldGenLevel level, BlockPos pos, Direction.Axis axis) {
        setBlock(level, pos, Blocks.JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }

    private void leaves(WorldGenLevel level, BlockPos center, int radius) {
        BlockState leaf = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (x * x + z * z <= radius * radius && level.getBlockState(pos).isAir()) {
                    setBlock(level, pos, leaf);
                }
            }
        }
    }
}
