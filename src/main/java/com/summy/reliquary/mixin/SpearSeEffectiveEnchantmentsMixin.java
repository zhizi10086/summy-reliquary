package com.summy.reliquary.mixin;

import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 旧版 SE 直接读取合成用附魔组件，旧长矛的排除项只保留在原始组件里。 */
@Pseudo
@Mixin(targets = "com.summy.enchantment.registry.EnchantmentRef", remap = false)
public abstract class SpearSeEffectiveEnchantmentsMixin {
	@Inject(method = "level(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/resources/ResourceKey;)I",
			at = @At("HEAD"), cancellable = true)
	private static void summyReliquary$filterLegacyEnchantments(ItemStack weapon, ResourceKey<Enchantment> enchantment,
			CallbackInfoReturnable<Integer> cir) {
		if (weapon != null && enchantment != null && weapon.getItem() instanceof SpearItem
				&& !SpearEnchantments.allows(enchantment.location(), true)) {
			cir.setReturnValue(0);
		}
	}
}
