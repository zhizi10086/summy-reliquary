package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.core.Holder;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

/** /enchant 沿用铁砧在这两把长矛上的穿刺互斥规则。 */
@Mixin(EnchantCommand.class)
public abstract class SpearEnchantCommandMixin {
	@WrapOperation(method = "enchant", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;isEnchantmentCompatible(Ljava/util/Collection;Lnet/minecraft/core/Holder;)Z"))
	private static boolean summyReliquary$spearConflict(Collection<Holder<Enchantment>> existing, Holder<Enchantment> incoming,
			Operation<Boolean> original, @Local ItemStack stack) {
		if (!(stack.getItem() instanceof SpearItem)) {
			return original.call(existing, incoming);
		}
		return existing.stream().noneMatch(entry -> SpearEnchantments.conflicts(entry, incoming))
				&& original.call(existing.stream()
						.filter(entry -> !SpearEnchantments.allowsSharpnessWithImpaling(entry, incoming)).toList(), incoming);
	}
}
