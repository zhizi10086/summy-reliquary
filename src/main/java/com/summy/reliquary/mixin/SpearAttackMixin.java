package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.effect.SpearCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Player.class, priority = 1100)
public abstract class SpearAttackMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void summyReliquary$syncGrip(Entity target, CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (!player.level().isClientSide) {
			SpearCombat.prepareMelee(player);
		}
	}

	@WrapOperation(method = "attack", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/entity/player/Player;getEnchantedDamage(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)F"))
	private float summyReliquary$adjustImpaling(Player player, Entity target, float damage, DamageSource source,
			Operation<Float> original) {
		return original.call(player, target, damage, source)
				+ SpearCombat.impalingAdjustment(player.getMainHandItem(), target);
	}
}
