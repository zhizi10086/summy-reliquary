package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.EnchantmentReforgedCompat;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.sin.SinEffects;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.UseAnim;

/** 白饭的消耗、饱和与佩戴锁定规则。 */
public final class RiceHungerLock {
	public static final int EQUIP_LOCK_TICKS = 1200;
	private static final int VANILLA_FOOD_CAP = 20;
	private static final String LOCK_TICKS = "summy_reliquary.rice_equip_lock";

	public interface PlayerState {
		int summyReliquary$riceLockSeconds();
		void summyReliquary$riceLockSeconds(int seconds);
	}

	public interface FoodOwner {
		void summyReliquary$bindFoodOwner(Player player);
	}

	private RiceHungerLock() {}

	/** 服务端刻末为第三方写入兜底。 */
	public static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (active(player)) normalize(player, player.getFoodData());
		}
	}

	/** 在玩家的饥饿同步前收敛状态，并用在线刻推进佩戴锁。 */
	public static void afterPlayerTick(ServerPlayer player) {
		if (!wearsRice(player)) {
			player.getPersistentData().remove(LOCK_TICKS);
			((PlayerState) player).summyReliquary$riceLockSeconds(0);
			return;
		}
		if (!player.getPersistentData().contains(LOCK_TICKS)) beginEquipLock(player);
		int left = player.getPersistentData().getInt(LOCK_TICKS);
		if (left > 0 && player.isAlive() && !HardcoreRevivalCompat.isKnockedOut(player)) {
			player.getPersistentData().putInt(LOCK_TICKS, --left);
		}
		((PlayerState) player).summyReliquary$riceLockSeconds((left + 19) / 20);
		if (active(player)) normalize(player, player.getFoodData());
	}

	public static void beginEquipLock(ServerPlayer player) {
		if (!player.getPersistentData().contains(LOCK_TICKS)) {
			player.getPersistentData().putInt(LOCK_TICKS, EQUIP_LOCK_TICKS);
		}
		int left = player.getPersistentData().getInt(LOCK_TICKS);
		((PlayerState) player).summyReliquary$riceLockSeconds((left + 19) / 20);
		((FoodOwner) player.getFoodData()).summyReliquary$bindFoodOwner(player);
		if (active(player)) {
			normalize(player, player.getFoodData());
			if (player.isUsingItem() && blocksUse(player.getUseItem())) player.stopUsingItem();
		}
	}

	public static boolean canUnequip(Player player) {
		if (player.isCreative()) return true;
		if (player.level().isClientSide()) return lockSeconds(player) == 0;
		return player.getPersistentData().contains(LOCK_TICKS) && player.getPersistentData().getInt(LOCK_TICKS) <= 0;
	}

	public static int lockSeconds(Player player) {
		return ((PlayerState) player).summyReliquary$riceLockSeconds();
	}

	public static void copyEquipLock(Player from, Player to) {
		if (from.getPersistentData().contains(LOCK_TICKS)) {
			to.getPersistentData().putInt(LOCK_TICKS, from.getPersistentData().getInt(LOCK_TICKS));
		}
	}

	public static int foodCap(Player player) {
		return EnchantmentReforgedCompat.foodLevelCap(player).orElse(VANILLA_FOOD_CAP);
	}

	public static boolean wearsRice(Player player) {
		return CurioHelper.wears(player, SummyReliquary.FREELOADERS_RICE.get());
	}

	public static boolean active(Player player) {
		return player.isAlive() && wearsRice(player) && !SinEffects.gluttonyDisablesRice(player)
				&& !HardcoreRevivalCompat.isKnockedOut(player);
	}

	public static boolean blocksUse(ItemStack stack) {
		return !(stack.getItem() instanceof ThrowablePotionItem)
				&& (stack.getUseAnimation() == UseAnim.EAT || stack.has(DataComponents.FOOD)
				|| stack.getItem() instanceof PotionItem || stack.getItem() instanceof MilkBucketItem);
	}

	public static void normalize(Player player, FoodData food) {
		int cap = foodCap(player);
		if (food.getFoodLevel() != cap) food.setFoodLevel(cap);
		if (food.getSaturationLevel() != 0.0F) food.setSaturation(0.0F);
		food.setExhaustion(0.0F);
	}
}
