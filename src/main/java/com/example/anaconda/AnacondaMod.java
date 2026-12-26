package com.example.anaconda;

import com.example.anaconda.story.CameraItem;
import com.example.anaconda.story.LocatorItem;
import com.example.anaconda.story.ReactorItem;
import com.example.anaconda.story.Story;
import com.example.anaconda.story.ChooseTargetPayload;
import com.example.anaconda.story.FluteItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import terrablender.api.Regions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AnacondaMod.MODID)
public class AnacondaMod {
    public static final String MODID = "anaconda";

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AnacondaEntity>> ANACONDA =
            ENTITIES.registerEntityType("anaconda", AnacondaEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(1.4F, 0.9F).eyeHeight(0.7F).clientTrackingRange(10));

    public static final DeferredItem<SpawnEggItem> SPAWN_EGG =
            ITEMS.registerItem("anaconda_spawn_egg", SpawnEggItem::new,
                    properties -> properties.spawnEgg(ANACONDA.get()));

    public static final DeferredItem<CameraItem> CAMERA =
            ITEMS.registerItem("camera", CameraItem::new, properties -> properties.stacksTo(1));
    public static final DeferredItem<ReactorItem> REACTOR =
            ITEMS.registerItem("reator", ReactorItem::new, properties -> properties.stacksTo(1));
    public static final DeferredItem<LocatorItem> LOCATOR =
            ITEMS.registerItem("localizador", LocatorItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<FluteItem> FLUTE =
            ITEMS.registerItem("flauta", FluteItem::new, properties -> properties.stacksTo(1));

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final Supplier<SoundEvent> FLUTE_SOUND = SOUNDS.register("flauta",
            () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MODID, "flauta")));

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);

    static {
        FEATURES.register("giant_tree", GiantTreeFeature::new);
        FEATURES.register("acampamento", CampFeature::new);
        FEATURES.register("vila_atacada", VillageFeature::new);
    }

    public AnacondaMod(IEventBus modBus) {
        FEATURES.register(modBus);
        AmazonBlocks.register(modBus);
        Story.ATTACHMENTS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(this::addPayloads);
        modBus.addListener(this::addSpawnRules);
        modBus.addListener(this::setup);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(this::addAttributes);
        modBus.addListener(this::addToCreativeTab);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> Regions.register(new AmazoniaRegion()));
    }

    private void addSpawnRules(RegisterSpawnPlacementsEvent event) {
        event.register(ANACONDA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private void addPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ChooseTargetPayload.TYPE, ChooseTargetPayload.CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) LocatorItem.locate(player, payload.target());
                });
    }

    private void addAttributes(EntityAttributeCreationEvent event) {
        event.put(ANACONDA.get(), AnacondaEntity.createAttributes().build());
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SPAWN_EGG);
        }
    }
}
