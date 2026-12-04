package com.summy.reliquary.effect;

import com.summy.reliquary.compat.HardcoreRevivalCompat;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.SummyThreatMeterCompat;
import com.summy.reliquary.compat.SummyThreatShieldCompat;
import com.summy.reliquary.config.ReliquaryConfig;
import net.minecraft.world.damagesource.DamageSource;
import com.summy.reliquary.mixin.LivingEntityDeathProtection;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 真伤限伤破除的统一落地出口。
 *
 * <p>第三方 Boss 可能在自身 {@code hurt()} 里把金额钳制或折算，而事件层无法拦截。
 * 按单次命中的生命与吸收损失补足数值限伤，并尊重事件取消、卓越护盾和不死保护。
 */
public final class TrueDamageLimits {
	private static final float MIN_SHORTFALL = 0.01F;
	private static final long LOG_INTERVAL_TICKS = 100L;
	private static final Map<LivingEntity, Long> LAST_LOG = new WeakHashMap<>();
	private static final ThreadLocal<Capture> ACTIVE = new ThreadLocal<>();

	private TrueDamageLimits() {
	}

	/**
	 * 对外 API：落地一次真伤并按配置补齐被第三方限伤削掉的差额。
	 *
	 * @return 原始 {@code target.hurt()} 的返回值；补差不会把 false 改成 true
	 */
	public static boolean hurt(LivingEntity target, DamageSource source, float damage) {
		if (target == null || source == null || damage <= 0.0F) {
			return false;
		}
		Capture capture = new Capture(ACTIVE.get(), target, source, damage);
		ACTIVE.set(capture);
		try {
			boolean landed = target.hurt(source, damage);
			float lostTotal = capture.lostBeforeTopUp();
			SacredVerdictTrace.recordHurtResult(target, landed, lostTotal);
			if (!landed || capture.protectedHit()) {
				return landed;
			}

			float intended = resolveIntended(damage, capture.observedAmount,
					!HolyLightEffect.isFixedDamageWithoutBonus(source));
			SacredVerdictTrace.recordIntended(intended, lostTotal);
			if (shouldTopUp(landed, intended, lostTotal, target instanceof Player,
					ReliquaryConfig.trueDamageIgnoresDamageLimits(),
					ReliquaryConfig.trueDamageLimitAffectsPlayers())) {
				SacredVerdictTrace.recordTopUpStart(target);
				float supplemented = applyTopUp(target, source, intended - lostTotal);
				SacredVerdictTrace.recordTopUpEnd(target, supplemented);
				if (supplemented > 0.0F) {
					logTopUp(target, source, damage, intended, lostTotal, supplemented);
				}
			}
			return true;
		} finally {
			if (capture.parent == null) {
				ACTIVE.remove();
			} else {
				ACTIVE.set(capture.parent);
				capture.reportToParent();
			}
		}
	}

	/**
	 * 结算一次真伤并抵消原版 hurt 写入的击退。
	 *
	 * <p>只恢复速度，不改伤害、无敌帧清理、受击动画或补差逻辑；伤害成功落地后再标记同步，
	 * 让客户端收到的是结算前速度而不是击退后的速度。
	 */
	public static boolean hurtWithoutKnockback(LivingEntity target, DamageSource source, float damage) {
		if (target == null || source == null || damage <= 0.0F) {
			return false;
		}
		Vec3 velocity = target.getDeltaMovement();
		boolean landed = hurt(target, source, damage);
		target.setDeltaMovement(velocity);
		if (landed) {
			target.hurtMarked = true;
		}
		return landed;
	}

	/** 在事件起始阶段记录本次事件对象，结算结束后读取最终取消状态。 */
	public static void captureHurtStart(LivingHurtEvent event) {
		Capture capture = matchingCapture(event.getEntity(), event.getSource());
		if (capture != null && capture.hurtEvent == null) {
			capture.hurtEvent = event;
		}
	}

	/** 记录本次伤害经过出伤乘区的最大金额。 */
	public static void capture(LivingHurtEvent event) {
		Capture capture = matchingCapture(event.getEntity(), event.getSource());
		if (capture != null && capture.hurtEvent == event && !event.isCanceled()) {
			capture.observedAmount = Math.max(capture.observedAmount, event.getAmount());
		}
	}

	/** 记录生命伤害阶段的护盾状态，覆盖受击过程中才生效的卓越盾。 */
	public static void captureDamageStart(LivingDamageEvent event) {
		Capture capture = matchingCapture(event.getEntity(), event.getSource());
		if (capture != null && capture.damageEvent == null) {
			capture.damageEvent = event;
			capture.shieldedHit = capture.shieldedHit || isEximusShieldActive(capture.target, capture.source);
		}
	}

	/** 原版受击已经触发不死保护时，结束这一笔伤害。 */
	public static void recordDeathProtection(LivingEntity target, DamageSource source) {
		Capture capture = matchingCapture(target, source);
		if (capture != null) {
			capture.deathProtected = true;
		}
	}

	private static Capture matchingCapture(LivingEntity target, DamageSource source) {
		Capture capture = ACTIVE.get();
		return capture != null && capture.target == target && capture.source == source ? capture : null;
	}

	private static boolean isEximusShieldActive(LivingEntity target, DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && SummyThreatShieldCompat.isActive(target);
	}

	/** 自检用纯函数：乘区后金额不高于基础值时仍以基础值为准。 */
	public static float resolveIntended(float baseDamage, float observedAmount) {
		return resolveIntended(baseDamage, observedAmount, true);
	}

	/** 固定真伤黑名单只使用调用方基础值；其它伤害仍取基础值与观察值的较大者。 */
	public static float resolveIntended(float baseDamage, float observedAmount,
			boolean allowObservedBonus) {
		return allowObservedBonus ? Math.max(baseDamage, observedAmount) : baseDamage;
	}

	/** 自检用纯函数：只判断是否应该补差，不修改实体。 */
	public static boolean shouldTopUp(boolean landed, float intended, float lostTotal,
			boolean isPlayer, boolean enabled, boolean affectsPlayers) {
		if (!landed || !enabled || intended <= 0.0F || lostTotal < 0.0F) {
			return false;
		}
		if (isPlayer && !affectsPlayers) {
			return false;
		}
		return intended - lostTotal > MIN_SHORTFALL;
	}

	/** 先消耗剩余吸收，再扣生命。补差致死时执行原版不死保护和原始伤源死亡结算。 */
	private static float applyTopUp(LivingEntity target, DamageSource source, float shortfall) {
		if (shortfall <= MIN_SHORTFALL || !target.isAlive()
				|| HardcoreRevivalCompat.bypassesReliquary(target, source)) {
			return 0.0F;
		}
		float absorptionBefore = target.getAbsorptionAmount();
		float absorptionUsed = Math.min(absorptionBefore, shortfall);
		if (absorptionUsed > 0.0F) {
			target.setAbsorptionAmount(absorptionBefore - absorptionUsed);
			absorptionUsed = Math.max(0.0F, absorptionBefore - target.getAbsorptionAmount());
		}
		float healthBefore = target.getHealth();
		float healthUsed = Math.min(healthBefore, shortfall - absorptionUsed);
		if (healthUsed > 0.0F) {
			target.setHealth(healthBefore - healthUsed);
			healthUsed = Math.max(0.0F, healthBefore - target.getHealth());
			boolean shouldDie = target.getHealth() <= 0.0F
					&& (!(target instanceof LivingEntityDeathProtection protection)
							|| !protection.summyReliquary$checkTotemDeathProtection(source));
			// 图腾恢复视为治疗，计量保留图腾生效前实际扣除的生命。
			SummyThreatMeterCompat.recordHealthDamage(target, source, healthUsed);
			if (shouldDie) {
				target.die(source);
			}
		}
		ShadowStrikes.afterTopUp(target, source, absorptionUsed + healthUsed);
		return absorptionUsed + healthUsed;
	}

	private static void logTopUp(LivingEntity target, DamageSource source, float baseDamage,
			float intended, float actual, float supplemented) {
		long now = target.level().getGameTime();
		Long last = LAST_LOG.get(target);
		if (last != null && now - last < LOG_INTERVAL_TICKS) {
			return;
		}
		LAST_LOG.put(target, now);
		SummyReliquary.LOGGER.info(
				"真伤补差：目标 {}、基础 {}、乘区后应得 {}、实际 {}、补 {}（{}）",
				target.getName().getString(), baseDamage, intended, actual, supplemented,
				HolyLightEffect.typeId(source));
	}

	private static final class Capture {
		private final Capture parent;
		private final LivingEntity target;
		private final DamageSource source;
		private final float healthBefore;
		private final float absorptionBefore;
		private float observedAmount;
		private LivingHurtEvent hurtEvent;
		private LivingDamageEvent damageEvent;
		private boolean shieldedHit;
		private float nestedHealthLoss;
		private float nestedAbsorptionLoss;
		private boolean deathProtected;

		private Capture(Capture parent, LivingEntity target, DamageSource source, float damage) {
			this.parent = parent;
			this.target = target;
			this.source = source;
			this.healthBefore = target.getHealth();
			this.absorptionBefore = target.getAbsorptionAmount();
			this.observedAmount = damage;
			this.shieldedHit = isEximusShieldActive(target, source);
		}

		private boolean protectedHit() {
			// 破盾会清掉盾值，原版吸收又可能让盾值完全不变。整笔命中都应保留护盾优先级。
			return deathProtected || hurtEvent != null && hurtEvent.isCanceled()
					|| damageEvent != null && damageEvent.isCanceled()
					|| shieldedHit || isEximusShieldActive(target, source);
		}

		private float lostBeforeTopUp() {
			return Math.max(0.0F, healthBefore - target.getHealth() - nestedHealthLoss)
					+ Math.max(0.0F, absorptionBefore - target.getAbsorptionAmount() - nestedAbsorptionLoss);
		}

		private void reportToParent() {
			// 只记给首个同目标的父命中。该父命中结束时会连同自身变化一并向上报告。
			for (Capture outer = parent; outer != null; outer = outer.parent) {
				if (outer.target == target) {
					outer.nestedHealthLoss += healthBefore - target.getHealth();
					outer.nestedAbsorptionLoss += absorptionBefore - target.getAbsorptionAmount();
					return;
				}
			}
		}
	}
}
