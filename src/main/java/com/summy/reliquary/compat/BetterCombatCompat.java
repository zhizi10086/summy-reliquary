package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.WeaponGates;
import java.lang.reflect.Method;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/** 只在已核对的 BC 版本中识别本次连段。通过公开接口读取出手，不缓存玩家或动作实例。 */
public final class BetterCombatCompat {
	public static final boolean SUPPORTED = ModList.get().getModContainerById("bettercombat")
			.map(mod -> "1.9.0+1.20.1".equals(mod.getModInfo().getVersion().toString())).orElse(false);
	private static final ThreadLocal<Boolean> FILTER = new ThreadLocal<>();
	private static Access access = SUPPORTED ? Access.resolve() : null;

	private BetterCombatCompat() {
	}

	public static boolean filteringRitualAttack() {
		return Boolean.TRUE.equals(FILTER.get());
	}

	public static Boolean beginFilter(Player player, Object attack) {
		Boolean previous = FILTER.get();
		FILTER.set(isRitualAttack(player, attack));
		return previous;
	}

	public static void endFilter(Boolean previous) {
		if (previous == null) {
			FILTER.remove();
		} else {
			FILTER.set(previous);
		}
	}

	private static boolean isRitualAttack(Player player, Object attack) {
		if (access == null || (!WeaponGates.isRitualWeapon(player.getMainHandItem().getItem())
				&& !WeaponGates.isRitualWeapon(player.getOffhandItem().getItem()))) {
			return false;
		}
		try {
			Object hand = access.current.invoke(null, player, access.combo.invoke(player));
			return hand != null && access.attack.invoke(hand) == attack
					&& access.stack.invoke(hand) instanceof ItemStack stack && WeaponGates.isRitualWeapon(stack.getItem());
		} catch (ReflectiveOperationException | IllegalArgumentException | LinkageError exception) {
			access = null;
			SummyReliquary.LOGGER.warn("读取 Better Combat 连段失败，沿用原碰撞判定", exception);
			return false;
		}
	}

	private record Access(Method combo, Method current, Method attack, Method stack) {
		static Access resolve() {
			try {
				Class<?> hand = Class.forName("net.bettercombat.api.AttackHand");
				return new Access(Class.forName("net.bettercombat.logic.PlayerAttackProperties").getMethod("getComboCount"),
						Class.forName("net.bettercombat.logic.PlayerAttackHelper").getMethod("getCurrentAttack", Player.class, int.class),
						hand.getMethod("attack"), hand.getMethod("itemStack"));
			} catch (ReflectiveOperationException | LinkageError exception) {
				SummyReliquary.LOGGER.warn("Better Combat 缺少连段查询接口，沿用原碰撞判定", exception);
				return null;
			}
		}
	}
}
