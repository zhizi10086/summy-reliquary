package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.mixin.ItemCooldownsAccess;
import com.summy.reliquary.mixin.ItemCooldownEntryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;

import java.util.List;

/** 保存 HR 倒地时的 SR 冷却。剩余时间随玩家数据保存，重登不会释放冷却。 */
public final class HardcoreRevivalState {
	private static final String ITEMS = "items";
	private static final String BEAMS = "beams";
	private static final String ITEM_START = "start";
	private static final String ITEM_END = "end";

	private HardcoreRevivalState() {
	}

	public static void enter(ServerPlayer player) {
		if (PlayerFlags.frozenCooldowns(player) != null) {
			return;
		}
		long now = player.serverLevel().getGameTime();
		LifeDeath.onKnockedOut(player);
		Betrayal.endFor(player);
		Abaddon.forget(player);
		Godhead.forget(player);
		DeathImmunity.forget(player);
		HolyMantle.forget(player);
		SoulShield.clearGuard(player);
		DemonPact.clearGuard(player);
		ShadowDash.onKnockedOut(player);
		DemonShadow.refresh(player);
		DivineIntervention.forget(player);
		player.stopUsingItem();

		CompoundTag data = PlayerFlags.freezeCooldowns(player, now);
		data.put(BEAMS, RevelationBeam.freezeCooldowns(player, now));
		data.put(ITEMS, snapshotItems(player));
		BloodDebtAltar.freezeForKnockout(player, data);
		LifeDeath.syncDisplayState(player);
	}

	public static void tick(ServerPlayer player) {
		if (player.isDeadOrDying()) {
			return;
		}
		if (HardcoreRevivalCompat.isKnockedOut(player)) {
			enter(player);
		} else if (PlayerFlags.frozenCooldowns(player) != null) {
			resume(player, false);
		}
	}

	public static void onLogin(ServerPlayer player) {
		CompoundTag frozen = PlayerFlags.frozenCooldowns(player);
		if (frozen != null && HardcoreRevivalCompat.isKnockedOut(player)) {
			restoreItems(player, frozen.getCompound(ITEMS));
		}
	}

	public static void onRespawn(ServerPlayer player) {
		if (PlayerFlags.frozenCooldowns(player) != null) {
			resume(player, true);
		}
	}

	private static void resume(ServerPlayer player, boolean died) {
		long now = player.serverLevel().getGameTime();
		CompoundTag data = PlayerFlags.resumeCooldowns(player, now);
		RevelationBeam.resumeCooldowns(player, data.getCompound(BEAMS), now);
		if (!died) {
			restoreItems(player, data.getCompound(ITEMS));
			BloodDebtAltar.resumeAfterKnockout(player, data);
			PlayerFlags.setLifeDeathCooldownPending(player, false);
			LifeDeath.syncDisplayState(player);
		}
	}

	/** 只平移 SR 物品的冷却区间。原版计时和其他模组的物品继续更新。 */
	public static void beforeItemCooldownTick(Player player) {
		if (!HardcoreRevivalCompat.isKnockedOut(player)) {
			return;
		}
		ItemCooldownsAccess access = (ItemCooldownsAccess) player.getCooldowns();
		for (Item item : CooldownItems.VALUES) {
			if (access.sr$getCooldowns().get(item) instanceof ItemCooldownEntryAccess entry) {
				entry.sr$setStartTime(entry.sr$getStartTime() + 1);
				entry.sr$setEndTime(entry.sr$getEndTime() + 1);
			}
		}
	}

	private static CompoundTag snapshotItems(Player player) {
		CompoundTag snapshot = new CompoundTag();
		ItemCooldownsAccess access = (ItemCooldownsAccess) player.getCooldowns();
		int now = access.sr$getTickCount();
		for (Item item : CooldownItems.VALUES) {
			if (access.sr$getCooldowns().get(item) instanceof ItemCooldownEntryAccess entry
					&& entry.sr$getEndTime() > now) {
				CompoundTag range = new CompoundTag();
				range.putInt(ITEM_START, entry.sr$getStartTime() - now);
				range.putInt(ITEM_END, entry.sr$getEndTime() - now);
				snapshot.put(itemKey(item), range);
			}
		}
		return snapshot;
	}

	private static void restoreItems(ServerPlayer player, CompoundTag snapshot) {
		ItemCooldowns cooldowns = player.getCooldowns();
		ItemCooldownsAccess access = (ItemCooldownsAccess) cooldowns;
		for (Item item : CooldownItems.VALUES) {
			CompoundTag range = snapshot.getCompound(itemKey(item));
			int remaining = range.getInt(ITEM_END);
			if (remaining > 0 && !cooldowns.isOnCooldown(item)) {
				cooldowns.addCooldown(item, remaining);
				if (access.sr$getCooldowns().get(item) instanceof ItemCooldownEntryAccess entry) {
					entry.sr$setStartTime(access.sr$getTickCount() + range.getInt(ITEM_START));
				}
			}
		}
	}

	private static String itemKey(Item item) {
		return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
	}

	private static final class CooldownItems {
		private static final List<Item> VALUES = List.of(SummyReliquary.GOLDEN_RAZOR.get(), SummyReliquary.SACRIFICIAL_DAGGER.get(),
				SummyReliquary.DARK_ARTS.get(), SummyReliquary.HOLY_SPEAR.get(), SummyReliquary.SERAPH_SPEAR.get(),
				SummyReliquary.DIVINE_INTERVENTION.get(), SummyReliquary.SACRED_VERDICT.get(),
				SummyReliquary.BLOOD_DEBT_ALTAR.get(), SummyReliquary.HEX_SEAL.get());
	}
}
