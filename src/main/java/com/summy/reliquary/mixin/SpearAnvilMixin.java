package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilMenu.class)
public abstract class SpearAnvilMixin {
	@ModifyExpressionValue(method = "createResult", at = @At(value = "FIELD", ordinal = 0,
			target = "Lnet/minecraft/world/entity/player/Abilities;instabuild:Z"))
	private boolean summyReliquary$keepCreativeExclusions(boolean creative, @Local Enchantment enchantment) {
		ItemStack left = summyReliquary$left();
		return creative && (!(left.getItem() instanceof SpearItem) || SpearEnchantments.allows(enchantment, true));
	}

	@Unique
	private ItemStack summyReliquary$left() {
		return ((AbstractContainerMenu) (Object) this).getSlot(0).getItem();
	}

	@WrapOperation(method = "createResult", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;isCompatibleWith(Lnet/minecraft/world/item/enchantment/Enchantment;)Z"))
	private boolean summyReliquary$impalingConflict(Enchantment first, Enchantment second,
			Operation<Boolean> original) {
		return (!(summyReliquary$left().getItem() instanceof SpearItem) || !SpearEnchantments.conflicts(first, second))
				&& original.call(first, second);
	}

	@WrapOperation(method = "createResult", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean summyReliquary$filterSpearEnchantments(Enchantment enchantment, ItemStack stack,
			Operation<Boolean> original) {
		boolean allowed = original.call(enchantment, stack);
		return stack.getItem() instanceof SpearItem ? SpearEnchantments.allows(enchantment, allowed) : allowed;
	}

}
