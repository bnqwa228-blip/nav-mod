package com.nav.mixin;

import com.nav.NavBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.world.BlockView;
import net.minecraft.block.CropBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Культуры (пшеница, морковь, картошка, свёкла и стебли тыквы/дыни)
 * сажаются и на nav:living_soil, а не только на ванильную грядку.
 */
@Mixin({CropBlock.class, StemBlock.class})
public class CropPlantOnMixin {
	@Inject(method = "canPlantOnTop", at = @At("HEAD"), cancellable = true)
	private void nav$allowLivingSoil(BlockState floor, BlockView world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (floor.isOf(NavBlocks.LIVING_SOIL)) {
			cir.setReturnValue(true);
		}
	}
}
