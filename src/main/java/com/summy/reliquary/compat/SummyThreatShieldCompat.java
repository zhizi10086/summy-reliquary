package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;

/** 通过 ST 自己的结算规则读取卓越护盾的实际状态。 */
public final class SummyThreatShieldCompat {
	private static final Method IS_ACTIVE = findShieldQuery("isActive");
	private static final Method IS_GUARDED = findShieldQuery("isGuarded");
	private static final Method CURRENT = findShieldQuery("current");

	private SummyThreatShieldCompat() {
	}

	public static boolean isActive(LivingEntity target) {
		return query(IS_ACTIVE, target);
	}

	public static boolean isGuarded(LivingEntity target) {
		return query(IS_GUARDED, target);
	}

	private static boolean query(Method query, LivingEntity target) {
		if (query == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(query.invoke(null, target));
		} catch (ReflectiveOperationException exception) {
			SummyReliquary.LOGGER.warn("无法读取 Summy Threat 的卓越护盾状态", exception);
			return false;
		}
	}

	public static double current(LivingEntity target) {
		if (CURRENT == null) {
			return 0.0D;
		}
		try {
			return ((Number) CURRENT.invoke(null, target)).doubleValue();
		} catch (ReflectiveOperationException exception) {
			return 0.0D;
		}
	}

	private static Method findShieldQuery(String method) {
		try {
			Class<?> shield = Class.forName("com.summy.threat.eximus.EximusShield", false,
					SummyThreatShieldCompat.class.getClassLoader());
			return shield.getMethod(method, LivingEntity.class);
		} catch (ClassNotFoundException exception) {
			return null;
		} catch (NoSuchMethodException | LinkageError exception) {
			if ("isActive".equals(method)) {
				SummyReliquary.LOGGER.warn("当前 Summy Threat 缺少兼容的卓越护盾状态查询", exception);
			}
			return null;
		}
	}
}
