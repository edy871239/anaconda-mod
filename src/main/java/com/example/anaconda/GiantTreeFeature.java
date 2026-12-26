package com.example.anaconda;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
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
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)
                && !ground.is(Blocks.PODZOL) && !ground.is(Blocks.COARSE_DIRT)) return false;

        int height = 17 + random.nextInt(6);
        for (int y = -2; y < height; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    log(level, base.offset(x, y, z), Direction.Axis.Y);
                }
            }
        }

        // Raízes tabulares: paredes de madeira que descem até o chão
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos edge = edge(base, direction).relative(direction.getClockWise(), random.nextInt(2) == 0 ? 0 : -1);
            int tall = 4 + random.nextInt(3);
            for (int i = 1; tall > 0; i++, tall -= 1 + random.nextInt(2)) {
                for (int y = -2; y < tall; y++) {
                    log(level, edge.relative(direction, i).above(y), Direction.Axis.Y);
                }
            }
        }

        // Galhos em dois andares, com 3 blocos de largura
        int start = 8 + random.nextInt(2);
        int turn = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Direction side = direction.getClockWise();
            BlockPos from = edge(base, direction).above(start + (turn++ % 2) * 4);
            int length = 6 + random.nextInt(3);
            for (int i = 1; i <= length; i++) {
                int rise = i > length / 2 ? 1 : 0;
                for (int w = -1; w <= 1; w++) {
                    log(level, from.relative(direction, i).relative(side, w).above(rise), direction.getAxis());
                }
            }
            BlockPos tip = from.relative(direction, length + 1).above(1);
            leaves(level, tip, 3);
            leaves(level, tip.above(), 2);
            vines(level, random, tip.below(), 3);
        }

        // Copa larga em guarda-chuva
        leaves(level, base.above(height - 1), 6);
        leaves(level, base.above(height), 7);
        leaves(level, base.above(height + 1), 5);
        leaves(level, base.above(height + 2), 2);
        vines(level, random, base.above(height - 2), 6);

        // Cogumelos que brilham entre as raízes
        for (int i = 0; i < 24; i++) {
            BlockPos pos = base.offset(random.nextInt(11) - 5, random.nextInt(3) - 1, random.nextInt(11) - 5);
            BlockState below = level.getBlockState(pos.below());
            if (level.getBlockState(pos).isAir() && random.nextInt(3) == 0
                    && (below.is(Blocks.GRASS_BLOCK) || below.is(AmazonBlocks.LOG.get()))) {
                setBlock(level, pos, AmazonBlocks.FUNGUS.get().defaultBlockState());
            }
        }
        return true;
    }

    // Bloco do tronco 2x2 na borda voltada para a direção
    private static BlockPos edge(BlockPos base, Direction direction) {
        return base.offset(direction.getStepX() > 0 ? 1 : 0, 0, direction.getStepZ() > 0 ? 1 : 0);
    }

    private void vines(WorldGenLevel level, RandomSource random, BlockPos center, int radius) {
        for (int i = 0; i < radius * 3; i++) {
            BlockPos pos = center.offset(random.nextInt(radius * 2 + 1) - radius, 0,
                    random.nextInt(radius * 2 + 1) - radius);
            if (!level.getBlockState(pos.above()).is(AmazonBlocks.LEAVES.get())) continue;
            int length = 2 + random.nextInt(5);
            for (int y = 0; y < length && level.getBlockState(pos.below(y)).isAir(); y++) {
                // Cipó preso pela face de cima: pende da folha
                setBlock(level, pos.below(y), Blocks.VINE.defaultBlockState().setValue(VineBlock.UP, y == 0)
                        .setValue(VineBlock.NORTH, y > 0));
            }
        }
    }

    private void log(WorldGenLevel level, BlockPos pos, Direction.Axis axis) {
        setBlock(level, pos, AmazonBlocks.LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }

    private void leaves(WorldGenLevel level, BlockPos center, int radius) {
        BlockState leaf = AmazonBlocks.LEAVES.get().defaultBlockState();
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
