package com.nav.client;

import com.nav.Nav;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.random.Random;

public class NavParanoiaClient {
    public static float paranoia = 0.0f;
    private static int soundCooldown = 0;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Nav.id("paranoia"), (client, handler, buf, responseSender) -> {
            float value = buf.readFloat();
            client.execute(() -> {
                paranoia = value;
            });
        });
    }

    public static void tick(ClientPlayerEntity player) {
        if (soundCooldown > 0) soundCooldown--;

        if (paranoia > 0.5f && soundCooldown <= 0) {
            Random random = player.getRandom();
            net.minecraft.sound.SoundEvent sound = random.nextBoolean()
                    ? SoundEvents.AMBIENT_CAVE.value()
                    : SoundEvents.ENTITY_SPIDER_AMBIENT;
            player.playSound(sound, 0.4f, 0.8f + random.nextFloat() * 0.3f);
            soundCooldown = 600;
        }

        if (paranoia > 0.85f) {
            Random random = player.getRandom();
            for (int i = 0; i < 5; i++) {
                player.getWorld().addParticle(
                    random.nextBoolean() ? ParticleTypes.ASH : ParticleTypes.WHITE_ASH,
                    player.getX() + (random.nextDouble() - 0.5) * 4,
                    player.getY() + random.nextDouble() * 3,
                    player.getZ() + (random.nextDouble() - 0.5) * 4,
                    0, 0, 0
                );
            }
        }
    }
}