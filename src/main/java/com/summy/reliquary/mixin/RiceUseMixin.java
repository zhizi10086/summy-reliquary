package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.RiceHungerLock;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class RiceUseMixin {
	/** 本刻继续用物前检查，覆盖吃到最后一刻才佩戴。 */
	@Inject(method = "updatingUsingItem", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$interruptEating(CallbackInfo ci) {
		if ((Object) this instanceof Player player && player.isUsingItem()
				&& RiceHungerLock.blocksUse(player, player.getUseItem()) && RiceHungerLock.active(player)) {
			player.stopUsingItem();
			ci.cancel();
		}
	}
}
