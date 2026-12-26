package com.nav.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.List;

/**
 * Спорый идол: ПКМ спорой или грибом даёт бафф роста растениям вокруг
 * и выброс частиц спор.
 */
public class SporeIdolBlock extends Block {
    private static final List<Item> FUEL = List.of(Items.SPORE_BLOSSOM, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM);
    private static final int RADIUS_XZ = 4;
    private static final int RADIUS_Y = 2;
    private static final float GROW_CHANCE = 0.35f;
    // nav:rot — усиленный буст.
    private static final int ROT_RADIUS_XZ = 6;
    private static final int ROT_RADIUS_Y = 3;
    private static final float ROT_GROW_CHANCE = 0.6f;
    private static final int ROT_PARTICLES = 80;

    public SporeIdolBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        boolean rotBoost = stack.isOf(com.nav.NavItems.ROT);
        if (!rotBoost && !FUEL.contains(stack.getItem())) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            ServerWorld serverWorld = (ServerWorld) world;
            Random random = world.getRandom();
            int radiusXZ = rotBoost ? ROT_RADIUS_XZ : RADIUS_XZ;
            int radiusY = rotBoost ? ROT_RADIUS_Y : RADIUS_Y;
            float growChance = rotBoost ? ROT_GROW_CHANCE : GROW_CHANCE;

            // Бафф роста: удобряем растения вокруг.
            for (BlockPos p : BlockPos.iterate(
                    pos.add(-radiusXZ, -radiusY, -radiusXZ),
                    pos.add(radiusXZ, radiusY, radiusXZ))) {
                BlockState target = world.getBlockState(p);
                if (target.getBlock() instanceof Fertilizable fertilizable
                        && fertilizable.canGrow(world, random, p, target)
                        && random.nextFloat() < growChance) {
                    fertilizable.grow(serverWorld, random, p, target);
                }
            }

            // Частицы спор вокруг идола.
            serverWorld.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    rotBoost ? ROT_PARTICLES : 40, radiusXZ - 2.0, radiusY, radiusXZ - 2.0, 0.02);
            serverWorld.spawnParticles(ParticleTypes.COMPOSTER,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.0);

            world.playSound(null, pos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 1.0f, rotBoost ? 0.6f : 0.8f);
            if (!player.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
