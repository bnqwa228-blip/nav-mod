package com.nav.world;

import com.nav.Nav;
import com.nav.NavConfig;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;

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

        // Грибы/мох в gloom-биомах (swamp/dark_forest/taiga) уже есть в ванили;
        // дублировать их через addFeature нельзя — ловит Feature order cycle.
    }
}
