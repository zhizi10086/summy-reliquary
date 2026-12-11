package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.RiceHungerLock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CakeBlock.class)
abstract class RiceCakeMixin {
	// 原版普通蛋糕和蜡烛蛋糕共用吃片入口。
	@Inject(method = "eat", at = @At("HEAD"), cancellable = true)
	private static void summyReliquary$blockEating(LevelAccessor level, BlockPos pos, BlockState state,
			Player player, CallbackInfoReturnable<InteractionResult> cir) {
		if (RiceHungerLock.active(player)) cir.setReturnValue(InteractionResult.PASS);
	}
}
