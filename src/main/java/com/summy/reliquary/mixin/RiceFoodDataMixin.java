package com.summy.reliquary.mixin;

import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.effect.RiceHungerLock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
abstract class RiceFoodDataMixin implements RiceHungerLock.FoodOwner {
	@Unique
	private Player summyReliquary$foodOwner;

	@Override
	public void summyReliquary$bindFoodOwner(Player player) {
		this.summyReliquary$foodOwner = player;
	}

	@Unique
	private boolean summyReliquary$riceActive() {
		return summyReliquary$foodOwner != null && RiceHungerLock.active(summyReliquary$foodOwner);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void summyReliquary$normalizeBeforeFoodTick(Player player, CallbackInfo ci) {
		summyReliquary$bindFoodOwner(player);
		if (summyReliquary$riceActive()) RiceHungerLock.normalize(player, (FoodData) (Object) this);
	}

	// 第一个 80 是饥饿慢回分支，第二个是饥饿伤害。
	@ModifyConstant(method = "tick", constant = @Constant(intValue = 80, ordinal = 0), require = 1)
	private int summyReliquary$slowRecovery(int vanillaTicks) {
		return summyReliquary$riceActive() ? ReliquaryConfig.riceRegenerationIntervalTicks() : vanillaTicks;
	}

	@Inject(method = "add(IF)V", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$lockNutrition(int nutrition, float saturation, CallbackInfo ci) {
		if (summyReliquary$riceActive()) ci.cancel();
	}

	@Inject(method = {"addExhaustion", "setExhaustion", "setSaturation"}, at = @At("HEAD"), cancellable = true, require = 3)
	private void summyReliquary$lockExhaustionAndSaturation(float value, CallbackInfo ci) {
		if (value != 0.0F && summyReliquary$riceActive()) ci.cancel();
	}

	@Inject(method = "setFoodLevel", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$lockFood(int value, CallbackInfo ci) {
		if (summyReliquary$riceActive() && value != RiceHungerLock.foodCap(summyReliquary$foodOwner)) ci.cancel();
	}
}
