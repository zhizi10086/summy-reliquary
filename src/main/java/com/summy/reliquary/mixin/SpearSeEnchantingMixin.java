package com.summy.reliquary.mixin;

import com.summy.reliquary.item.SpearEnchantments;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 旧版 SE 的剑专用附魔覆写了通用资格入口，长矛在此应用同一排除表。 */
@Pseudo
@Mixin(targets = "com.summy.enchantment.enchantment.SimpleEnchantment", remap = false)
public abstract class SpearSeEnchantingMixin {
	@Inject(method = {"canEnchant", "m_6081_"}, at = @At("HEAD"), cancellable = true)
	private void summyReliquary$excludeSwordEnchantments(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (stack.getItem() instanceof SpearItem
				&& !SpearEnchantments.allows((Enchantment) (Object) this, true)) {
			cir.setReturnValue(false);
		}
	}
}
