package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.core.Holder;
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
	private boolean summyReliquary$keepCreativeExclusions(boolean creative, @Local Holder<Enchantment> enchantment) {
		ItemStack left = summyReliquary$left();
		return creative && (!(left.getItem() instanceof SpearItem) || SpearEnchantments.allows(enchantment, true));
	}

	@Unique
	private ItemStack summyReliquary$left() {
		return ((AbstractContainerMenu) (Object) this).getSlot(0).getItem();
	}

	@WrapOperation(method = "createResult", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
	private boolean summyReliquary$impalingConflict(Holder<Enchantment> first, Holder<Enchantment> second,
			Operation<Boolean> original) {
		if (!(summyReliquary$left().getItem() instanceof SpearItem)) {
			return original.call(first, second);
		}
		return !SpearEnchantments.conflicts(first, second)
				&& (SpearEnchantments.allowsSharpnessWithImpaling(first, second) || original.call(first, second));
	}

}
