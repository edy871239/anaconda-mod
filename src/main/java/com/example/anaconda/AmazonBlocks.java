package com.example.anaconda;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocos e plantas da Amazônia. */
public class AmazonBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AnacondaMod.MODID);

    private static final TreeGrower SAMAUMA_GROWER = new TreeGrower("anaconda:samauma", Optional.empty(),
            Optional.of(ResourceKey.<ConfiguredFeature<?, ?>>create(Registries.CONFIGURED_FEATURE,
                    Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "giant_tree"))),
            Optional.empty());

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("samauma_log",
            RotatedPillarBlock::new, p -> p.strength(2.0F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> LEAVES = BLOCKS.registerBlock("samauma_leaves",
            Block::new, p -> p.strength(0.2F).sound(SoundType.GRASS).noOcclusion());
    public static final DeferredBlock<Sapling> SAPLING = BLOCKS.registerBlock("samauma_sapling",
            Sapling::new, p -> p.noCollision().randomTicks().instabreak().sound(SoundType.GRASS).noOcclusion());
    public static final DeferredBlock<Block> FUNGUS = BLOCKS.registerBlock("fungo_luminoso",
            Block::new, p -> p.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion()
                    .lightLevel(state -> 9));

    public static final DeferredBlock<CarpetBlock> BLOOD = BLOCKS.registerBlock("sangue",
            CarpetBlock::new, p -> p.noCollision().instabreak().sound(SoundType.SLIME_BLOCK).noOcclusion());

    public static class Sapling extends SaplingBlock {
        public Sapling(BlockBehaviour.Properties properties) {
            super(SAMAUMA_GROWER, properties);
        }
    }

    public static void register(IEventBus modBus) {
        for (DeferredBlock<?> block : new DeferredBlock<?>[] {LOG, LEAVES, SAPLING, FUNGUS, BLOOD}) {
            AnacondaMod.ITEMS.registerSimpleBlockItem(block);
        }
        BLOCKS.register(modBus);
        modBus.addListener(AmazonBlocks::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(LOG.get());
            event.accept(LEAVES.get());
            event.accept(SAPLING.get());
            event.accept(FUNGUS.get());
            event.accept(BLOOD.get());
        }
    }
}
