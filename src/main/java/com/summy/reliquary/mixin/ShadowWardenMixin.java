package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Warden.class)
public abstract class ShadowWardenMixin {
	@Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$ignoreHidden(Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (target instanceof LivingEntity living && DemonShadow.hidden(living)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "setAttackTarget", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$preventHiddenRetaliation(LivingEntity target, CallbackInfo ci) {
		if (DemonShadow.hidden(target)) {
			ci.cancel();
		}
	}
}
