package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.integration.recipe.GatedRecipeContext;
import com.summy.reliquary.integration.recipe.GatedRecipeRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase", remap = false)
abstract class SophisticatedMenuMixin {
	@WrapOperation(method = "addUpgradeSettingsContainers", at = @At(value = "INVOKE", target =
			"Lnet/p3pp3rf1y/sophisticatedcore/common/gui/UpgradeContainerBase;onInit()V"), require = 1)
	private void summyReliquary$attach(@Coerce Object upgrade, Operation<Void> original) {
		if (upgrade instanceof GatedRecipeContext.StorageCrafting crafting) {
			crafting.summyReliquary$bindMenu((AbstractContainerMenu) (Object) this);
		}
		original.call(upgrade);
	}

	@Inject(method = {"clicked", "m_150399_"}, at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$checkClick(int index, int button, ClickType type, Player player, CallbackInfo ci) {
		if (summyReliquary$locked(index, player)) {
			ci.cancel();
		}
	}

	// 精妙核心自行循环快移，转存和自动补料后的每一轮都要在转移前复核。
	@Inject(method = {"quickMoveStack", "m_7648_"}, at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$checkTransfer(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		if (summyReliquary$locked(index, player)) {
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}

	// 1.20.1 转存时替换槽内物品，传给原版的旧引用仍是满堆。用真实余量计算本次合成数。
	@WrapOperation(method = {"quickMoveStack", "m_7648_"}, at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;m_40234_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V"),
			@At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;onQuickCraft(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V")
	}, remap = false, require = 1)
	private void summyReliquary$countTransfer(Slot slot, ItemStack remaining, ItemStack before, Operation<Void> original) {
		if (slot instanceof ResultSlot && GatedRecipeRegistry.isGatedResult(before)) {
			remaining = slot.getItem();
		}
		original.call(slot, remaining, before);
	}

	@Unique
	private boolean summyReliquary$locked(int index, Player player) {
		// 升级槽独立于原版 slots，交给精妙核心的 getSlot 解析索引。
		if (index < 0 || !(((AbstractContainerMenu) (Object) this).getSlot(index) instanceof ResultSlot result)) {
			return false;
		}
		// 点击包照常发送。客户端先等待服务端裁决，避免拒绝后客户端独自清空升级槽。
		return player instanceof ServerPlayer serverPlayer
				? GatedRecipeRegistry.denyTake(serverPlayer, result.getItem())
				: GatedRecipeRegistry.isGatedResult(result.getItem());
	}
}
