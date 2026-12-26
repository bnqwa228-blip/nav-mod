package com.nav.client;

import net.fabricmc.api.ClientModInitializer;

import com.nav.NavEntities;
import com.nav.entity.NavSpiritEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class NavClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		NavRotTooltip.init();
		NavParanoiaClient.init();
		EntityRendererRegistry.register(NavEntities.NAV_SPIRIT, NavSpiritRenderer::new);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			NavAmbienceClient.tick(client);
		if (client.player != null) {
				NavParanoiaClient.tick(client.player);

				// Ambient particles
				if (client.player.getRandom().nextFloat() < 0.02f) {
					net.minecraft.util.math.random.Random random = client.player.getRandom();
					client.player.getWorld().addParticle(
						net.minecraft.particle.ParticleTypes.ASH,
						client.player.getX() + (random.nextDouble() - 0.5) * 16,
						client.player.getY() + random.nextDouble() * 8,
						client.player.getZ() + (random.nextDouble() - 0.5) * 16,
						0, 0, 0
					);
				}
			}
		});
	}
}