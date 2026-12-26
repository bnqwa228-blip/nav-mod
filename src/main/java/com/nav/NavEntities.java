package com.nav;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.Heightmap;

import com.nav.entity.NavSpiritEntity;

public final class NavEntities {
    public static final EntityType<NavSpiritEntity> NAV_SPIRIT = register("nav_spirit",
            EntityType.Builder.create(NavSpiritEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.6f, 1.95f));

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
