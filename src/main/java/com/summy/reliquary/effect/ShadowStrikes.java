package com.summy.reliquary.effect;

import com.summy.reliquary.ReliquaryEvents;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.BetterCombatMelee;
import com.summy.reliquary.compat.EnchantmentReforgedCompat;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.compat.SummyThreatShieldCompat;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** 一笔攻击内分别记录前置资格、隐身倍率与实际承伤。 */
public final class ShadowStrikes {
	private static final TagKey<DamageType> PASSIVE = TagKey.create(Registries.DAMAGE_TYPE,
			SummyReliquary.id("shadow_passive"));
	private static final TagKey<DamageType> NO_MULTIPLIER = TagKey.create(Registries.DAMAGE_TYPE,
			SummyReliquary.id("shadow_no_multiplier"));
	private static final ThreadLocal<Hit> CURRENT = new ThreadLocal<>();
	private static final ThreadLocal<Slash> SLASH = new ThreadLocal<>();

	private ShadowStrikes() {
	}

	public static Hit begin(LivingEntity target, DamageSource source, float amount) {
		if (target.level().isClientSide()) {
			return null;
		}
		Hit parent = CURRENT.get();
		Slash slash = SLASH.get();
		boolean linkedDamage = slash != null && (slash.target != target || slash.source != source || slash.entered);
		if (linkedDamage) {
			slash = null;
		} else if (slash != null) {
			slash.entered = true;
		}
		ServerPlayer player = source.getEntity() instanceof ServerPlayer attacker && attacker != target
				? attacker : null;
		if (player == null || linkedDamage || !Float.isFinite(amount) || amount <= 0 || source.is(PASSIVE)
				|| HardcoreRevivalCompat.isKnockedOut(player) || player.isAlliedTo(target)
				|| (target instanceof ServerPlayer victim && !player.canHarmPlayer(victim))
				|| (source.getDirectEntity() == player && !BetterCombatMelee.allowed(player, target, source))) {
			player = null;
		}
		boolean robe = player != null && DemonShadow.robeHidden(player);
		boolean multiplier = player != null && (slash == null || !slash.finisher) && !source.is(NO_MULTIPLIER) && PlayerFlags.isDemon(player)
				&& (robe || ShadowDash.isActive(player))
				&& !HolyLightEffect.isFixedDamageWithoutBonus(source) && !HolyLightEffect.isExactDamage(source)
				&& CurioHelper.wears(player, SummyReliquary.PENTAGRAM.get());
		if (parent == null && slash == null && !robe && !multiplier) {
			return null;
		}
		for (Hit ancestor = parent; ancestor != null; ancestor = ancestor.parent) {
			if (ancestor.target == target && ancestor.watchLoss && ancestor.suspended++ == 0) {
				ancestor.sample();
			}
		}
		Hit hit = new Hit(parent, target, source, player, slash, robe, multiplier, amount);
		CURRENT.set(hit);
		return hit;
	}

	public static float beforeCooldown(LivingEntity target, DamageSource source, float amount) {
		Hit hit = matching(target, source);
		if (hit == null || hit.player == null || hit.qualified || !Float.isFinite(amount) || amount <= 0.0F || immune(target, source)) {
			return amount;
		}
		hit.qualified = true;
		if (hit.slash != null && !hit.slash.finisher) {
			ShadowDash.recordQualifiedSlash(hit.player, target);
		}
		if (hit.multiplier && (DemonShadow.robeHidden(hit.player) || ShadowDash.isActive(hit.player))) {
			hit.calledMultiplier = true;
			hit.shadowMultiplier = (float) ReliquaryConfig.pentagramShadowMultiplier();
			return amount * hit.shadowMultiplier;
		}
		return amount;
	}

	private static boolean immune(LivingEntity target, DamageSource source) {
		if (HardcoreRevivalCompat.bypassesReliquary(target, source) || SummyThreatShieldCompat.isGuarded(target)) {
			return true;
		}
		if (!(target instanceof ServerPlayer player)) {
			return false;
		}
		return ShadowDash.isInvulnerable(player) || Abaddon.isGuarded(player) || Godhead.isGuarded(player)
				|| DeathImmunity.isGuarded(player) || LifeDeath.isGuarded(player, source)
				|| (ReliquaryEvents.isDemonFireImmune(player) && source.is(DamageTypeTags.IS_FIRE))
				|| (AttributeManager.hasGrantedFlight(player) && source.is(DamageTypeTags.IS_FALL))
				|| Godhead.isEnvironmentImmune(player, source)
				|| (!LifeDeath.shieldSuppressed(player) && ((ReliquaryConfig.enableHolyMantle() && HolyMantle.isGuarded(player))
						|| SoulShield.isGuarded(player) || DemonPact.isGuarded(player)));
	}

	public static void end(Hit hit, boolean completed) {
		if (hit == null) {
			return;
		}
		if (hit.parent == null) {
			CURRENT.remove();
		} else {
			CURRENT.set(hit.parent);
		}
		for (Hit ancestor = hit.parent; ancestor != null; ancestor = ancestor.parent) {
			if (ancestor.target == hit.target && ancestor.watchLoss && --ancestor.suspended == 0) {
				ancestor.snapshot();
			}
		}
		if (completed && hit.qualified && hit.watchLoss) {
			hit.sample();
			if (hit.stackEligible) {
				float outgoing = Float.isNaN(hit.outgoingMultiplier)
						? ReliquaryEvents.previewOrdinarySlash(hit.player, hit.target, hit.source, hit.strikeAmount)
						: hit.strikeAmount * hit.outgoingMultiplier;
				ShadowDash.recordOrdinaryDamage(hit.player, outgoing * hit.shadowMultiplier, hit.lost);
			}
			if (hit.robe && (hit.calledMultiplier || hit.lost)) {
				breakRobe(hit.player, hit.target, hit.slash);
			}
		}
	}

	/** 单独记出伤乘区，排除原版无敌帧差额、目标减伤和附带命中。 */
	public static void recordOutgoing(LivingEntity target, DamageSource source, float before, float after) {
		Hit hit = matching(target, source);
		if (hit != null && hit.stackEligible && before > 0.0F && Float.isFinite(after) && after >= 0.0F) {
			hit.outgoingMultiplier = after / before;
		}
	}


	/** 最终扣血已通过伤害事件。训练假人会显示这笔数值并保留生命。 */
	public static void recordHealthWrite(LivingEntity target, DamageSource source, float health) {
		Hit hit = matching(target, source);
		if (hit != null && hit.stackEligible && health < target.getHealth()) {
			hit.lost = true;
		}
	}

	/** 在图腾恢复生命与吸收之前留住本笔已经发生的损失。 */
	public static void beforeTotem(LivingEntity target, DamageSource source) {
		Hit hit = matching(target, source);
		if (hit != null && hit.watchLoss && hit.qualified) {
			hit.sample();
		}
	}

	/** 真伤补差在原版调用返回后发生，按已经实际结算的部分单独通知。 */
	static void afterTopUp(LivingEntity target, DamageSource source, float amount) {
		if (amount > 0.0F && source.getEntity() instanceof ServerPlayer player && player != target
				&& SLASH.get() == null && !source.is(PASSIVE) && !player.isAlliedTo(target) && (source.getDirectEntity() != player || BetterCombatMelee.allowed(player, target, source))
				&& (!(target instanceof ServerPlayer victim) || player.canHarmPlayer(victim)) && DemonShadow.robeHidden(player)) {
			breakRobe(player, target, null);
		}
	}

	private static void breakRobe(ServerPlayer player, LivingEntity target, Slash slash) {
		if (slash != null && ShadowDash.deferRobeBreak(player)) {
			return;
		}
		if (DemonShadow.robeHidden(player)) {
			DemonShadow.breakRobe(player, target);
		}
	}

	static Slash beginSlash(LivingEntity target, DamageSource source, boolean finisher) {
		Slash previous = SLASH.get();
		SLASH.set(new Slash(target, source, finisher));
		return previous;
	}

	static void endSlash(Slash previous) {
		if (previous == null) {
			SLASH.remove();
		} else {
			SLASH.set(previous);
		}
	}

	public static boolean finisher(LivingEntity target, DamageSource source) {
		Hit hit = matching(target, source);
		return hit != null && hit.slash != null && hit.slash.finisher;
	}

	static boolean finisher() {
		Slash slash = SLASH.get();
		return slash != null && slash.finisher;
	}

	private static Hit matching(LivingEntity target, DamageSource source) {
		Hit hit = CURRENT.get();
		return hit != null && hit.target == target && hit.source == source ? hit : null;
	}

	// SE 的命中后补刀可能复用同一个伤害源，只认首个主斩击。
	static final class Slash {
		private final LivingEntity target;
		private final DamageSource source;
		private final boolean finisher;
		private boolean entered;

		private Slash(LivingEntity target, DamageSource source, boolean finisher) {
			this.target = target;
			this.source = source;
			this.finisher = finisher;
		}
	}

	public static final class Hit {
		private final Hit parent;
		private final LivingEntity target;
		private final DamageSource source;
		private final ServerPlayer player;
		private final Slash slash;
		private final boolean robe;
		private final boolean multiplier;
		private final boolean stackEligible;
		private final boolean watchLoss;
		private final float strikeAmount;
		private float shadowMultiplier = 1.0F;
		private float outgoingMultiplier = Float.NaN;
		private boolean qualified;
		private boolean calledMultiplier;
		private boolean lost;
		private int suspended;
		private float health;
		private float absorption;
		private double shield;
		private double soul;
		private int black;
		private double debt;

		private Hit(Hit parent, LivingEntity target, DamageSource source, ServerPlayer player, Slash slash,
				boolean robe, boolean multiplier, float amount) {
			this.parent = parent;
			this.target = target;
			this.source = source;
			this.player = player;
			this.slash = slash;
			this.robe = robe;
			this.multiplier = multiplier;
			this.stackEligible = player != null && slash != null && !slash.finisher;
			this.watchLoss = robe || stackEligible;
			// SE 近战乘区已在调用 hurt 前结算，死神祝福·受伤侧不带入累计值。
			this.strikeAmount = stackEligible
					? amount * EnchantmentReforgedCompat.shadowSlashDeathsBlessing(player, source) : 0.0F;
			if (watchLoss) {
				snapshot();
			}
		}

		private void snapshot() {
			health = target.getHealth();
			absorption = target.getAbsorptionAmount();
			shield = SummyThreatShieldCompat.isActive(target) ? SummyThreatShieldCompat.current(target) : 0.0D;
			soul = SoulShield.points(target);
			black = DemonPact.blackHeartPoints(target);
			debt = BloodDebtAltar.shield(target);
		}

		private void sample() {
			lost |= target.getHealth() < health || target.getAbsorptionAmount() < absorption
					|| (shield > 0.0D && SummyThreatShieldCompat.current(target) < shield)
					|| SoulShield.points(target) < soul || DemonPact.blackHeartPoints(target) < black
					|| BloodDebtAltar.shield(target) < debt;
		}
	}
}
