package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.effect.SpearCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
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
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"))
	private float summyReliquary$adjustImpaling(ItemStack weapon, MobType group, Operation<Float> original, Entity target) {
		return original.call(weapon, group) + SpearCombat.impalingAdjustment(weapon, target);
	}
}
