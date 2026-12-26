package com.nav;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

/**
 * Бридинг только свежей едой: животные отказываются от черствой (rotStage 1)
 * и гнилой (rotStage 2) еды — не входят в love mode.
 */
public final class NavBreeding {
    private NavBreeding() {
    }

    public static void init() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient) {
                return ActionResult.PASS;
            }
            ItemStack stack = player.getStackInHand(hand);
            if (entity instanceof AnimalEntity animal && animal.isBreedingItem(stack)) {
                if (NavState.rotStage(stack, world.getTimeOfDay()) >= 1) {
                    player.sendMessage(Text.translatable("message.nav.animal_refuses"), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });
    }
}
