package com.nav.world;

import com.nav.Nav;
import com.nav.NavEntities;
import com.nav.world.feature.KurganFeature;
import com.nav.world.feature.PohostFeature;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.placementmodifier.BiomePlacementModifier;
import net.minecraft.world.gen.placementmodifier.HeightmapPlacementModifier;
import net.minecraft.world.gen.placementmodifier.RarityFilterPlacementModifier;
import net.minecraft.world.gen.placementmodifier.SquarePlacementModifier;

import java.util.List;

/**
 * В 1.20.1 configured/placed features живут в динамических реестрах, поэтому
 * регистрируем их через Fabric API DynamicRegistrySetupCallback (в момент загрузки
 * реестров мира), а в биомы добавляем через BiomeModifications.
 */
public final class NavFeatures {
    public static final KurganFeature KURGAN_FEATURE = new KurganFeature(DefaultFeatureConfig.CODEC);
    public static final PohostFeature POHOST_FEATURE = new PohostFeature(DefaultFeatureConfig.CODEC);

    private static final RegistryKey<PlacedFeature> KURGAN_PLACED = RegistryKey.of(RegistryKeys.PLACED_FEATURE, Nav.id("kurgan"));
    private static final RegistryKey<PlacedFeature> POHOST_PLACED = RegistryKey.of(RegistryKeys.PLACED_FEATURE, Nav.id("pohost"));

    // Умеренные биомы: явный белый список (без джунглей, пустынь и океанов).
    private static final java.util.Set<String> TEMPERATE_BIOMES = java.util.Set.of(
            "plains", "forest", "dark_forest", "taiga", "swamp",
            "snowy_plains", "snowy_taiga", "snowy_slopes", "snowy_beach"
    );

    private static final java.util.function.Predicate<BiomeSelectionContext> TEMPERATE =
            BiomeSelectors.foundInOverworld().and(context ->
                    TEMPERATE_BIOMES.contains(context.getBiomeKey().getValue().getPath()));

    private NavFeatures() {
    }

    public static void init() {
        DynamicRegistrySetupCallback.EVENT.register(NavFeatures::registerWorldgen);
        // Курган после VEGETAL_DECORATION (TOP_LAYER_MODIFICATION), чтобы очистка деревьев в KurganFeature сработала после генерации деревьев.
        BiomeModifications.addFeature(TEMPERATE, GenerationStep.Feature.TOP_LAYER_MODIFICATION, KURGAN_PLACED);
        BiomeModifications.addFeature(TEMPERATE, GenerationStep.Feature.SURFACE_STRUCTURES, POHOST_PLACED);
        // Навь-духи: редкий ночной монстр в тех же биомах (MONSTER = спавн только в темноте).
        BiomeModifications.addSpawn(TEMPERATE, SpawnGroup.MONSTER, NavEntities.NAV_SPIRIT, 8, 1, 2);
    }

    private static void registerWorldgen(net.fabricmc.fabric.api.event.registry.DynamicRegistryView view) {
        ConfiguredFeature<?, ?> kurganConfigured = new ConfiguredFeature<>(KURGAN_FEATURE, DefaultFeatureConfig.INSTANCE);
        view.getOptional(RegistryKeys.CONFIGURED_FEATURE).ifPresent(registry ->
                Registry.register(registry, KURGAN_PLACED.getValue(), kurganConfigured));
        view.getOptional(RegistryKeys.PLACED_FEATURE).ifPresent(registry ->
                Registry.register(registry, KURGAN_PLACED.getValue(), new PlacedFeature(
                        RegistryEntry.of(kurganConfigured),
                        List.of(
                                // 100 — чуть реже после обратной связи: 80 было слишком часто.
                                RarityFilterPlacementModifier.of(100),
                                SquarePlacementModifier.of(),
                                HeightmapPlacementModifier.of(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES),
                                BiomePlacementModifier.of()
                        )
                )));

        ConfiguredFeature<?, ?> pohostConfigured = new ConfiguredFeature<>(POHOST_FEATURE, DefaultFeatureConfig.INSTANCE);
        view.getOptional(RegistryKeys.CONFIGURED_FEATURE).ifPresent(registry ->
                Registry.register(registry, POHOST_PLACED.getValue(), pohostConfigured));
        view.getOptional(RegistryKeys.PLACED_FEATURE).ifPresent(registry ->
                Registry.register(registry, POHOST_PLACED.getValue(), new PlacedFeature(
                        RegistryEntry.of(pohostConfigured),
                        List.of(
                                RarityFilterPlacementModifier.of(200),
                                SquarePlacementModifier.of(),
                                HeightmapPlacementModifier.of(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES),
                                BiomePlacementModifier.of()
                        )
                )));
    }
}
