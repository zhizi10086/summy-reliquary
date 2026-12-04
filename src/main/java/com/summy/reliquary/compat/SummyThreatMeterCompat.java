package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;

/** 将事件结束后的实际生命补差交给可用的 ST 计量接口。 */
public final class SummyThreatMeterCompat {
	private static final Method RECORD_DAMAGE = findRecordDamage();

	private SummyThreatMeterCompat() {
	}

	public static void recordHealthDamage(LivingEntity target, DamageSource source, float healthDamage) {
		if (RECORD_DAMAGE == null || healthDamage <= 0.0F) {
			return;
		}
		try {
			RECORD_DAMAGE.invoke(null, target, source, healthDamage);
		} catch (ReflectiveOperationException exception) {
			SummyReliquary.LOGGER.warn("无法向 Summy Threat 记录真伤补差", exception);
		}
	}

	private static Method findRecordDamage() {
		try {
			Class<?> api = Class.forName("com.summy.threat.api.SummyThreatApi", false,
					SummyThreatMeterCompat.class.getClassLoader());
			return api.getMethod("recordExternalHealthDamage", LivingEntity.class, DamageSource.class, float.class);
		} catch (ClassNotFoundException | NoSuchMethodException exception) {
			return null;
		} catch (LinkageError exception) {
			SummyReliquary.LOGGER.warn("无法加载 Summy Threat 的伤害计量接口", exception);
			return null;
		}
	}
}
