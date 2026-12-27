package com.nav.mixin;

import com.mojang.datafixers.util.Pair;
import com.nav.NavConfig;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Распределение биомов (nav.newTerrain): после построения multi-noise таблицы
 * пресета overworld заменяем яркие биомы на gloomy. Работает и для пресета из
 * JSON ({"preset":"minecraft:overworld"}), т.к. конструктор строит entries из
 * Preset.biomeSourceFunction. Nether не затрагивается (его биомов нет в таблице).
 */
@Mixin(MultiNoiseBiomeSourceParameterList.class)
public class MultiNoiseBiomeSourceParameterListMixin {
    @Shadow
    @Final
    @Mutable
    private MultiNoiseUtil.Entries<RegistryEntry<Biome>> entries;

    private static final Map<String, String> REMAP = Map.ofEntries(
            Map.entry("jungle", "dark_forest"),
            Map.entry("sparse_jungle", "dark_forest"),
            Map.entry("bamboo_jungle", "swamp"),
            Map.entry("savanna", "swamp"),
            Map.entry("savanna_plateau", "dark_forest"),
            Map.entry("windswept_savanna", "taiga"),
            Map.entry("desert", "taiga"),
            Map.entry("badlands", "taiga"),
            Map.entry("eroded_badlands", "taiga"),
            Map.entry("wooded_badlands", "dark_forest"),
            Map.entry("flower_forest", "dark_forest"),
            Map.entry("sunflower_plains", "plains"),
            Map.entry("cherry_grove", "dark_forest"),
            Map.entry("meadow", "plains")
    );

    @Inject(method = "<init>", at = @At("RETURN"))
    private void nav$remapBiomes(MultiNoiseBiomeSourceParameterList.Preset preset,
                                 RegistryEntryLookup<Biome> lookup, CallbackInfo ci) {
        if (!NavConfig.newTerrain() || this.entries == null) {
            return;
        }
        List<Pair<MultiNoiseUtil.NoiseHypercube, RegistryEntry<Biome>>> old = this.entries.getEntries();
        List<Pair<MultiNoiseUtil.NoiseHypercube, RegistryEntry<Biome>>> remapped = new ArrayList<>(old.size());
        boolean changed = false;
        for (Pair<MultiNoiseUtil.NoiseHypercube, RegistryEntry<Biome>> pair : old) {
            RegistryKey<Biome> key = pair.getSecond().getKey().orElse(null);
            if (key != null && "minecraft".equals(key.getValue().getNamespace())) {
                String replacement = REMAP.get(key.getValue().getPath());
                if (replacement != null) {
                    remapped.add(Pair.of(pair.getFirst(),
                            lookup.getOrThrow(RegistryKey.of(RegistryKeys.BIOME, new Identifier("minecraft", replacement)))));
                    changed = true;
                    continue;
                }
            }
            remapped.add(pair);
        }
        if (changed) {
            this.entries = new MultiNoiseUtil.Entries<>(remapped);
        }
    }
}
