package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.integration.recipe.GatedRecipeRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class CraftingResultMenuMixin {
	@Inject(method = "doClick", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$checkCraftingResult(int slot, int button, ClickType type, Player player,
			CallbackInfo ci) {
		if (summyReliquary$locked((AbstractContainerMenu) (Object) this, slot, player)) {
			ci.cancel();
		}
	}

	// Shift 合成可能在一次点击中多次取出，每轮重新检查资格。
	@WrapOperation(method = "doClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;"), require = 1)
	private ItemStack summyReliquary$checkRepeatedCrafting(AbstractContainerMenu menu, Player player, int slot,
			Operation<ItemStack> original) {
		return summyReliquary$locked(menu, slot, player) ? ItemStack.EMPTY : original.call(menu, player, slot);
	}

	@Unique
	private static boolean summyReliquary$locked(AbstractContainerMenu menu, int slot, Player player) {
		if (!(player instanceof ServerPlayer serverPlayer) || slot < 0 || slot >= menu.slots.size()
				|| !(menu.getSlot(slot) instanceof ResultSlot result)) {
			return false;
		}
		Component message = GatedRecipeRegistry.lockMessage(serverPlayer, result.getItem());
		if (message == null) {
			return false;
		}
		serverPlayer.displayClientMessage(message, true);
		return true;
	}
}
