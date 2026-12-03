package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.entity.ThrownSpear;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 「圣光」的命中判定与结算（1.5.4）。
 *
 * <p>规则：佩戴圣光的玩家**命中时**（近战或箭矢/投掷物）按几率召唤圣光，对目标造成
 * 「本次命中在各类倍率算完、减伤之前」的伤害 × 配置百分比。
 *
 * <p>多段处理（同一 tick + 同一攻击者 + 同一目标）：
 * <ul>
 *     <li>段的伤害类型与 directEntity 与当前这次攻击**相同** → 视为**新的一次攻击**（各自掷点）——
 *     对应「出其不意」那种同源再打一次；</li>
 *     <li>类型**不同** → **累加**进当前这次攻击的基准 —— 对应「魔剑」那种同一击的追加段。</li>
 * </ul>
 *
 * <p>时机：在 {@code LivingIncomingDamageEvent} 的 LOWEST 优先级记录（各类倍率之后、目标减伤之前），
 * 服务端 tick 结束时统一掷点结算；落地前清无敌帧，所以**无视无敌帧**。
 *
 * <p><b>两条独立通道</b>（1.7.9）：饰品位（圣光 / 圣光 + 神性 → 15% / 25%）与
 * **手持圣光短矛**的攻击（固定 {@code [holy_light] holy_light_chance_percent_spear}，默认 10%）
 * 各自提供触发概率，同一次命中最多只落一道光柱。
 */
public final class HolyLightEffect {
	/** 光柱重画时长（tick）：3 = 0.15 秒，短促有力 */
	private static final int COLUMN_LINGER_TICKS = 3;
	/** 光柱每点每 tick 的颗数 */
	private static final int COLUMN_PARTICLES_PER_POINT = 2;
	/** 光柱步距（格/点）：0.125 → 每格 8 个点 */
	private static final double COLUMN_STEP = 0.125D;
	/** 光柱起点相对碰撞箱顶部的高度差（格） */
	private static final double COLUMN_TOP_LIFT = 7.0D;
	/** 爆发环颗数（与救恩同款，另加 1 颗 FLASH） */
	private static final int BURST_RING = 8;

	/** 本模组的两种神性伤害（不参与记录，避免自我循环） */
	private static final String HOLY_LIGHT_ID = "summy-reliquary.holy_light";
	/** 1.7.9：炽天使之枪投掷的「落点圣光爆发」——独立真伤类型，不吃抗性 / 保护 / 倍率 */
	private static final String HOLY_LIGHT_BURST_ID = "summy-reliquary.holy_light_burst";
	/**
	 * 1.7.10：金刀片投掷的专属物理伤害。
	 *
	 * <p>它**不是**真伤（护甲 / 保护 / 抗性照常减免），但按需求"不享受任何加成"，
	 * 所以同样进下面两张排除表 —— 七罪 / 七德 / 圣心 / 神性 / 契约乘区、伯列恒、思想、王冠分档、
	 * 狱火叠层、圣光 proc、契约吸血全部不参与。
	 */
	private static final String GOLDEN_RAZOR_ID = "summy-reliquary.golden_razor";
	private static final String REVELATION_ID = "summy-reliquary.revelation_light";
	/** 撒旦圣经的黑心碎裂（1.6.1）：同样属于"本模组的特效伤害" */
	private static final String PACT_SHATTER_ID = "summy-reliquary.pact_shatter";
	/** 复仇之魂的狱火（1.6.2）：同属"本模组的特效伤害" */
	private static final String HELLFIRE_ID = "summy-reliquary.hellfire";

	/** 1.6.4：硫磺火的「恶魔之焰」（真伤）——同样属于本模组特效伤害 */
	private static final String DEMON_FLAME_ID = "summy-reliquary.demon_flame";

	/** 1.6.4：神性光环的独立真伤类型（死亡文本沿用圣光那条） */
	private static final String GODHEAD_AURA_ID = "summy-reliquary.godhead_aura";

	/** 1.6.8：亚巴顿「恶魔光环」的独立真伤类型（有自己的死亡文本） */
	private static final String ABYSS_AURA_ID = "summy-reliquary.abyss_aura";

	/** 1.6.4：契约献祭的真伤类型 */
	private static final String SACRIFICE_ID = "summy-reliquary.sacrifice";

	/** 1.8.6：献祭匕首自身那 4 点自损的真伤类型 */
	private static final String SACRIFICE_SELF_ID = "summy-reliquary.sacrifice_self";
	/** 2.3：誓约饰品的特效伤害（神圣裁决拆成默认施法、增伤施法和被动附伤三种）。 */
	private static final String SACRED_VERDICT_ID = "summy-reliquary.sacred_verdict";
	private static final String SACRED_VERDICT_EMPOWERED_ID =
			"summy-reliquary.sacred_verdict_empowered";
	private static final String SACRED_VERDICT_BONUS_ID = "summy-reliquary.sacred_verdict_bonus";
	private static final String DIVINE_INTERVENTION_REFLECT_ID =
			"summy-reliquary.divine_intervention_reflect";
	private static final String BLOOD_DEBT_ID = "summy-reliquary.blood_debt";
	private static final String HEX_TRANSFER_ID = "summy-reliquary.hex_transfer";
	/** 扩展模组登记的固定真伤：可以破限伤，但永远不吃正面出伤乘区。 */
	private static final TagKey<DamageType> FIXED_TRUE_DAMAGE_NO_BONUS = TagKey.create(
			Registries.DAMAGE_TYPE, SummyReliquary.id("fixed_true_damage_no_bonus"));

	/** 还没结算的攻击（同一 tick 内累积） */
	private static final List<Attack> PENDING = new ArrayList<>();
	/** 还在重画的光柱 */
	private static final List<Column> COLUMNS = new ArrayList<>();

	/** 自检用：强制掷点结果（null = 正常随机） */
	private static Boolean forcedRoll = null;
	/** 自检用：命中次数 / 最近一次伤害 */
	private static int triggerCount;
	private static float lastDamage;

	private HolyLightEffect() {
	}

	/** 一次攻击（同一 tick + 同一攻击者 + 同一目标）的累积 */
	private static final class Attack {
		private final UUID attacker;
		private final UUID target;
		private final long tick;
		private final ServerLevel level;
		private final Vec3 from;
		private final Vec3 to;
		/** 首段的伤害类型 id 与直接来源（用来判断"同源重复"还是"不同类型追加"） */
		private final String msgId;
		private final Entity direct;
		private float baseline;
		/** 饰品位（圣光 / 圣光 + 神性）的触发通道 */
		private boolean ornament;
		/** 圣光短矛武器位的触发通道（1.7.9） */
		private boolean weapon;

		private Attack(ServerPlayer attacker, LivingEntity target, long tick, String msgId, Entity direct,
				float baseline, boolean ornament, boolean weapon) {
			this.attacker = attacker.getUUID();
			this.target = target.getUUID();
			this.tick = tick;
			this.level = attacker.serverLevel();
			this.from = columnTop(target);
			this.to = columnBottom(target);
			this.msgId = msgId;
			this.direct = direct;
			this.baseline = baseline;
			this.ornament = ornament;
			this.weapon = weapon;
		}
	}

	/** 一条还在重画的光柱 */
	private static final class Column {
		private final ServerLevel level;
		private final UUID target;
		private Vec3 from;
		private Vec3 to;
		private final long endTick;

		private Column(ServerLevel level, UUID target, Vec3 from, Vec3 to, long endTick) {
			this.level = level;
			this.target = target;
			this.from = from;
			this.to = to;
			this.endTick = endTick;
		}
	}

	/**
	 * 记录一次命中（{@code LivingIncomingDamageEvent}，LOWEST 优先级：各类倍率已算完、还没减伤）。
	 */
	public static void record(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || !ReliquaryConfig.enableHolyLight()) {
			return;
		}
		DamageSource source = event.getSource();
		ServerPlayer attacker = attackerOf(source);
		if (attacker == null || attacker == event.getEntity() || isDivine(source)
				|| ThrownSpear.isResolvingImpact(attacker)) {
			return;
		}
		// 两条独立通道：饰品位（圣光 / 圣光 + 神性）与"手持圣光短矛且达标"的武器位
		boolean ornament = CurioHelper.wears(attacker, SummyReliquary.HOLY_LIGHT.get());
		boolean weapon = WeaponGates.holySpearProc(attacker);
		if (!ornament && !weapon) {
			return;
		}
		float amount = event.getAmount();
		if (amount <= 0.0F) {
			return;
		}
		long tick = now(attacker.getServer());
		LivingEntity target = event.getEntity();
		Attack last = PENDING.isEmpty() ? null : PENDING.get(PENDING.size() - 1);
		if (last != null && last.attacker.equals(attacker.getUUID()) && last.target.equals(target.getUUID())
				&& last.level == attacker.serverLevel() && last.tick == tick) {
			if (last.msgId.equals(source.getMsgId()) && last.direct == source.getDirectEntity()) {
				// 同源重复（例如 SE「出其不意」的第二击）＝ 新的一次攻击，单独掷点
				PENDING.add(new Attack(attacker, target, tick, source.getMsgId(),
						source.getDirectEntity(), amount, ornament, weapon));
			} else {
				// 不同类型的追加段（例如 SE「魔剑」的 indirect_magic）＝ 累加进当前这次攻击
				last.baseline += amount;
				last.ornament |= ornament;
				last.weapon |= weapon;
			}
		} else {
			PENDING.add(new Attack(attacker, target, tick, source.getMsgId(),
					source.getDirectEntity(), amount, ornament, weapon));
		}
	}

	/** 服务端每 tick：先结算本 tick 记录的攻击，再重画还没过期的光柱 */
	public static void tickServer(MinecraftServer server) {
		long nowTick = now(server);
		settle(server, nowTick);
		redraw(nowTick);
	}

	/** 掷点并结算（每个攻击实例一次） */
	private static void settle(MinecraftServer server, long nowTick) {
		if (PENDING.isEmpty()) {
			return;
		}
		List<Attack> batch = new ArrayList<>(PENDING);
		PENDING.clear();
		for (Attack attack : batch) {
			ServerPlayer attacker = server.getPlayerList().getPlayer(attack.attacker);
			if (attacker == null || attacker.serverLevel() != attack.level) {
				continue;
			}
			float damage = attack.baseline * ReliquaryConfig.holyLightDamagePercent() / 100.0F;
			if (damage <= 0.0F) {
				continue;
			}
			float chance = combinedChance(
					attack.weapon ? ReliquaryConfig.holyLightChancePercentSpear() : 0,
					attack.ornament ? Synergies.holyLightChancePercent(attacker) : 0);
			if (rollPercent(attacker, chance)) {
				applyHolyLight(attack, attacker, damage, nowTick);
			}
		}
	}

	private static float combinedChance(int weapon, int ornament) {
		return weapon + (100 - weapon) * ornament / 100.0F;
	}

	/** 投矛的两路概率随同一次落点结算。 */
	public static boolean rollSpearImpact(ServerPlayer attacker) {
		int ornament = CurioHelper.wears(attacker, SummyReliquary.HOLY_LIGHT.get())
				? Synergies.holyLightChancePercent(attacker) : 0;
		return ReliquaryConfig.enableHolyLight()
				&& rollPercent(attacker, combinedChance(ReliquaryConfig.holyLightChancePercentSpear(), ornament));
	}

	/** 对主目标使用完整伤害，余波只命中附近符合资格的次目标。 */
	private static void applyHolyLight(Attack attack, ServerPlayer attacker, float damage, long nowTick) {
		ServerLevel level = attack.level;
		Entity entity = level.getEntity(attack.target);
		LivingEntity primary = entity instanceof LivingEntity living && living.isAlive() ? living : null;
		Vec3 top = primary != null ? columnTop(primary) : attack.from;
		Vec3 center = primary != null ? columnBottom(primary) : attack.to;
		double radius = ReliquaryConfig.holyLightRadius();
		float secondaryDamage = damage * ReliquaryConfig.holyLightSecondaryPercent() / 100.0F;
		DamageSource source = holyLightSource(level, attacker);

		triggerCount++;
		lastDamage = damage;
		if (primary != null) {
			hurt(primary, source, damage);
		}
		if (radius > 0 && secondaryDamage > 0) {
			AABB area = new AABB(center, center).inflate(radius);
			for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, area,
					target -> !target.getUUID().equals(attack.target) && !attacker.isAlliedTo(target)
							&& Godhead.isAuraTarget(attacker, target))) {
				if (nearby.getBoundingBox().distanceToSqr(center) <= radius * radius) {
					hurt(nearby, source, secondaryDamage);
				}
			}
		}
		spawnColumn(level, attack.target, top, center, nowTick + COLUMN_LINGER_TICKS);
	}

	private static void hurt(LivingEntity target, DamageSource source, float damage) {
		target.invulnerableTime = 0;
		TrueDamageLimits.hurt(target, source, damage);
	}

	private static DamageSource holyLightSource(ServerLevel level, ServerPlayer attacker) {
		var registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
		ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, SummyReliquary.id("holy_light"));
		// 兜底：数据包缺失（例如手动删掉了 damage_type 文件）时退回原版魔法伤害，避免抛异常
		var holder = registry.getHolder(key).orElse(null);
		if (holder == null) {
			return level.damageSources().magic();
		}
		return new DamageSource(holder, attacker, attacker);
	}

	/** 掷点：自检可用 {@link #setForcedRoll} 强制结果 */
	private static boolean rollPercent(ServerPlayer attacker, float chancePercent) {
		if (forcedRoll != null) {
			return forcedRoll;
		}
		// 1.6.10：神性 + 圣光同时佩戴时用联动几率（配置见 [holy_light]）
		return attacker.getRandom().nextFloat() * 100.0F < chancePercent;
	}

	// ==================== 光柱与爆发 ====================

	private static void spawnColumn(ServerLevel level, UUID target, Vec3 from, Vec3 to, long endTick) {
		drawColumn(level, from, to);
		// 爆发：与救恩完全相同的"8 颗环绕 + 1 颗 FLASH"，位置改到目标碰撞箱底部
		spawnBurst(level, to);
		COLUMNS.add(new Column(level, target, from, to, endTick));
	}

	/** 光柱起点：目标碰撞箱顶部 + 7 格 */
	private static Vec3 columnTop(LivingEntity target) {
		return new Vec3(target.getX(), target.getBoundingBox().maxY + COLUMN_TOP_LIFT, target.getZ());
	}

	/** 光柱终点：目标碰撞箱底部 */
	private static Vec3 columnBottom(LivingEntity target) {
		return new Vec3(target.getX(), target.getBoundingBox().minY, target.getZ());
	}

	private static void drawColumn(ServerLevel level, Vec3 from, Vec3 to) {
		int steps = (int) Math.max(1.0D, from.distanceTo(to) / COLUMN_STEP);
		for (int index = 0; index <= steps; index++) {
			Vec3 point = from.lerp(to, index / (double) steps);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z,
					COLUMN_PARTICLES_PER_POINT, 0.02D, 0.02D, 0.02D, 0.0D);
		}
	}

	private static void spawnBurst(ServerLevel level, Vec3 center) {
		for (int index = 0; index < BURST_RING; index++) {
			double angle = Math.PI * 2.0D * index / BURST_RING;
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(angle) * 0.6D, center.y,
					center.z + Math.sin(angle) * 0.6D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
		}
		level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
	}

	/** 重画还没过期的光柱；目标还活着就按当前碰撞箱重算两端 */
	private static void redraw(long nowTick) {
		if (COLUMNS.isEmpty()) {
			return;
		}
		COLUMNS.removeIf(column -> {
			if (nowTick > column.endTick) {
				return true;
			}
			Entity entity = column.level.getEntity(column.target);
			if (entity instanceof LivingEntity living && living.isAlive()) {
				column.from = columnTop(living);
				column.to = columnBottom(living);
			}
			drawColumn(column.level, column.from, column.to);
			return false;
		});
	}

	// ==================== 工具 ====================

	/** 只认近战与箭矢/投掷物：返回"这次攻击的玩家"，否则 null */
	private static ServerPlayer attackerOf(DamageSource source) {
		Entity direct = source.getDirectEntity();
		if (direct instanceof ServerPlayer player) {
			return player;
		}
		if (direct instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer player) {
			return player;
		}
		return null;
	}

	/**
	 * 是否是本模组的**特效伤害**（圣光 / 启示之光 / 黑心碎裂 / 狱火 / 恶魔之焰）：不参与记录、不吃七罪七德与最终倍率、
	 * 也不触发契约的生命吸取，避免"自家特效被当成玩家近战命中"重复结算。
	 */
	public static boolean isDivine(DamageSource source) {
		String id = typeId(source);
		return HOLY_LIGHT_ID.equals(id) || HOLY_LIGHT_BURST_ID.equals(id) || GOLDEN_RAZOR_ID.equals(id)
				|| REVELATION_ID.equals(id) || PACT_SHATTER_ID.equals(id) || HELLFIRE_ID.equals(id)
				|| DEMON_FLAME_ID.equals(id) || ABYSS_AURA_ID.equals(id)
				|| isSacredVerdictId(id) || DIVINE_INTERVENTION_REFLECT_ID.equals(id)
				|| BLOOD_DEBT_ID.equals(id) || HEX_TRANSFER_ID.equals(id);
	}

	/** 2.3：誓约新增的四类伤害，供旧效果显式排除。 */
	public static boolean isCovenantEffect(DamageSource source) {
		String id = typeId(source);
		return isSacredVerdictId(id) || DIVINE_INTERVENTION_REFLECT_ID.equals(id)
				|| BLOOD_DEBT_ID.equals(id) || HEX_TRANSFER_ID.equals(id);
	}

	/** 三种神圣裁决伤害：施法、施法增伤版、被动百分比附伤。 */
	public static boolean isSacredVerdictDamage(DamageSource source) {
		return isSacredVerdictId(typeId(source));
	}

	/** 该伤害是否由扩展模组登记为“只破限伤、不吃正面增伤”的固定真伤。 */
	public static boolean isFixedDamageWithoutBonus(DamageSource source) {
		return source != null && source.is(FIXED_TRUE_DAMAGE_NO_BONUS);
	}

	/**
	 * 1.6.4：默认**金额必须分毫不差**的本模组真伤（启示之光 / 神性光环 / 献祭 / 恶魔之焰）。
	 *
	 * <p>这些伤害的数值由配置直接给定（7 点 / 2 点 / 10000 点 / 6 点），默认不允许被
	 * 「伯列恒之星：造成伤害 +20%」这类**加伤**改写。2.17 起可由
	 * {@code [combat] exact_damage_gets_multiplier} 显式开启正面全伤害乘区。
	 */
	public static boolean isExactDamage(DamageSource source) {
		String id = typeId(source);
		return HOLY_LIGHT_BURST_ID.equals(id) || GOLDEN_RAZOR_ID.equals(id) || REVELATION_ID.equals(id)
				|| GODHEAD_AURA_ID.equals(id) || SACRIFICE_ID.equals(id) || DEMON_FLAME_ID.equals(id)
				|| ABYSS_AURA_ID.equals(id) || SACRED_VERDICT_EMPOWERED_ID.equals(id);
	}

	/**
	 * 2.0.0 / 2.17：该伤害是否允许吃玩家的出伤乘区。
	 *
	 * <p>普通伤害照常放行；纯 isDivine 永远排除；同时落在 isDivine 与 isExactDamage 的伤害
	 * 按“精确名单优先”处理，开关开启时放行。ReliquaryEvents 与 SpiritAltarSet 必须共用此判定。
	 */
	public static boolean shouldApplyPlayerDamageBonuses(DamageSource source) {
		if (source == null) {
			return false;
		}
		return shouldApplyPlayerDamageBonuses(
				isFixedDamageWithoutBonus(source), isExactDamage(source),
				ReliquaryConfig.exactDamageGetsMultiplier(), isDivine(source));
	}

	/** 自检用纯函数：固定真伤黑名单优先于 exact 开关，其次再走原有 isDivine 规则。 */
	public static boolean shouldApplyPlayerDamageBonuses(boolean fixedNoBonus,
			boolean exactDamage, boolean exactDamageEnabled, boolean divine) {
		if (fixedNoBonus) {
			return false;
		}
		if (exactDamage && exactDamageEnabled) {
			return true;
		}
		return !divine;
	}

	/**
	 * 1.8.6：本模组的**真伤**（用来决定"命中后要不要清掉受害者的保护帧"）。
	 *
	 * <p>= {@link #isDivine} ∪ {@link #isExactDamage} ∪ 献祭自伤。两份名单**互不包含**
	 * （{@code isDivine} 独有圣光 / 黑心碎裂 / 狱火；{@code isExactDamage} 独有神性光环 / 契约献祭），
	 * 所以必须取并集；{@code sacrifice_self} 两边都没有，单独补。
	 * {@code golden_razor}（金刀片）是**物理**伤害、不算真伤，所以显式排除（它两份名单里都有）。
	 */
	public static boolean isTrueDamage(DamageSource source) {
		if (source == null) {
			return false;
		}
		String id = typeId(source);
		if (GOLDEN_RAZOR_ID.equals(id)) {
			return false;
		}
		return isDivine(source) || isExactDamage(source) || SACRIFICE_SELF_ID.equals(id);
	}

	/**
	 * 1.6.7：是否是「狱火」伤害。
	 *
	 * <p>深渊领主给目标叠狱火时要用它排除"狱火每秒伤害自己"——否则每次每秒结算都会再叠一层，
	 * 目标会在几秒内被动升到满级。
	 */
	public static boolean isHellfire(DamageSource source) {
		return source != null && HELLFIRE_ID.equals(typeId(source));
	}

	/** 金刀片是物理投射物，虽在“不吃增伤”名单内，仍属于可触发誓约判定的玩家攻击。 */
	public static boolean isGoldenRazor(DamageSource source) {
		return source != null && GOLDEN_RAZOR_ID.equals(typeId(source));
	}

	private static boolean isSacredVerdictId(String id) {
		return SACRED_VERDICT_ID.equals(id)
				|| SACRED_VERDICT_EMPOWERED_ID.equals(id)
				|| SACRED_VERDICT_BONUS_ID.equals(id);
	}

	/**
	 * 用伤害类型的注册 id 分类，而不是 {@code message_id}。
	 *
	 * <p>二者在部分类型上刻意不同：例如 {@code godhead_aura} 的死亡文本沿用
	 * {@code summy-reliquary.holy_light}，若读 message id 会丢失神性光环身份。
	 */
	static String typeId(DamageSource source) {
		if (source == null) {
			return "";
		}
		return source.typeHolder().unwrapKey()
				.map(key -> key.location().getNamespace() + "." + key.location().getPath())
				.orElseGet(source::getMsgId);
	}

	private static long now(MinecraftServer server) {
		return server == null ? 0L : server.getTickCount();
	}

	// ==================== 自检接口 ====================

	/** 自检用：强制掷点结果（null = 恢复正常随机） */
	public static void setForcedRoll(Boolean value) {
		forcedRoll = value;
	}

	/** 自检用：命中次数 */
	public static int triggerCount() {
		return triggerCount;
	}

	/** 自检用：最近一次落地的圣光伤害 */
	public static float lastDamage() {
		return lastDamage;
	}

	/** 自检用：当前还没过期的光柱条数 */
	public static int activeColumns() {
		return COLUMNS.size();
	}

	/** 自检用：清掉记录、光柱与统计 */
	public static void reset() {
		PENDING.clear();
		COLUMNS.clear();
		triggerCount = 0;
		lastDamage = 0.0F;
		forcedRoll = null;
	}

	/** 自检用：只清掉还在重画的光柱（大量采样时避免堆积） */
	public static void clearColumns() {
		COLUMNS.clear();
	}

	/** 服务端停止时清掉残留 */
	public static void clear() {
		PENDING.clear();
		COLUMNS.clear();
	}

	// 常量访问（自检断言用）
	public static int columnLingerTicks() {
		return COLUMN_LINGER_TICKS;
	}

	public static int columnParticlesPerPoint() {
		return COLUMN_PARTICLES_PER_POINT;
	}

	public static int burstRing() {
		return BURST_RING;
	}
}
