package com.nav.client;

import com.nav.NavState;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Подпись гнили в тултипе: стадия считается той же логикой, что и в NavState
 * (rotStage по nav_born), логика гнили не меняется.
 */
public final class NavRotTooltip {
	private NavRotTooltip() {
	}

	public static void init() {
		ItemTooltipCallback.EVENT.register(NavRotTooltip::append);
	}

	private static void append(ItemStack stack, net.minecraft.client.item.TooltipContext context, List<Text> lines) {
		if (!NavState.isRottable(stack)) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		int stage = NavState.rotStage(stack, client.world.getTimeOfDay());
		switch (stage) {
			case 0 -> lines.add(Text.translatable("message.nav.rot_fresh").formatted(Formatting.GREEN));
			case 1 -> lines.add(Text.translatable("message.nav.rot_stale").formatted(Formatting.YELLOW));
			default -> lines.add(Text.translatable("message.nav.rot_rotten").formatted(Formatting.DARK_RED));
		}
	}
}
