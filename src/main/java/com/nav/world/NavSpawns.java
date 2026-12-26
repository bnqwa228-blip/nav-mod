package com.nav.world;

import com.nav.Nav;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.world.biome.SpawnSettings;

/**
 * Дефицит живности: урезаем естественный спавн пассивных животных
 * (корова/овца/свинья/курица) на ~50-70%, разведение становится ценным.
 * Веса: корова 8→1, овца 12→2, свинья 10→2, курица 10→2; группы 1-2.
 */
public final class NavSpawns {
    private NavSpawns() {
    }

    public static void init() {
        BiomeModifications.create(Nav.id("passive_spawn_nerf")).add(
                ModificationPhase.REPLACEMENTS,
                BiomeSelectors.foundInOverworld(),
                context -> {
                    BiomeModificationContext.SpawnSettingsContext spawns = context.getSpawnSettings();
                    nerf(spawns, EntityType.COW, 1);
                    nerf(spawns, EntityType.SHEEP, 2);
                    nerf(spawns, EntityType.PIG, 2);
                    nerf(spawns, EntityType.CHICKEN, 2);
                }
        );
    }

    private static void nerf(BiomeModificationContext.SpawnSettingsContext spawns, EntityType<?> type, int weight) {
        spawns.removeSpawnsOfEntityType(type);
        spawns.addSpawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(type, weight, 1, 2));
    }
}
