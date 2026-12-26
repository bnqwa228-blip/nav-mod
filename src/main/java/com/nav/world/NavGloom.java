package com.nav.world;

import com.nav.Nav;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;

import java.util.List;

/**
 * "Визуальная мгла": тусклые цвета биомов и удаление ванильных ярких цветов.
 */
public final class NavGloom {
    private static final List<Identifier> VANILLA_FLOWERS = List.of(
            new Identifier("minecraft", "flower_meadow"),
            new Identifier("minecraft", "flower_default"),
            new Identifier("minecraft", "flower_cherry"),
            new Identifier("minecraft", "flower_plain"),
            new Identifier("minecraft", "flower_warm"),
            new Identifier("minecraft", "patch_sunflower"),
            new Identifier("minecraft", "forest_flowers"),
            new Identifier("minecraft", "flower_flower_forest"),
            new Identifier("minecraft", "flower_plains"),
            new Identifier("minecraft", "flower_swamp"),
            new Identifier("minecraft", "flower_forest_flowers")
    );

    private NavGloom() {
    }

    public static void init() {
        BiomeModifications.create(Nav.id("gloom_colors")).add(
                ModificationPhase.ADDITIONS,
                BiomeSelectors.foundInOverworld(),
                context -> {
                    BiomeModificationContext.EffectsContext effects = context.getEffects();
                    effects.setSkyColor(0x1a1d21);
                    effects.setFogColor(0x2a2d2e);
                    effects.setWaterColor(0x182022);
                    effects.setWaterFogColor(0x121a1c);
                    effects.setGrassColor(0x4a5248);
                    effects.setFoliageColor(0x3f4a3a);
                }
        );

        BiomeModifications.create(Nav.id("gloom_remove_flowers")).add(
                ModificationPhase.REMOVALS,
                BiomeSelectors.foundInOverworld(),
                context -> {
                    for (Identifier id : VANILLA_FLOWERS) {
                        RegistryKey<PlacedFeature> key = RegistryKey.of(RegistryKeys.PLACED_FEATURE, id);
                        context.getGenerationSettings().removeFeature(GenerationStep.Feature.VEGETAL_DECORATION, key);
                    }
                }
        );
    }
}
