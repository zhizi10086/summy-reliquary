package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/**
 * 「复仇之魂」（1.6.2）：加护栏的恶魔侧饰品。
 *
 * <p>佩戴时**每秒**对半径内与神性光环同口径的敌人造成固定点数的**狱火伤害**。
 * 伤害类型 {@code summy-reliquary:hellfire} 写进原版 {@code bypasses_armor} 标签 =
 * 无视护甲、保护与抗性照常生效、清无敌帧；并列入"本模组特效伤害"名单，
 * 定值真伤的增伤开关可放行正面全伤害乘区。此伤害不会触发契约吸血。
 */
public final class VengefulSpirit {
	public static final int RING_POINTS = 6;

	public interface RangeState {
		float summyReliquary$vengefulRadius();
		void summyReliquary$vengefulRadius(float radius);
	}

	private VengefulSpirit() {
	}

	/** 是否佩戴着复仇之魂 */
	public static boolean wears(LivingEntity entity) {
		return entity != null && CurioHelper.wears(entity, SummyReliquary.VENGEFUL_SPIRIT.get());
	}

	/**
	 * 生效半径（格）：1.6.7 起同时佩戴「硫磺火」时用配置里的更大半径（默认 3 → 4）。
	 *
	 * <p>伤害与客户端火环共用服务端半径。
	 */
	public static double effectiveRadius(LivingEntity entity) {
		// 1.6.8：佩戴亚巴顿时优先取更高的一档
		if (entity != null && Abaddon.wears(entity)) {
			return ReliquaryConfig.vengefulHellfireRadiusAbaddon();
		}
		if (entity != null && CurioHelper.wears(entity, SummyReliquary.BRIMSTONE.get())) {
			return ReliquaryConfig.vengefulHellfireRadiusBrimstone();
		}
		return ReliquaryConfig.vengefulHellfireRadius();
	}

	/** 服务端每秒：对半径内的敌人结算一次狱火伤害 */
	public static void tick(ServerPlayer player) {
		if (!wears(player)) {
			return;
		}
		double damage = ReliquaryConfig.vengefulHellfireDamage();
		if (damage <= 0.0D) {
			return;
		}
		ServerLevel level = player.serverLevel();
		double radius = effectiveRadius(player);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
				player.getBoundingBox().inflate(radius),
				entity -> Godhead.isAuraTarget(player, entity))) {
			if (target.distanceTo(player) > radius) {
				continue;
			}
			applyHellfire(level, player, target, (float) damage);
		}
	}

	/** 服务端同步绘制半径，倒地或摘下饰品时清空。 */
	public static void updateRange(ServerPlayer player, boolean knockedOut) {
		float radius = !knockedOut && player.isAlive() && wears(player) ? (float) effectiveRadius(player) : 0.0F;
		((RangeState) player).summyReliquary$vengefulRadius(radius);
	}

	/** 火环每刻逆时针旋转 1.5 度。 */
	public static double ringPhase(double gameTime) {
		return -(gameTime % 240.0D) * Math.PI / 120.0D;
	}

	/** 落地一次狱火伤害（清无敌帧、无视护甲） */
	public static void applyHellfire(ServerLevel level, ServerPlayer attacker, LivingEntity target, float damage) {
		if (damage <= 0.0F) {
			return;
		}
		target.invulnerableTime = 0;
		TrueDamageLimits.hurtWithoutKnockback(target, hellfireSource(level, attacker), damage);
	}

	/** 狱火伤害源（数据包缺失时退回原版魔法伤害，避免抛异常） */
	private static DamageSource hellfireSource(ServerLevel level, ServerPlayer attacker) {
		var registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
		ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE,
				SummyReliquary.id("hellfire"));
		var holder = registry.getHolder(key).orElse(null);
		if (holder == null) {
			return level.damageSources().magic();
		}
		return new DamageSource(holder, attacker, attacker);
	}
}
