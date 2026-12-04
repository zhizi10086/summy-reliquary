package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetingConditions.class)
public abstract class ShadowTargetingMixin {
	@Inject(method = "test", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$ignoreHidden(LivingEntity attacker, LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (DemonShadow.hidden(target)) {
			cir.setReturnValue(false);
		}
	}
}
