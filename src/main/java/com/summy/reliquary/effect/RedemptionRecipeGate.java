package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.sin.SinManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * 「七宗罪碎片 + 下界之星 → 赎罪」这张合成表的开放条件。
 *
 * <p>配方本身是全局的（数据包条件做不到按玩家判定），所以在取出产物前校验玩家是否已赎清七罪。
 * 客户端装 JEI 时由 {@code ReliquaryJeiPlugin} 按玩家隐藏这张配方。
 */
public final class RedemptionRecipeGate {
	private static final ResourceLocation RECIPE_ID = SummyReliquary.id("redemption");

	private RedemptionRecipeGate() {
	}

	/** 统一门禁索引用。 */
	public static ResourceLocation recipeId() {
		return RECIPE_ID;
	}

	public static Component lockMessage(ServerPlayer player, ItemStack result) {
		return result.is(SummyReliquary.REDEMPTION.get()) && !SinManager.allRedeemed(player)
				? Component.translatable("message.summy-reliquary.recipe.locked") : null;
	}
}
