package com.example.anaconda;

import com.example.anaconda.story.CameraItem;
import com.example.anaconda.story.LocatorItem;
import com.example.anaconda.story.MedallionItem;
import com.example.anaconda.story.TargetPayload;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import com.example.anaconda.story.ReactorItem;
import com.example.anaconda.story.Story;
import com.example.anaconda.story.ChooseTargetPayload;
import com.example.anaconda.story.FluteItem;
import com.example.anaconda.story.FlareItem;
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

    public static final DeferredHolder<EntityType<?>, EntityType<CapybaraEntity>> CAPIVARA =
            ENTITIES.registerEntityType("capivara", CapybaraEntity::new, MobCategory.CREATURE,
                    builder -> builder.sized(0.8F, 0.9F).clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<HelicopterEntity>> HELICOPTER =
            ENTITIES.registerEntityType("helicoptero", HelicopterEntity::new, MobCategory.MISC,
                    builder -> builder.sized(1.6F, 0.6F).clientTrackingRange(12).updateInterval(1));
    public static final DeferredItem<FlareItem> FLARE =
            ITEMS.registerItem("sinalizador", FlareItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<SpawnEggItem> CAPYBARA_EGG =
            ITEMS.registerItem("capivara_spawn_egg", SpawnEggItem::new,
                    properties -> properties.spawnEgg(CAPIVARA.get()));
    public static final DeferredItem<Item> MEAT = ITEMS.registerItem("carne_de_capivara", Item::new,
            properties -> properties.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<MedallionItem> MEDALLION =
            ITEMS.registerItem("medalhao_da_central", MedallionItem::new, properties -> properties.stacksTo(1));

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

    public static final Supplier<SoundEvent> MUSIC_SOUND = sound("musica");
    public static final Supplier<SoundEvent> HEART_SOUND = sound("coracao");
    public static final Supplier<SoundEvent> HISS_SOUND = sound("sibilo");
    public static final Supplier<SoundEvent> SWALLOW_SOUND = sound("engolir");
    public static final Supplier<SoundEvent> HELICOPTER_SOUND = sound("helicoptero");

    public static final Supplier<SoundEvent> AMBIENT_TERROR = sound("terror_ambiente");
    public static final Supplier<SoundEvent> CHASE_TERROR = sound("terror_caca");

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MODID, name)));
    }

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
        event.register(CAPIVARA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private void addPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ChooseTargetPayload.TYPE, ChooseTargetPayload.CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) LocatorItem.locate(player, payload.target());
                });
        event.registrar("1").playToClient(TargetPayload.TYPE, TargetPayload.CODEC);
    }

    private void addAttributes(EntityAttributeCreationEvent event) {
        event.put(ANACONDA.get(), AnacondaEntity.createAttributes().build());
        event.put(CAPIVARA.get(), CapybaraEntity.createAttributes().build());
        event.put(HELICOPTER.get(), HelicopterEntity.createAttributes().build());
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SPAWN_EGG);
            event.accept(CAPYBARA_EGG);
            event.accept(MEAT);
        }
    }
}
