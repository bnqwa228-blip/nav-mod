package com.nav.client;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;

public final class NavGloomClient {
    private NavGloomClient() {
    }

    public static boolean isActive(ClientWorld world) {
        return world != null && world.getRegistryKey() == World.OVERWORLD;
    }
}
