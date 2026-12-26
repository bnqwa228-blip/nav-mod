package com.nav.client;

import com.nav.Nav;
import com.nav.NavBlocks;
import com.nav.client.NavParanoiaClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * Амбушер: редкий шёпот вблизи навь-структур (мшистый навий камень / капище).
 * Скан радиуса раз в 5 секунд, звук не чаще cooldown; чем выше паранойя,
 * тем чаще шепчет.
 */
public final class NavAmbienceClient {
    private static final int SCAN_INTERVAL = 100;
    private static final int SCAN_RADIUS = 16;

    private static int scanTimer = 0;
    private static int soundCooldown = 0;
    private static boolean nearNav = false;

    private NavAmbienceClient() {
    }

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.player == null || world.getRegistryKey() != World.OVERWORLD) {
            nearNav = false;
            return;
        }

        if (scanTimer-- <= 0) {
            scanTimer = SCAN_INTERVAL;
            nearNav = scanForNavBlocks(world, client.player.getBlockPos());
        }
        if (!nearNav) {
            return;
        }

        if (soundCooldown-- > 0) {
            return;
        }
        // Базовый интервал 300-700 тиков, при высокой паранойе — до 2x чаще.
        float paranoia = NavParanoiaClient.paranoia;
        Random random = client.player.getRandom();
        soundCooldown = 300 + random.nextInt(400) - (int) (paranoia * 200);
        if (random.nextFloat() < 0.6f) {
            // Шёпот со смещённой позицией — звук «не от игрока».
            double ox = (random.nextDouble() - 0.5) * 8.0;
            double oz = (random.nextDouble() - 0.5) * 8.0;
            client.world.playSound(client.player,
                    client.player.getBlockPos().add((int) ox, 1, (int) oz),
                    SoundEvents.ENTITY_VEX_AMBIENT, SoundCategory.AMBIENT, 0.25f, 0.4f + random.nextFloat() * 0.1f);
        } else {
            client.world.playSound(client.player, client.player.getBlockPos(),
                    SoundEvents.AMBIENT_CAVE.value(), SoundCategory.AMBIENT, 0.3f, 0.7f);
        }
    }

    private static boolean scanForNavBlocks(ClientWorld world, BlockPos center) {
        for (BlockPos pos : BlockPos.iterate(center.add(-SCAN_RADIUS, -8, -SCAN_RADIUS), center.add(SCAN_RADIUS, 8, SCAN_RADIUS))) {
            if (world.getBlockState(pos).isOf(NavBlocks.NAV_MOSSY_STONE)) {
                return true;
            }
        }
        return false;
    }
}
