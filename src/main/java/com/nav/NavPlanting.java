package com.nav;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * 1a) Гнилое (rotStage 2) нельзя сажать — ПКМ семенами по земле = fail.
 * 1b) Гнилая еда/пшеница по компостеру или земле/траве -> 1 nav:rot.
 * Черствое (rotStage 1) сажать можно.
 */
public final class NavPlanting {
    private NavPlanting() {
    }

    public static void init() {
        UseBlockCallback.EVENT.register(NavPlanting::onUseBlock);
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        BlockState target = world.getBlockState(hit.getBlockPos());
        if (stack.isEmpty() || !NavState.isRottable(stack)) {
            return ActionResult.PASS;
        }
        int stage = NavState.rotStage(stack, world.getTimeOfDay());
        if (stage < 2) {
            return ActionResult.PASS;
        }

        // 1a) гейт посадки: семена по посадочной земле — отказ (приоритетнее превращения).
        boolean plantableTarget = target.isIn(BlockTags.DIRT)
                || target.isOf(Blocks.FARMLAND)
                || target.isOf(NavBlocks.LIVING_SOIL);
        if (stack.getItem() instanceof AliasedBlockItem && plantableTarget) {
            player.sendMessage(Text.translatable("message.nav.too_rotten_to_plant"), true);
            return ActionResult.FAIL;
        }

        // 1b) компостер или земля/трава -> 1 гниль за 1 гнилую единицу.
        if (target.isOf(Blocks.COMPOSTER) || target.isIn(BlockTags.DIRT)) {
            stack.decrement(1);
            ItemStack rot = new ItemStack(NavItems.ROT);
            if (!player.getInventory().insertStack(rot)) {
                net.minecraft.entity.ItemEntity drop = new net.minecraft.entity.ItemEntity(
                        world, player.getX(), player.getY(), player.getZ(), rot);
                world.spawnEntity(drop);
            }
            world.playSound(null, hit.getBlockPos(), SoundEvents.BLOCK_COMPOSTER_FILL, SoundCategory.PLAYERS, 0.8f, 0.8f);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
