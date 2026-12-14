package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentHelper", remap = false)
public abstract class ApothicSpearEnchantingMixin {
	@Unique
	private static final ThreadLocal<Boolean> summyReliquary$spearPick = new ThreadLocal<>();

	@WrapOperation(method = "selectEnchantment", at = @At(value = "INVOKE", target =
			"Ldev/shadowsoffire/apothic_enchanting/table/ApothEnchantmentHelper;pickEnchantment(Lnet/minecraft/util/RandomSource;Ljava/util/List;Ljava/util/List;)V"))
	private static void summyReliquary$withSpearPick(RandomSource random, List<?> selected, List<?> candidates,
			Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
		// 独立附魔台的筛选方法没有物品参数，只在本次抽取内传递长矛资格。
		Boolean previous = summyReliquary$spearPick.get();
		summyReliquary$spearPick.set(stack.getItem() instanceof SpearItem);
		try {
			original.call(random, selected, candidates);
		} finally {
			if (previous == null) {
				summyReliquary$spearPick.remove();
			} else {
				summyReliquary$spearPick.set(previous);
			}
		}
	}

	@WrapOperation(method = "removeIncompatible", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
	private static boolean summyReliquary$checkSpearPair(Holder<Enchantment> first, Holder<Enchantment> second,
			Operation<Boolean> original) {
		return original.call(first, second) || Boolean.TRUE.equals(summyReliquary$spearPick.get())
				&& SpearEnchantments.allowsDamageEnchantWithImpaling(first, second);
	}
}
