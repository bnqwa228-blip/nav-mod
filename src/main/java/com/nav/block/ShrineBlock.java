package com.nav.block;

import com.nav.NavItems;
import com.nav.NavState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ShrineBlock extends Block {
    public ShrineBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(NavItems.SALT)) {
            if (!world.isClient) {
                NavState.PlayerState pState = NavState.get((ServerPlayerEntity) player);
                pState.paranoia = Math.max(0, pState.paranoia - 0.3f);
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
                ((ServerWorld) world).spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 20, 0.2, 0.2, 0.2, 0.1);
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
            return ActionResult.SUCCESS;
        } else {
            if (!world.isClient) {
                player.sendMessage(Text.translatable("message.nav.shrine_needs_salt"), true);
            }
            return ActionResult.CONSUME;
        }
    }
}
