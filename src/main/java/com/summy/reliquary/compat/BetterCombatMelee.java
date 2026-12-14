package com.summy.reliquary.compat;

import com.summy.reliquary.effect.WeaponGates;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** 服务端按目标限定副手资格，只有原版主命中的伤源可以沿用这次出手。 */
public final class BetterCombatMelee {
	private static final ThreadLocal<BetterCombatMelee> CURRENT = new ThreadLocal<>();
	private final ServerPlayer player;
	private final Entity target;
	private final Item weapon;
	private DamageSource source;

	private BetterCombatMelee(ServerPlayer player, Entity target, Item weapon) {
		this.player = player;
		this.target = target;
		this.weapon = weapon;
	}

	public static void run(ServerPlayer player, Entity target, Item offHand, Runnable attack) {
		BetterCombatMelee previous = CURRENT.get();
		if (offHand != null && (WeaponGates.isRitualWeapon(offHand)
				|| WeaponGates.isRitualWeapon(player.getMainHandItem().getItem()))) {
			CURRENT.set(new BetterCombatMelee(player, target, offHand));
		} else if (previous != null) {
			CURRENT.remove();
		} else {
			attack.run();
			return;
		}
		try {
			attack.run();
		} finally {
			if (previous == null) {
				CURRENT.remove();
			} else {
				CURRENT.set(previous);
			}
		}
	}

	public static Item attackWeapon(ServerPlayer player, Entity target) {
		BetterCombatMelee hit = CURRENT.get();
		return hit != null && hit.player == player && hit.target == target && hit.source == null
				? hit.weapon : player.getMainHandItem().getItem();
	}

	public static void bindPrimaryHit(Player player, Entity target, DamageSource source) {
		BetterCombatMelee hit = CURRENT.get();
		if (hit != null && hit.player == player && hit.target == target && hit.source == null
				&& source.getDirectEntity() == player) {
			hit.source = source;
		}
	}

	public static boolean allowed(ServerPlayer player, Entity target, DamageSource source) {
		BetterCombatMelee hit = CURRENT.get();
		if (hit != null && hit.player == player && hit.target == target && hit.source == source) {
			return WeaponGates.qualified(player, hit.weapon);
		}
		return WeaponGates.mainHandAttackAllowed(player);
	}
}
