package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.summy.reliquary.integration.recipe.GatedRecipeContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

/** 只给装入玩家菜单的合成升级开放配方查询与组装。 */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.crafting.CraftingUpgradeContainer", remap = false)
abstract class SophisticatedCraftingMixin implements GatedRecipeContext.StorageCrafting {
	@Unique private AbstractContainerMenu summyReliquary$menu;

	@Override
	public void summyReliquary$bindMenu(AbstractContainerMenu menu) {
		summyReliquary$menu = menu;
	}

	@WrapMethod(method = "updateCraftingResult", require = 1)
	private void summyReliquary$refresh(Level level, Player player, CraftingContainer grid, ResultContainer output,
			ResultSlot result, Operation<Void> original) {
		if (player instanceof ServerPlayer && !(player instanceof FakePlayer) && summyReliquary$menu != null
				&& summyReliquary$menu.getSlot(result.index) == result) {
			try (var ignored = GatedRecipeContext.enterManualCrafting(player)) {
				original.call(level, player, grid, output, result);
			}
		} else {
			original.call(level, player, grid, output, result);
		}
	}
}
