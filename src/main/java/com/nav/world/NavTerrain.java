package com.nav.world;

import com.nav.Nav;
import com.nav.NavConfig;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;

/**
 * Тумблер nav.newTerrain (default on):
 *  - встроенный датапак nav:new_terrain (resourcepacks/nav_new_terrain) с
 *    переопределением overworld noise_settings + density functions offset/factor/jaggedness:
 *    плоские туманные низины, мелкие озёра/болота, редкие изолированные высокие холмы;
 *    surface rules: пепел(гравий)/грубая земля/подзол/мох пятнами в умеренных биомах;
 *  - ремап биомов (MultiNoiseBiomeSourceParameterListMixin): яркие биомы
 *    (jungle/savanna/desert/badlands/bamboo/cherry/meadow/flower_forest/sunflower_plains)
 *    заменяются на gloomy (dark_forest/swamp/taiga/plains);
 *  - грибные поляны (ванильные фичи) в умеренные биомы; базовая растительность не вырезается.
 * off -> ванильный рельеф и биомы (датапак регистрируется как NORMAL -> выключен).
 */
public final class NavTerrain {
    private NavTerrain() {
    }

    public static void init() {
        ResourcePackActivationType activation = NavConfig.newTerrain()
                ? ResourcePackActivationType.DEFAULT_ENABLED
                : ResourcePackActivationType.NORMAL;
        FabricLoader.getInstance().getModContainer(Nav.MOD_ID).ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(Nav.id("new_terrain"), container,
                        Text.translatable("pack.nav.new_terrain"), activation));

        if (NavConfig.newTerrain()) {
            // Мох/грибы: ванильные грибные поляны в умеренных биомах (плотность базы сохраняется).
            for (String id : new String[]{"brown_mushroom_normal", "red_mushroom_normal"}) {
                BiomeModifications.addFeature(NavFeatures.TEMPERATE, GenerationStep.Feature.VEGETAL_DECORATION,
                        RegistryKey.of(RegistryKeys.PLACED_FEATURE, new Identifier("minecraft", id)));
            }
        }
    }
}
