package com.nav;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.Heightmap;

import com.nav.entity.NavSpiritEntity;

public final class NavEntities {
    public static final EntityType<NavSpiritEntity> NAV_SPIRIT = register("nav_spirit",
            EntityType.Builder.create(NavSpiritEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.6f, 1.95f));

    public static final SpawnEggItem NAV_SPIRIT_EGG = Registry.register(Registries.ITEM, Nav.id("nav_spirit_spawn_egg"),
            new SpawnEggItem(NAV_SPIRIT, 0x9aa0a6, 0x3a4147, new Item.Settings()));

    private static <T extends net.minecraft.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, Nav.id(name), builder.build(name));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(NAV_SPIRIT, NavSpiritEntity.createAttributes());
        SpawnRestriction.register(NAV_SPIRIT, SpawnRestriction.Location.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canMobSpawn);
    }

    private NavEntities() {
    }
}
