package com.summy.reliquary.mixin;

import com.summy.reliquary.entity.ThrownSpear;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 长矛的投掷击杀不能借用副手或命中时主手的斩首。 */
@Pseudo
@Mixin(targets = "com.summy.enchantment.combat.EnchantmentEffects", remap = false)
public abstract class SpearSeBeheadingMixin {
	@Inject(method = "onDeathForBeheading", at = @At("HEAD"), cancellable = true)
	private static void summyReliquary$excludeThrownSpear(LivingEntity victim, DamageSource source, CallbackInfo ci) {
		if (!ThrownSpear.resolvingWeapon(source.getEntity(), ItemStack.EMPTY).isEmpty()) {
			ci.cancel();
		}
	}
}
