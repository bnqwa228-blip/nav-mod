package com.nav.world;

import com.nav.Nav;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.rule.TagMatchRuleTest;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.YOffset;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.placementmodifier.BiomePlacementModifier;
import net.minecraft.world.gen.placementmodifier.HeightRangePlacementModifier;
import net.minecraft.world.gen.placementmodifier.RarityFilterPlacementModifier;

import java.util.List;

/**
 * Дефицит металла: ванильные жилы железа/золота/алмаза убиты data-оверрайдами
 * (data/minecraft/worldgen/placed_feature/ore_iron*, ore_gold*, ore_diamond*.json → no_op),
 * вместо них здесь свои тонкие редкие жилы глубоко под землёй.
 * Уголь/медь/лазурит/красный камень/изумруд/камень не тронуты.
 */
public final class NavOres {
    // Редкость: одна попытка на N чанков. Жила маленькая, глубина ниже ванильной.
    private static final ThinOre IRON = new ThinOre("thin_iron", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 4, 150, -64, -8);
    private static final ThinOre GOLD = new ThinOre("thin_gold", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 3, 250, -64, -32);
    private static final ThinOre DIAMOND = new ThinOre("thin_diamond", Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 3, 400, -64, -40);

    private static final List<ThinOre> ORES = List.of(IRON, GOLD, DIAMOND);

    private NavOres() {
    }

    public static void init() {
        DynamicRegistrySetupCallback.EVENT.register(NavOres::registerWorldgen);
        for (ThinOre ore : ORES) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_ORES, ore.placedKey());
        }
    }

    private static void registerWorldgen(net.fabricmc.fabric.api.event.registry.DynamicRegistryView view) {
        view.getOptional(RegistryKeys.CONFIGURED_FEATURE).ifPresent(registry -> {
            for (ThinOre ore : ORES) {
                Registry.register(registry, ore.id, ore.configured());
            }
        });
        view.getOptional(RegistryKeys.PLACED_FEATURE).ifPresent(registry -> {
            for (ThinOre ore : ORES) {
                Registry.register(registry, ore.placedKey().getValue(), ore.placed());
            }
        });
    }

    private static final class ThinOre {
        private final Identifier id;
        private final Block ore;
        private final Block deepslateOre;
        private final int size;
        private final int rarity;
        private final int minY;
        private final int maxY;

        ThinOre(String path, Block ore, Block deepslateOre, int size, int rarity, int minY, int maxY) {
            this.id = Nav.id(path);
            this.ore = ore;
            this.deepslateOre = deepslateOre;
            this.size = size;
            this.rarity = rarity;
            this.minY = minY;
            this.maxY = maxY;
        }

        RegistryKey<PlacedFeature> placedKey() {
            return RegistryKey.of(RegistryKeys.PLACED_FEATURE, id);
        }

        ConfiguredFeature<OreFeatureConfig, Feature<OreFeatureConfig>> configured() {
            OreFeatureConfig config = new OreFeatureConfig(List.of(
                    OreFeatureConfig.createTarget(new TagMatchRuleTest(BlockTags.STONE_ORE_REPLACEABLES), ore.getDefaultState()),
                    OreFeatureConfig.createTarget(new TagMatchRuleTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), deepslateOre.getDefaultState())
            ), size);
            return new ConfiguredFeature<>(Feature.ORE, config);
        }

        PlacedFeature placed() {
            return new PlacedFeature(
                    RegistryEntry.of(configured()),
                    List.of(
                            RarityFilterPlacementModifier.of(rarity),
                            HeightRangePlacementModifier.uniform(YOffset.fixed(minY), YOffset.fixed(maxY)),
                            BiomePlacementModifier.of()
                    )
            );
        }
    }
}
