package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.integration.recipe.GatedRecipeContext;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ResultSlot.class)
public abstract class CraftingRemainderMixin {
	// 取出后原版会再查配方。若按自动化过滤，原版会把整叠输入当成余物放回去。
	@WrapOperation(method = "onTake", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/world/item/crafting/RecipeManager;getRemainingItemsFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Lnet/minecraft/core/NonNullList;"), require = 1)
	private NonNullList<ItemStack> summyReliquary$manualRemainders(RecipeManager manager, RecipeType<?> type,
			RecipeInput input, Level level, Operation<NonNullList<ItemStack>> original, Player player, ItemStack taken) {
		try (GatedRecipeContext.Scope ignored = GatedRecipeContext.enterManualCrafting(player)) {
			return original.call(manager, type, input, level);
		}
	}
}
