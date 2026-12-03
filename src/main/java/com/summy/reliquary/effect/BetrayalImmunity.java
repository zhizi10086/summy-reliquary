package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/** 为模组提供背叛免疫的注册入口。 */
public final class BetrayalImmunity {
	private static final CopyOnWriteArrayList<Rule> RULES = new CopyOnWriteArrayList<>();
	private static final Set<ResourceLocation> WARNED = new HashSet<>();

	static {
		register(SummyReliquary.id("summy_threat/legendary_resistance"), mob -> mob.getPersistentData()
				.getBoolean("summy_threat:legendary_resistance_betrayal_immune"));
	}

	private record Rule(ResourceLocation id, Predicate<? super Mob> predicate) {
	}

	private BetrayalImmunity() {
	}

	/**
	 * 在模组初始化时使用自己的命名空间注册免疫判定。背叛在逻辑服务端实时求值，
	 * 任一判定返回 true 即免疫。判定应当只读、无阻塞，实体状态可随战斗变化。
	 *
	 * @return 注册成功时为 true，ID 已存在时为 false 并保留原判定
	 */
	public static synchronized boolean register(ResourceLocation id, Predicate<? super Mob> predicate) {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(predicate, "predicate");
		for (Rule rule : RULES) {
			if (rule.id().equals(id)) {
				return false;
			}
		}
		RULES.add(new Rule(id, predicate));
		return true;
	}

	static boolean isImmune(Mob mob) {
		for (Rule rule : RULES) {
			try {
				if (rule.predicate().test(mob)) {
					return true;
				}
			} catch (RuntimeException exception) {
				if (WARNED.add(rule.id())) {
					SummyReliquary.LOGGER.warn("背叛免疫判定 {} 执行失败", rule.id(), exception);
				}
			}
		}
		return false;
	}
}
