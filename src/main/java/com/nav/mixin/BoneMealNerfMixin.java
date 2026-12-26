package com.nav.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.item.BoneMealItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Реальный нерф костной муки: на любом Fertilizable (ванильные грядки,
 * living_soil, трава и т.д.) рост продвигается только с ~50% шансом,
 * иначе мука расходуется без роста. На клиенте не вмешиваемся:
 * ваниль сам возвращает true без роста на клиенте.
 */
@Mixin(BoneMealItem.class)
public class BoneMealNerfMixin {
	@Inject(method = "useOnFertilizable", at = @At("HEAD"), cancellable = true)
	private static void nav$nerf(ItemStack stack, World world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (world.isClient) {
			return;
		}
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof Fertilizable fertilizable)) {
			return;
		}
		if (!fertilizable.isFertilizable(world, pos, state, false)) {
			return;
		}
		if (world.getRandom().nextFloat() < 0.5f) {
			return; // успех: ваниль растит
		}
		// Неудача: расход без роста, частицы остаются.
		stack.decrement(1);
		((ServerWorld) world).spawnParticles(ParticleTypes.HAPPY_VILLAGER,
				pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.0);
		cir.setReturnValue(true);
	}
}
