package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;

/** 通过 ST 自己的结算规则读取卓越护盾的实际状态。 */
public final class SummyThreatShieldCompat {
	private static final Method IS_ACTIVE = findShieldQuery();

	private SummyThreatShieldCompat() {
	}

	public static boolean isActive(LivingEntity target) {
		if (IS_ACTIVE == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(IS_ACTIVE.invoke(null, target));
		} catch (ReflectiveOperationException exception) {
			SummyReliquary.LOGGER.warn("无法读取 Summy Threat 的卓越护盾状态", exception);
			return false;
		}
	}

	private static Method findShieldQuery() {
		try {
			Class<?> shield = Class.forName("com.summy.threat.eximus.EximusShield", false,
					SummyThreatShieldCompat.class.getClassLoader());
			return shield.getMethod("isActive", LivingEntity.class);
		} catch (ClassNotFoundException exception) {
			return null;
		} catch (NoSuchMethodException | LinkageError exception) {
			SummyReliquary.LOGGER.warn("当前 Summy Threat 缺少兼容的卓越护盾状态查询", exception);
			return null;
		}
	}
}
