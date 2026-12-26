package com.nav.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.player.PlayerEntity;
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

/**
 * Живая земля: грядка, которая не высыхает без воды (всегда влажная)
 * и ускоряет рост растения над собой. ПКМ с костной мукой — усиленный рост.
 */
public class LivingSoilBlock extends FarmlandBlock {
    public LivingSoilBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // Не высыхает: vanilla scheduledTick сушит грядку без воды и превращает её в землю.
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // Ускоряет рост растения над собой (~1 стадия каждые ~3 случайных тика).
        BlockPos up = pos.up();
        BlockState crop = world.getBlockState(up);
        if (crop.getBlock() instanceof Fertilizable fertilizable
                && fertilizable.canGrow(world, random, up, crop)
                && random.nextInt(3) == 0) {
            fertilizable.grow(world, random, up, crop);
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(Items.BONE_MEAL)) {
            BlockPos up = pos.up();
            BlockState crop = world.getBlockState(up);
            if (crop.getBlock() instanceof Fertilizable fertilizable
                    && fertilizable.canGrow(world, world.getRandom(), up, crop)) {
                if (!world.isClient) {
                    // Нерф: костная мука не даёт гарантированного роста —
                    // ~50% шанс продвинуть на 1 стадию, иначе расход без эффекта.
                    if (world.getRandom().nextFloat() < 0.5f) {
                        fertilizable.grow((ServerWorld) world, world.getRandom(), up, crop);
                    }
                    if (!player.getAbilities().creativeMode) {
                        stack.decrement(1);
                    }
                    ((ServerWorld) world).spawnParticles(ParticleTypes.COMPOSTER,
                            pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.0);
                    world.playSound(null, pos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                }
                return ActionResult.SUCCESS;
            }
        }
        return ActionResult.PASS;
    }
}
