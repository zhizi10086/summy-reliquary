package com.summy.reliquary.mixin;

import com.summy.reliquary.entity.ThrownSpear;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 旧版 SE 的投掷结算传入命中时的主手，替换为实际投出的长矛。 */
@Pseudo
@Mixin(targets = "com.summy.enchantment.compat.SummyReliquaryCompat", remap = false)
public abstract class SpearSeSettlementMixin {
	@ModifyVariable(method = "settleHit", at = @At("HEAD"), argsOnly = true)
	private static ItemStack summyReliquary$actualThrowWeapon(ItemStack weapon, String entry, Player attacker) {
		return "thrownSpear".equals(entry) ? ThrownSpear.resolvingWeapon(attacker, weapon) : weapon;
	}
}
