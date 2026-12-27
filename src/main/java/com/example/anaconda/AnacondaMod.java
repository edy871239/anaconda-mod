package com.example.anaconda;

import com.example.anaconda.story.Story;
import com.example.anaconda.story.StoryEvents;
import com.mojang.datafixers.util.Pair;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;

@Mod(AnacondaMod.MODID)
public class AnacondaMod {
    public static final String MODID = "anaconda";

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);

    /* ---------- Entities ---------- */
    public static final DeferredHolder<EntityType<?>, EntityType<AnacondaEntity>> ANACONDA =
            ENTITIES.registerEntityType("anaconda", AnacondaEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.4F, 0.9F).eyeHeight(0.7F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<Mobs.CapybaraEntity>> CAPIVARA =
            ENTITIES.registerEntityType("capivara", Mobs.CapybaraEntity::new, MobCategory.CREATURE,
                    b -> b.sized(0.8F, 0.9F).clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<Mobs.HelicopterEntity>> HELICOPTER =
            ENTITIES.registerEntityType("helicoptero", Mobs.HelicopterEntity::new, MobCategory.MISC,
                    b -> b.sized(1.6F, 0.6F).clientTrackingRange(12).updateInterval(1));

    /* ---------- Items ---------- */
    public static final DeferredItem<SpawnEggItem> SPAWN_EGG = ITEMS.registerItem("anaconda_spawn_egg", SpawnEggItem::new,
            p -> p.spawnEgg(ANACONDA.get()));
    public static final DeferredItem<SpawnEggItem> CAPYBARA_EGG = ITEMS.registerItem("capivara_spawn_egg", SpawnEggItem::new,
            p -> p.spawnEgg(CAPIVARA.get()));
    public static final DeferredItem<Item> MEAT = ITEMS.registerItem("carne_de_capivara", Item::new,
            p -> p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Story.CameraItem> CAMERA = ITEMS.registerItem("camera", Story.CameraItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Story.ReactorItem> REACTOR = ITEMS.registerItem("reator", Story.ReactorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Story.LocatorItem> LOCATOR = ITEMS.registerItem("localizador", Story.LocatorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Story.FluteItem> FLUTE = ITEMS.registerItem("flauta", Story.FluteItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Story.FlareItem> FLARE = ITEMS.registerItem("sinalizador", Story.FlareItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Story.MedallionItem> MEDALLION = ITEMS.registerItem("medalhao_da_central", Story.MedallionItem::new, p -> p.stacksTo(1));

    /* ---------- Sounds ---------- */
    public static final Supplier<SoundEvent> FLUTE_SOUND = sound("flauta");
    public static final Supplier<SoundEvent> MUSIC_SOUND = sound("musica");
    public static final Supplier<SoundEvent> HEART_SOUND = sound("coracao");
    public static final Supplier<SoundEvent> HISS_SOUND = sound("sibilo");
    public static final Supplier<SoundEvent> SWALLOW_SOUND = sound("engolir");
    public static final Supplier<SoundEvent> HELICOPTER_SOUND = sound("helicoptero");

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MODID, name)));
    }

    /* ---------- Blocks ---------- */
    private static final TreeGrower SAMAUMA_GROWER = new TreeGrower("anaconda:samauma", Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(MODID, "giant_tree"))),
            Optional.empty());

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("samauma_log", RotatedPillarBlock::new,
            p -> p.strength(2.0F).sound(SoundType.WOOD));
    // LeavesBlock (e não Block + noOcclusion): o face culling correto e a passagem de luz
    // eliminam o overdraw massivo nas copas radius 7 (principal causa de lag de cliente).
    public static final DeferredBlock<LeavesBlock> LEAVES = BLOCKS.registerBlock("samauma_leaves", LeavesBlock::new,
            p -> BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LEAVES));
    public static final DeferredBlock<SaplingBlock> SAPLING = BLOCKS.registerBlock("samauma_sapling", props -> new SaplingBlock(SAMAUMA_GROWER, props),
            p -> p.noCollision().randomTicks().instabreak().sound(SoundType.GRASS).noOcclusion());
    public static final DeferredBlock<Block> FUNGUS = BLOCKS.registerBlock("fungo_luminoso", Block::new,
            p -> p.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion().lightLevel(s -> 9));
    public static final DeferredBlock<CarpetBlock> BLOOD = BLOCKS.registerBlock("sangue", CarpetBlock::new,
            p -> p.noCollision().instabreak().sound(SoundType.SLIME_BLOCK).noOcclusion());

    /* ---------- Worldgen ---------- */
    public static final ResourceKey<Biome> AMAZONIA = ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(MODID, "amazonia"));

    static {
        FEATURES.register("giant_tree", GiantTreeFeature::new);
        FEATURES.register("acampamento", CampFeature::new);
        FEATURES.register("vila_atacada", VillageFeature::new);
    }

    public AnacondaMod(IEventBus modBus) {
        FEATURES.register(modBus);
        // block items (antes de registrar ITEMS, como no original)
        for (DeferredBlock<?> block : new DeferredBlock<?>[]{LOG, LEAVES, SAPLING, FUNGUS, BLOOD}) {
            ITEMS.registerSimpleBlockItem(block);
        }
        BLOCKS.register(modBus);
        SOUNDS.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        Story.ATTACHMENTS.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onAttributes);
        modBus.addListener(this::onSpawns);
        modBus.addListener(this::onPayloads);
        modBus.addListener(this::onCreativeTabs);
        NeoForge.EVENT_BUS.addListener(StoryEvents::onLogin);
        NeoForge.EVENT_BUS.addListener(StoryEvents::onLogout);
        NeoForge.EVENT_BUS.addListener(StoryEvents::onTick);
        NeoForge.EVENT_BUS.addListener(StoryEvents.Cutscenes::onDeath);
        NeoForge.EVENT_BUS.addListener(StoryEvents.Cutscenes::onLogout);
        NeoForge.EVENT_BUS.addListener(StoryEvents.Cutscenes::onTick);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> Regions.register(new Region(Identifier.fromNamespaceAndPath(MODID, "amazonia"), RegionType.OVERWORLD, 3) {
            @Override
            public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
                addModifiedVanillaOverworldBiomes(mapper, b -> b.replaceBiome(Biomes.JUNGLE, AMAZONIA));
            }
        }));
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ANACONDA.get(), AnacondaEntity.createAttributes().build());
        event.put(CAPIVARA.get(), Mobs.CapybaraEntity.createAttributes().build());
        event.put(HELICOPTER.get(), Mobs.HelicopterEntity.createAttributes().build());
    }

    private void onSpawns(RegisterSpawnPlacementsEvent event) {
        event.register(ANACONDA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CAPIVARA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private void onPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Story.ChooseTargetPayload.TYPE, Story.ChooseTargetPayload.CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) Story.locate(player, payload.target());
                });
        event.registrar("1").playToClient(Story.TargetPayload.TYPE, Story.TargetPayload.CODEC);
    }

    private void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SPAWN_EGG);
            event.accept(CAPYBARA_EGG);
            event.accept(MEAT);
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(LOG.get());
            event.accept(LEAVES.get());
            event.accept(SAPLING.get());
            event.accept(FUNGUS.get());
            event.accept(BLOOD.get());
        }
    }

    /* ---------- Features (kept small, same behavior) ---------- */
    public static class GiantTreeFeature extends Feature<NoneFeatureConfiguration> {
        public GiantTreeFeature() { super(NoneFeatureConfiguration.CODEC); }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource random = ctx.random();
            BlockPos base = ctx.origin();
            BlockState ground = level.getBlockState(base.below());
            if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT) && !ground.is(Blocks.PODZOL) && !ground.is(Blocks.COARSE_DIRT)) return false;
            int height = 17 + random.nextInt(6);
            BlockState logY = LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            for (int y = -2; y < height; y++) {
                for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) level.setBlock(base.offset(x, y, z), logY, 18);
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos edge = base.offset(dir.getStepX() > 0 ? 1 : 0, 0, dir.getStepZ() > 0 ? 1 : 0).relative(dir.getClockWise(), random.nextInt(2) == 0 ? 0 : -1);
                int tall = 4 + random.nextInt(3);
                for (int i = 1; tall > 0; i++, tall -= 1 + random.nextInt(2)) {
                    for (int y = -2; y < tall; y++) level.setBlock(edge.relative(dir, i).above(y), logY, 18);
                }
            }
            int start = 8 + random.nextInt(2);
            int turn = 0;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                Direction side = dir.getClockWise();
                BlockPos from = base.offset(dir.getStepX() > 0 ? 1 : 0, 0, dir.getStepZ() > 0 ? 1 : 0).above(start + (turn++ % 2) * 4);
                int length = 6 + random.nextInt(3);
                BlockState logSide = LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.getAxis());
                for (int i = 1; i <= length; i++) {
                    int rise = i > length / 2 ? 1 : 0;
                    for (int w = -1; w <= 1; w++) level.setBlock(from.relative(dir, i).relative(side, w).above(rise), logSide, 18);
                }
                BlockPos tip = from.relative(dir, length + 1).above(1);
                leaves(level, tip, 3); leaves(level, tip.above(), 18); vines(level, random, tip.below(), 3);
            }
            leaves(level, base.above(height - 1), 6);
            leaves(level, base.above(height), 7);
            leaves(level, base.above(height + 1), 5);
            leaves(level, base.above(height + 2), 18);
            vines(level, random, base.above(height - 2), 6);
            BlockState fungus = FUNGUS.get().defaultBlockState();
            for (int i = 0; i < 24; i++) {
                BlockPos pos = base.offset(random.nextInt(11) - 5, random.nextInt(3) - 1, random.nextInt(11) - 5);
                BlockState below = level.getBlockState(pos.below());
                if (level.getBlockState(pos).isAir() && random.nextInt(3) == 0 && (below.is(Blocks.GRASS_BLOCK) || below.is(LOG.get()))) {
                    level.setBlock(pos, fungus, 18);
                }
            }
            return true;
        }

        private static void leaves(WorldGenLevel level, BlockPos center, int radius) {
            BlockState leaf = LEAVES.get().defaultBlockState();
            int r2 = radius * radius;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= r2) {
                    BlockPos pos = center.offset(x, 0, z);
                    if (level.getBlockState(pos).isAir()) level.setBlock(pos, leaf, 18);
                }
            }
        }

        private static void vines(WorldGenLevel level, RandomSource random, BlockPos center, int radius) {
            for (int i = 0; i < radius * 3; i++) {
                BlockPos pos = center.offset(random.nextInt(radius * 2 + 1) - radius, 0, random.nextInt(radius * 2 + 1) - radius);
                if (!level.getBlockState(pos.above()).is(LEAVES.get())) continue;
                int len = 2 + random.nextInt(5);
                for (int y = 0; y < len && level.getBlockState(pos.below(y)).isAir(); y++) {
                    level.setBlock(pos.below(y), Blocks.VINE.defaultBlockState().setValue(VineBlock.UP, y == 0).setValue(VineBlock.NORTH, y > 0), 18);
                }
            }
        }
    }

    public static class CampFeature extends Feature<NoneFeatureConfiguration> {
        public CampFeature() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            BlockPos floor = ctx.origin().below();
            if (!ctx.level().getFluidState(floor).isEmpty()) return false;
            Ruins.camp(ctx.level(), floor, ctx.random());
            return true;
        }
    }

    public static class VillageFeature extends Feature<NoneFeatureConfiguration> {
        public VillageFeature() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            Ruins.village(ctx.level(), ctx.origin().below(), ctx.random());
            return true;
        }
    }
}
