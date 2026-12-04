package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.RareMaterialDropConfig.Tier;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/** ST 启用时以实体的当前身份替换 SR 静态掉落预设。 */
public final class SummyThreatDropCompat {
	private record Queries(Method tier, Method globalTl, Method kind) {
	}

	private static final Queries QUERIES = findQueries();
	private static boolean warned;

	private SummyThreatDropCompat() {
	}

	/** 返回空值时由 SR 使用静态预设。 */
	@Nullable
	public static Tier currentTier(LivingEntity victim) {
		if (QUERIES == null) {
			return null;
		}
		try {
			if ("none".equals(QUERIES.tier().invoke(null)) || Integer.valueOf(-2).equals(QUERIES.globalTl().invoke(null))) {
				return null;
			}
			Object kind = QUERIES.kind().invoke(null, victim);
			if ("boss".equals(kind)) return Tier.HIGH;
			if ("leader".equals(kind)) return Tier.MIDDLE;
			if ("normal".equals(kind) || "eximus".equals(kind)) return Tier.LOW;
		} catch (ReflectiveOperationException | LinkageError exception) {
			if (!warned) {
				warned = true;
				SummyReliquary.LOGGER.warn("无法查询 Summy Threat 当前生物分级，使用 SR 静态掉落预设", exception);
			}
		}
		return null;
	}

	private static Queries findQueries() {
		try {
			Class<?> api = Class.forName("com.summy.threat.api.SummyThreatApi", false,
					SummyThreatDropCompat.class.getClassLoader());
			return new Queries(api.getMethod("tier"), api.getMethod("globalTl"), api.getMethod("kind", LivingEntity.class));
		} catch (ClassNotFoundException exception) {
			return null;
		} catch (NoSuchMethodException | LinkageError exception) {
			SummyReliquary.LOGGER.warn("当前 Summy Threat 缺少掉落分级查询接口，使用 SR 静态预设", exception);
			return null;
		}
	}
}
