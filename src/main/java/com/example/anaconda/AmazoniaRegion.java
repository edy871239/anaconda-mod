package com.example.anaconda;

import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;

/** Em algumas regiões do mundo, a selva vira Amazônia. */
public class AmazoniaRegion extends Region {
    public static final ResourceKey<Biome> AMAZONIA = ResourceKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "amazonia"));

    public AmazoniaRegion() {
        super(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "amazonia"), RegionType.OVERWORLD, 3);
    }

    @Override
    public void addBiomes(Registry<Biome> registry,
                          Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        addModifiedVanillaOverworldBiomes(mapper, builder -> builder.replaceBiome(Biomes.JUNGLE, AMAZONIA));
    }
}
