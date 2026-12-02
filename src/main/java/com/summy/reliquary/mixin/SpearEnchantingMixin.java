package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(EnchantmentHelper.class)
public abstract class SpearEnchantingMixin {
	@WrapOperation(method = "selectEnchantment", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;filterCompatibleEnchantments(Ljava/util/List;Lnet/minecraft/world/item/enchantment/EnchantmentInstance;)V"))
	private static void summyReliquary$impalingConflict(List<EnchantmentInstance> candidates,
			EnchantmentInstance selected, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
		if (!(stack.getItem() instanceof SpearItem)) {
			original.call(candidates, selected);
			return;
		}
		candidates.removeIf(entry -> SpearEnchantments.conflicts(entry.enchantment, selected.enchantment)
				|| (!SpearEnchantments.allowsSharpnessWithImpaling(entry.enchantment, selected.enchantment)
						&& !Enchantment.areCompatible(entry.enchantment, selected.enchantment)));
	}
}
