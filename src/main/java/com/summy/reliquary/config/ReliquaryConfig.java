package com.summy.reliquary.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * SR 的 COMMON 配置规范，文件为 {@code config/summy_reliquary-common.toml}。
 */
public final class ReliquaryConfig {
	/** 吸附半径的取值范围与默认值 */
	public static final int MIN_RADIUS = 1;
	public static final int MAX_RADIUS = 32;
	public static final int DEFAULT_RADIUS = 10;

	public static final ForgeConfigSpec SPEC;

	private static final ForgeConfigSpec.IntValue RADIUS;

	// ===== 首次进入世界时的发放 =====
	private static final ForgeConfigSpec.BooleanValue GRANT_START_ITEMS;
	private static final ForgeConfigSpec.BooleanValue AUTO_EQUIP_SOURCE_OF_SINS;

	// ===== 灵台（肉体 / 思想 / 灵魂） =====
	private static final ForgeConfigSpec.IntValue GLOW_RADIUS;
	private static final ForgeConfigSpec.IntValue SOUL_HEARTS;
	/** 每点魂心换算成多少点黄血 */
	private static final ForgeConfigSpec.DoubleValue ABSORPTION_PER_SOUL_HEART;
	private static final ForgeConfigSpec.IntValue SOUL_REFRESH_SECONDS;
	/** 魂心 HUD：是否用自绘的蓝色魂心覆盖原版黄心的对应位置 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_SOUL_HEART_HUD;
	/** 魂心 HUD（1.8.5）：布局模式 —— auto / vanilla / single_row */
	private static final ForgeConfigSpec.ConfigValue<String> SOUL_HEART_HUD_LAYOUT;
	/** 魂心 HUD（1.8.5）：在布局结果之上再整体下移多少像素（正数向下） */
	private static final ForgeConfigSpec.IntValue SOUL_HEART_HUD_OFFSET_Y;
	/** 受伤无敌帧（1.6.3）：帧伤/持续伤害的有效窗口（tick） */
	private static final ForgeConfigSpec.IntValue INVULNERABILITY_TICKS_FRAME_DAMAGE;
	/** 受伤无敌帧（1.6.3）：额外按"帧伤"处理的伤害类型 id 列表 */
	private static final ForgeConfigSpec.ConfigValue<List<? extends String>> FRAME_DAMAGE_IDS;
	/** 受伤无敌帧（1.6.3）：是否每 5 秒汇总一条节流日志 */
	private static final ForgeConfigSpec.BooleanValue LOG_IFRAME_THROTTLE;
	/** 伤害池（1.6.4）：每次魂心 / 黑心接管伤害时是否打一条 INFO */
	private static final ForgeConfigSpec.BooleanValue LOG_DAMAGE_POOLS;

	// ===== 硫磺火（1.6.4）：长按 V 发射的「恶魔之焰」 =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_BRIMSTONE;
	private static final ForgeConfigSpec.DoubleValue BRIMSTONE_CHARGE_SECONDS;
	private static final ForgeConfigSpec.IntValue BRIMSTONE_BEAM_LENGTH;
	private static final ForgeConfigSpec.IntValue BRIMSTONE_BEAM_RADIUS;
	private static final ForgeConfigSpec.DoubleValue BRIMSTONE_DURATION_SECONDS;
	private static final ForgeConfigSpec.IntValue BRIMSTONE_DAMAGE_PER_TICK;
	private static final ForgeConfigSpec.DoubleValue BRIMSTONE_DAMAGE_INTERVAL_SECONDS;
	private static final ForgeConfigSpec.IntValue BRIMSTONE_COOLDOWN_SECONDS;
	/** 魂心池（1.6.2）：完全破碎时对周围敌人的击退强度 */
	private static final ForgeConfigSpec.DoubleValue SOUL_SHATTER_KNOCKBACK;
	/** 魂心池（1.6.2）：完全破碎时的作用半径（格） */
	private static final ForgeConfigSpec.IntValue SOUL_SHATTER_RADIUS;
	/** 魂心池（1.6.2）：完全破碎后给予玩家的无敌秒数 */
	private static final ForgeConfigSpec.DoubleValue SOUL_SHATTER_INVULNERABLE_SECONDS;
	/** 三件套齐时的免死几率（百分比） */
	private static final ForgeConfigSpec.IntValue DEATH_IMMUNITY_PERCENT;
	private static final ForgeConfigSpec.IntValue BODY_HEALTH;
	private static final ForgeConfigSpec.IntValue BODY_SET_DAMAGE_REDUCTION_PERCENT;
	private static final ForgeConfigSpec.IntValue MIND_BONUS_PERCENT;

	// ===== 修女服（Habit，2.0） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_HABIT;
	private static final ForgeConfigSpec.IntValue HABIT_SOUL_HEARTS;
	private static final ForgeConfigSpec.DoubleValue HABIT_ARMOR;
	private static final ForgeConfigSpec.DoubleValue HABIT_CHARGE_PERCENT;
	private static final ForgeConfigSpec.DoubleValue HABIT_CHARGE_MIN_SECONDS;
	private static final ForgeConfigSpec.IntValue HABIT_CHARGE_INTERVAL_TICKS;

	// ===== 背叛（Betrayal，2.0） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_BETRAYAL;
	private static final ForgeConfigSpec.IntValue BETRAYAL_RADIUS;
	private static final ForgeConfigSpec.DoubleValue BETRAYAL_CHANCE_PER_TICK;
	private static final ForgeConfigSpec.IntValue BETRAYAL_MIN_ENEMIES;
	private static final ForgeConfigSpec.IntValue BETRAYAL_TAUNT_SECONDS;
	private static final ForgeConfigSpec.IntValue BETRAYAL_COOLDOWN_SECONDS;

	// ===== 誓约主动饰品（2.3） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_LIFE_DEATH;
	private static final ForgeConfigSpec.IntValue DEATH_FORM_SECONDS;
	private static final ForgeConfigSpec.DoubleValue DEATH_FORM_DAMAGE_BASE;
	private static final ForgeConfigSpec.DoubleValue DEATH_FORM_DAMAGE_STEP_PERCENT;
	private static final ForgeConfigSpec.DoubleValue DEATH_FORM_DAMAGE_CAP;
	private static final ForgeConfigSpec.IntValue DEATH_FORM_MOVE_SPEED_PERCENT;
	private static final ForgeConfigSpec.IntValue DEATH_FORM_ATTACK_SPEED_PERCENT;
	private static final ForgeConfigSpec.IntValue REVIVE_KILL_REQUIRED;
	private static final ForgeConfigSpec.IntValue BOSS_WEIGHT_DEFAULT;
	private static final ForgeConfigSpec.IntValue LIFE_DEATH_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.ConfigValue<List<? extends String>> LIFE_DEATH_KILL_WEIGHTS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_DIVINE_INTERVENTION;
	private static final ForgeConfigSpec.DoubleValue DIVINE_INTERVENTION_REFLECT_PERCENT;
	private static final ForgeConfigSpec.DoubleValue DIVINE_INTERVENTION_BARRIER_DISTANCE;
	private static final ForgeConfigSpec.DoubleValue DIVINE_INTERVENTION_BARRIER_WIDTH;
	private static final ForgeConfigSpec.DoubleValue DIVINE_INTERVENTION_BARRIER_HEIGHT;
	private static final ForgeConfigSpec.IntValue DIVINE_INTERVENTION_BARRIER_SECONDS;
	private static final ForgeConfigSpec.IntValue DIVINE_INTERVENTION_EDGE_PARTICLES;
	private static final ForgeConfigSpec.DoubleValue DIVINE_INTERVENTION_PROJECTILE_PERCENT;
	private static final ForgeConfigSpec.IntValue DIVINE_INTERVENTION_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_SACRED_VERDICT;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_PROC_CHANCE;
	private static final ForgeConfigSpec.IntValue SACRED_VERDICT_PROC_SECONDS;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_CAST_RANGE;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_CAST_RADIUS;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_CAST_DAMAGE;
	private static final ForgeConfigSpec.IntValue SACRED_VERDICT_CAST_MARK_SECONDS;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_BONUS_PERCENT;
	private static final ForgeConfigSpec.DoubleValue SACRED_VERDICT_BONUS_PLAYER_HEALTH_PERCENT;
	private static final ForgeConfigSpec.IntValue SACRED_VERDICT_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_BLOOD_DEBT_ALTAR;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_REDUCTION_PERCENT;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_DEFER_SECONDS;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_MIN_DEFERRED;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_ACTIVE_ABSORB_PERCENT;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_CAP_PERCENT;
	private static final ForgeConfigSpec.DoubleValue BLOOD_DEBT_KILL_REDUCE_SECONDS;
	private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOOD_DEBT_EXTRA_BOSS_ENTITIES;
	private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOOD_DEBT_EXTRA_HOSTILE_ENTITIES;
	private static final ForgeConfigSpec.IntValue BLOOD_DEBT_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_HEX_SEAL;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_PROC_CHANCE;
	private static final ForgeConfigSpec.IntValue HEX_SEAL_PROC_SECONDS;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_CAST_ANGLE;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_CAST_RANGE;
	private static final ForgeConfigSpec.IntValue HEX_SEAL_CAST_SECONDS;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_DAMAGE_TAKEN_PERCENT;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_TRANSFER_PERCENT;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_TRANSFER_RADIUS;
	private static final ForgeConfigSpec.BooleanValue HEX_SEAL_PLAYERS_RECEIVE_TRANSFER_DAMAGE;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_SPREAD_RADIUS;
	private static final ForgeConfigSpec.IntValue HEX_SEAL_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_COVENANT_ACQUISITION;
	private static final ForgeConfigSpec.IntValue COVENANT_LOOT_CHANCE_PERCENT;
	private static final ForgeConfigSpec.IntValue COVENANT_PITY_CHESTS;
	private static final ForgeConfigSpec.BooleanValue ENABLE_HUMBLEING_BUNDLE;
	private static final ForgeConfigSpec.IntValue HUMBLEING_BUNDLE_EXTRA_LOOT_CHANCE;
	private static final ForgeConfigSpec.IntValue HUMBLEING_BUNDLE_NATURAL_LOOT_CHANCE;

	// ===== 七罪效果（1.4.0） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_SIN_EFFECTS;
	private static final ForgeConfigSpec.IntValue PRIDE_KILL_REQUIRED;
	private static final ForgeConfigSpec.DoubleValue PRIDE_DAMAGE_PER_PERCENT;
	private static final ForgeConfigSpec.IntValue PRIDE_INCOMING_DAMAGE_PERCENT;
	private static final ForgeConfigSpec.IntValue ENVY_OBSERVE_RADIUS;
	private static final ForgeConfigSpec.IntValue ENVY_BONUS_PERCENT;
	private static final ForgeConfigSpec.IntValue ENVY_HOSTILE_RADIUS;
	private static final ForgeConfigSpec.IntValue ENVY_HOSTILE_REFRESH_TICKS;
	private static final ForgeConfigSpec.IntValue WRATH_KILL_REQUIRED;
	private static final ForgeConfigSpec.DoubleValue WRATH_RANDOM_MIN;
	private static final ForgeConfigSpec.DoubleValue WRATH_RANDOM_MAX;
	private static final ForgeConfigSpec.DoubleValue WRATH_RANDOM_MAX_REDEEMED;
	private static final ForgeConfigSpec.IntValue WRATH_SELF_HIT_PERCENT;
	private static final ForgeConfigSpec.DoubleValue WRATH_SELF_HIT_MULTIPLIER;
	private static final ForgeConfigSpec.IntValue SLOTH_SLEEP_REQUIRED;
	private static final ForgeConfigSpec.IntValue SLOTH_SLEEP_BEFORE_HOUR;
	private static final ForgeConfigSpec.IntValue SLOTH_RESISTANCE_AMPLIFIER;
	private static final ForgeConfigSpec.IntValue SLOTH_RESISTANCE_AMPLIFIER_REDEEMED;
	private static final ForgeConfigSpec.IntValue SLOTH_SLOWDOWN_PERCENT;
	private static final ForgeConfigSpec.IntValue GREED_DIAMOND_THRESHOLD;
	/** 「纯洁无瑕」：要求的最低佩戴率（百分比；99 = 允许 1% 未佩戴） */
	private static final ForgeConfigSpec.IntValue FLAWLESS_MIN_WEARING_PERCENT;
	/** 「纯洁无瑕」：开局宽限（秒；这段时间内未佩戴不计入判据） */
	private static final ForgeConfigSpec.IntValue FLAWLESS_UNWORN_GRACE_SECONDS;
	private static final ForgeConfigSpec.IntValue GREED_DAMAGE_PER_DIAMOND_PERCENT;
	private static final ForgeConfigSpec.IntValue GREED_DAMAGE_CAP_PERCENT;
	private static final ForgeConfigSpec.DoubleValue GREED_LOW_DIAMOND_DAMAGE_FACTOR;
	private static final ForgeConfigSpec.IntValue GREED_DEATH_DIAMOND_MIN;
	private static final ForgeConfigSpec.IntValue GREED_DEATH_DIAMOND_MAX;
	private static final ForgeConfigSpec.IntValue GLUTTONY_MEAL_REQUIRED;
	private static final ForgeConfigSpec.DoubleValue GLUTTONY_SATURATION_THRESHOLD;
	private static final ForgeConfigSpec.DoubleValue GLUTTONY_KILL_HEAL;
	private static final ForgeConfigSpec.IntValue GLUTTONY_KILL_FOOD;
	private static final ForgeConfigSpec.IntValue GLUTTONY_FOOD_CAP;
	private static final ForgeConfigSpec.IntValue GLUTTONY_DRAIN_SECONDS;
	private static final ForgeConfigSpec.IntValue GLUTTONY_WEAK_FOOD_THRESHOLD;
	private static final ForgeConfigSpec.IntValue LUST_BREED_REQUIRED;
	private static final ForgeConfigSpec.IntValue LUST_STRIP_ARMOR_PERCENT;
	private static final ForgeConfigSpec.IntValue LUST_ARMOR_REDUCTION_PERCENT;
	private static final ForgeConfigSpec.IntValue LUST_SELF_STRIP_PERCENT;

	// ===== 七德加成（1.4.4；生效条件：佩戴美德 + 七罪全部已赎清） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_VIRTUE_EFFECTS;
	private static final ForgeConfigSpec.IntValue HUMILITY_DAMAGE_BONUS_PERCENT;
	private static final ForgeConfigSpec.IntValue CHARITY_SPEED_PERCENT_PER_DROP;
	private static final ForgeConfigSpec.IntValue CHARITY_SPEED_CAP_PERCENT;
	private static final ForgeConfigSpec.IntValue CHARITY_DURATION_SECONDS;
	private static final ForgeConfigSpec.IntValue CHASTITY_DURABILITY_PER_SECOND;
	private static final ForgeConfigSpec.DoubleValue KINDNESS_HEAL_PER_SECOND;
	private static final ForgeConfigSpec.IntValue KINDNESS_RADIUS;
	private static final ForgeConfigSpec.IntValue PATIENCE_BONUS_PERCENT_PER_HIT;
	private static final ForgeConfigSpec.IntValue PATIENCE_CAP_PERCENT;
	private static final ForgeConfigSpec.IntValue PATIENCE_RESET_SECONDS;
	private static final ForgeConfigSpec.IntValue DILIGENCE_SPEED_PERCENT;

	// ===== 加护（救恩的领域，1.5.0） =====
	private static final ForgeConfigSpec.DoubleValue SALVATION_RADIUS;
	private static final ForgeConfigSpec.DoubleValue SALVATION_RADIUS_EXTENDED;
	private static final ForgeConfigSpec.DoubleValue SALVATION_LOCK_SECONDS;
	private static final ForgeConfigSpec.IntValue SALVATION_DAMAGE;
	private static final ForgeConfigSpec.DoubleValue SALVATION_COOLDOWN_SECONDS;
	/** 圣光：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_HOLY_LIGHT;
	/** 圣光：触发几率（百分比） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_CHANCE_PERCENT;
	/** 圣光：与神性同戴时的触发几率（百分比，1.6.10 联动） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_CHANCE_PERCENT_GODHEAD;
	/** 圣光：以命中伤害为基准的百分比 */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_DAMAGE_PERCENT;
	/** 圣光余波与投掷强化的半径和次目标系数。 */
	private static final ForgeConfigSpec.DoubleValue HOLY_LIGHT_RADIUS;
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_SECONDARY_PERCENT;
	/** 两把长矛触发圣光的基础概率（%）。 */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_CHANCE_PERCENT_SPEAR;
	/** 炽天使之枪投掷命中：落点圣光爆发的真伤点数（1.7.9） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_BURST_DAMAGE;
	/** 炽天使之枪投掷命中：落点圣光爆发的半径（格，1.7.9） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_BURST_RADIUS;
	/** 炽天使之枪 + 神性：落点爆发的半径加成（格，1.7.10 联动） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_BURST_RADIUS_GODHEAD;
	/** 炽天使之枪 + 神性：落点爆发的伤害加成（点，1.7.10 联动） */
	private static final ForgeConfigSpec.IntValue HOLY_LIGHT_BURST_DAMAGE_GODHEAD;
	/** 神圣斗篷：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_HOLY_MANTLE;
	/** 神圣斗篷：受击后的无敌秒数 */
	private static final ForgeConfigSpec.DoubleValue HOLY_MANTLE_INVULNERABLE_SECONDS;
	/** 神圣斗篷：与神性同戴时的无敌秒数（1.6.10 联动） */
	private static final ForgeConfigSpec.DoubleValue HOLY_MANTLE_INVULNERABLE_SECONDS_GODHEAD;
	/** 圣心：最大生命 */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_MAX_HEALTH;
	/** 圣心：护甲 */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_ARMOR;
	/** 圣心：盔甲韧性 */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_TOUGHNESS;
	/** 圣心：攻击速度（加法） */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_ATTACK_SPEED;
	/** 圣心：移动速度（百分比） */
	private static final ForgeConfigSpec.IntValue SACRED_HEART_MOVEMENT_PERCENT;
	/** 圣心：挖掘速度（百分比） */
	private static final ForgeConfigSpec.IntValue SACRED_HEART_BREAK_SPEED_PERCENT;
	/** 圣心：全伤害最终倍率（百分比） */
	private static final ForgeConfigSpec.IntValue SACRED_HEART_DAMAGE_PERCENT;
	/** 圣心：箭矢追踪半径 */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_ARROW_RADIUS;
	/** 圣心：与神性同戴时的箭矢追踪半径（1.6.10 联动） */
	private static final ForgeConfigSpec.DoubleValue SACRED_HEART_ARROW_RADIUS_GODHEAD;
	/** 圣心：投掷初速加成（百分比，1.7.10 联动） */
	private static final ForgeConfigSpec.IntValue SACRED_HEART_THROW_SPEED_PERCENT;
	/** 圣心：箭矢追踪开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_ARROW_HOMING;
	/** 神性：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_GODHEAD;
	/** 神性：光柱蓄力秒数 */
	private static final ForgeConfigSpec.DoubleValue GODHEAD_BEAM_CHARGE_SECONDS;
	/** 神性：光柱冷却秒数 */
	private static final ForgeConfigSpec.DoubleValue GODHEAD_BEAM_COOLDOWN_SECONDS;
	/** 神性：光柱半径 */
	private static final ForgeConfigSpec.IntValue GODHEAD_BEAM_RADIUS;
	/** 神性：光柱射程 */
	private static final ForgeConfigSpec.IntValue GODHEAD_BEAM_LENGTH;
	/** 神性：救恩领域半径 */
	private static final ForgeConfigSpec.DoubleValue GODHEAD_SALVATION_RADIUS;
	/** 神性：光环半径 */
	private static final ForgeConfigSpec.DoubleValue GODHEAD_AURA_RADIUS;
	/** 神性：光环伤害 */
	private static final ForgeConfigSpec.IntValue GODHEAD_AURA_DAMAGE;
	/** 神性：全伤害最终倍率（百分比） */
	private static final ForgeConfigSpec.IntValue GODHEAD_DAMAGE_PERCENT;
	/** 是否让救恩领域 / 神性光环把训练人偶也当作目标（dummmmmmy:target_dummy） */
	private static final ForgeConfigSpec.BooleanValue AFFECT_TARGET_DUMMIES;
	/** 启示之光 buff：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_REVELATION_LIGHT_BUFF;
	/** 启示之光 buff：时长（秒） */
	private static final ForgeConfigSpec.DoubleValue REVELATION_LIGHT_BUFF_SECONDS;
	/** 心之碎片：掉落总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_HEART_SHARD_DROP;
	/** 心之碎片：普通生物掉落几率（百分比） */
	private static final ForgeConfigSpec.DoubleValue HEART_SHARD_DROP_CHANCE;
	/** 心之碎片：凋灵 / 监守者掉落几率（百分比） */
	private static final ForgeConfigSpec.DoubleValue HEART_SHARD_BOSS_CHANCE;
	/** 心之碎片：末影龙掉落几率（百分比） */
	private static final ForgeConfigSpec.DoubleValue HEART_SHARD_DRAGON_CHANCE;
	/** 心之碎片：是否打印"带启示之光死亡"的判定过程日志 */
	private static final ForgeConfigSpec.BooleanValue LOG_DROP_CHECKS;
	/** 恶魔印记内部标记总开关。 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_DEMONIC_BRAND_MARK;
	/** 恶魔印记持续时间（秒）。 */
	private static final ForgeConfigSpec.DoubleValue DEMONIC_BRAND_SECONDS;
	/** 碎心掉落总开关。 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_BROKEN_HEART_DROP;
	private static final ForgeConfigSpec.DoubleValue BROKEN_HEART_DROP_CHANCE;
	private static final ForgeConfigSpec.DoubleValue BROKEN_HEART_BOSS_CHANCE;
	private static final ForgeConfigSpec.DoubleValue BROKEN_HEART_DRAGON_CHANCE;
	private static final ForgeConfigSpec.BooleanValue LOG_BROKEN_HEART_DROP_CHECKS;
	/** 五芒星：近战伤害加成 */
	private static final ForgeConfigSpec.DoubleValue PENTAGRAM_ATTACK_DAMAGE;
	/** 五芒星：累计持有多少秒后触发那句聊天消息 */
	private static final ForgeConfigSpec.IntValue PENTAGRAM_MESSAGE_SECONDS;
	/** 恶魔交易：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_DEMON_DEAL;
	/** 恶魔交易：在灵魂沙峡谷里需要停留多少秒 */
	private static final ForgeConfigSpec.IntValue DEMON_BIOME_DWELL_SECONDS;
	/** 恶魔交易：签约蓄力秒数 */
	private static final ForgeConfigSpec.DoubleValue DEMON_CHARGE_SECONDS;
	/** 恶魔交易：逐行台词的间隔（tick） */
	private static final ForgeConfigSpec.IntValue DEMON_LINE_DELAY_TICKS;
	/** 恶魔交易：错误位置提示的最短间隔（秒） */
	private static final ForgeConfigSpec.IntValue DEMON_ERROR_COOLDOWN_SECONDS;
	/** 恶魔交易：蓄力时视野（FOV）最多收缩的比例 */
	private static final ForgeConfigSpec.DoubleValue DEMON_CHARGE_FOV_SCALE;
	/** 恶魔契约：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_DEMON_PACT;
	/** 恶魔契约：献祭时对村民追加的真实伤害 */
	private static final ForgeConfigSpec.DoubleValue PACT_VILLAGER_DAMAGE;
	/** 恶魔契约：黑心心数 */
	private static final ForgeConfigSpec.DoubleValue PACT_BLACK_HEARTS;
	/** 恶魔契约：每颗黑心换算的吸收点 */
	private static final ForgeConfigSpec.DoubleValue PACT_ABSORPTION_PER_HEART;
	/** 恶魔契约：伤害加成（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_DAMAGE_PERCENT;
	/** 恶魔契约：攻速加成（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_ATTACK_SPEED_PERCENT;
	/** 恶魔契约：每条诅咒的生命加成（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_HEALTH_PER_CURSE_PERCENT;
	/** 恶魔契约：每条诅咒的速度加成（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_SPEED_PER_CURSE_PERCENT;
	/** 恶魔契约：参与生命 / 速度 / 吸血成长的最高有效诅咒条数 */
	private static final ForgeConfigSpec.IntValue PACT_MAX_EFFECTIVE_CURSES;
	/** 恶魔契约：移动速度加成上限（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_SPEED_CAP_PERCENT;
	/** 恶魔契约：生命吸取所需的诅咒条数阈值 */
	private static final ForgeConfigSpec.IntValue PACT_LIFESTEAL_CURSE_THRESHOLD;
	/** 恶魔契约：达到生命吸取门槛时的基础比例（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_LIFESTEAL_PERCENT;
	/** 恶魔契约：每超过门槛 1 项有效诅咒增加的吸血比例（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_LIFESTEAL_PER_EXTRA_CURSE_PERCENT;
	/** 恶魔契约：生命吸取比例上限（%） */
	private static final ForgeConfigSpec.DoubleValue PACT_LIFESTEAL_CAP_PERCENT;
	/** 仪式法袍：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_ROBE;
	/** 仪式法袍：黑心上限加成（心数） */
	private static final ForgeConfigSpec.DoubleValue ROBE_BLACK_HEARTS;
	/** 仪式法袍：攻击力加成（加法） */
	private static final ForgeConfigSpec.DoubleValue ROBE_ATTACK_DAMAGE;
	/** 仪式法袍：佩戴时的邪恶每日衰减 */
	private static final ForgeConfigSpec.DoubleValue ROBE_DAILY_DECAY;
	/** 撒旦圣经：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_SATANIC_BIBLE;
	/** 撒旦圣经：黑心上限加成（心数） */
	private static final ForgeConfigSpec.DoubleValue SATANIC_BIBLE_BLACK_HEARTS;
	/** 撒旦圣经：黑心补满的间隔（秒） */
	private static final ForgeConfigSpec.IntValue SATANIC_REFILL_SECONDS;
	/** 撒旦圣经：黑心碎裂的作用半径（格） */
	private static final ForgeConfigSpec.IntValue SATANIC_SHATTER_RADIUS;
	/** 撒旦圣经：黑心碎裂的伤害 */
	private static final ForgeConfigSpec.DoubleValue SATANIC_SHATTER_DAMAGE;
	/** 黑心池从非空被打空后的无敌时长（秒） */
	private static final ForgeConfigSpec.DoubleValue BLACK_SHATTER_INVULNERABLE_SECONDS;
	/** 咒印（1.6.2）：佩戴时覆盖的黑心碎裂伤害 */
	private static final ForgeConfigSpec.DoubleValue MARK_SHATTER_DAMAGE;
	/** 咒印：与亚巴顿同戴时覆盖的黑心碎裂伤害（1.6.10 联动） */
	private static final ForgeConfigSpec.DoubleValue MARK_SHATTER_DAMAGE_ABADDON;
	/** 咒印（1.6.2）：是否把邪恶每日衰减压到 0 */
	private static final ForgeConfigSpec.BooleanValue MARK_STOPS_EVIL_DECAY;
	/** 咒印（1.6.2）：黑心池上限加成（心数；由灵魂的魂心转化而来） */
	private static final ForgeConfigSpec.DoubleValue MARK_BLACK_HEARTS;
	/** 复仇之魂（1.6.2）：每秒狱火伤害 */
	private static final ForgeConfigSpec.DoubleValue VENGEFUL_HELLFIRE_DAMAGE;
	/** 复仇之魂（1.6.2）：狱火作用半径（格） */
	private static final ForgeConfigSpec.IntValue VENGEFUL_HELLFIRE_RADIUS;
	private static final ForgeConfigSpec.IntValue VENGEFUL_HELLFIRE_RADIUS_BRIMSTONE;
	/** 夜之幽魂（1.6.3）：移动速度加成（百分比） */
	private static final ForgeConfigSpec.DoubleValue NIGHT_WRAITH_MOVEMENT_PERCENT;

	// ===== 玄秘魔眼 / 恐惧（1.6.5） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_OCCULT_EYE;
	private static final ForgeConfigSpec.IntValue FEAR_RADIUS;
	private static final ForgeConfigSpec.IntValue FEAR_SECONDS;
	private static final ForgeConfigSpec.BooleanValue FEAR_AFFECTS_PLAYERS;
	private static final ForgeConfigSpec.BooleanValue FEAR_GLOW;
	private static final ForgeConfigSpec.BooleanValue FEAR_GLOW_AFFECTS_PLAYERS;
	private static final ForgeConfigSpec.DoubleValue FEAR_DAMAGE_MULTIPLIER;
	/** 恐惧是否附带「黑暗」（1.6.6 起的新键） */
	private static final ForgeConfigSpec.BooleanValue FEAR_DARKNESS;
	/** 1.6.5 的旧键（当时误用了「失明」）；只为兼容旧配置里显式的关闭而保留 */
	private static final ForgeConfigSpec.BooleanValue FEAR_BLINDNESS_LEGACY;
	private static final ForgeConfigSpec.IntValue FEAR_MINING_FATIGUE_AMPLIFIER;
	private static final ForgeConfigSpec.IntValue FEAR_SLOWNESS_AMPLIFIER;
	private static final ForgeConfigSpec.IntValue FEAR_WEAKNESS_AMPLIFIER;
	/** 恐惧：与亚巴顿同戴时是否额外把目标移速归零（1.6.10 联动） */
	private static final ForgeConfigSpec.BooleanValue FEAR_FREEZE_WITH_ABADDON;
	// ===== 深渊领主 / 狱火（1.6.7） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_ABYSS_LORD;
	private static final ForgeConfigSpec.IntValue HELLFIRE_SECONDS;
	private static final ForgeConfigSpec.IntValue HELLFIRE_MAX_LEVEL;
	private static final ForgeConfigSpec.DoubleValue HELLFIRE_ARMOR_PERCENT_PER_LEVEL;
	private static final ForgeConfigSpec.DoubleValue HELLFIRE_DAMAGE_PER_LEVEL_PER_SECOND;
	private static final ForgeConfigSpec.BooleanValue ENABLE_DEMON_FIRE_IMMUNITY;
	/** 狱火：与亚巴顿同戴时，狱火满级是否把目标「抗性提升」等级减半并持续覆盖（1.6.10 联动） */
	private static final ForgeConfigSpec.BooleanValue HELLFIRE_HALVES_RESISTANCE_WITH_ABADDON;
	// ===== 亚巴顿（1.6.8） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_ABADDON;
	private static final ForgeConfigSpec.DoubleValue ABADDON_BEAM_CHARGE_SECONDS;
	private static final ForgeConfigSpec.IntValue ABADDON_BEAM_DAMAGE_PER_TICK;
	private static final ForgeConfigSpec.IntValue ABADDON_BEAM_LENGTH;
	private static final ForgeConfigSpec.IntValue ABADDON_BEAM_RADIUS;
	private static final ForgeConfigSpec.IntValue ABADDON_REVIVE_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.IntValue ABADDON_REVIVE_INVULNERABLE_SECONDS;
	private static final ForgeConfigSpec.DoubleValue ABADDON_AURA_RADIUS;
	private static final ForgeConfigSpec.IntValue ABADDON_AURA_DAMAGE_PER_TICK;
	private static final ForgeConfigSpec.IntValue VENGEFUL_HELLFIRE_RADIUS_ABADDON;
	/** 邪恶度：上限 */
	private static final ForgeConfigSpec.IntValue EVIL_MAX;
	/** 邪恶度：每 1 点提供多少 % 的攻击或攻速（奇偶交替） */
	private static final ForgeConfigSpec.DoubleValue EVIL_PER_POINT_PERCENT;
	/** 邪恶度：友善生物 */
	private static final ForgeConfigSpec.DoubleValue EVIL_FRIENDLY;
	/** 邪恶度：中立生物 */
	private static final ForgeConfigSpec.DoubleValue EVIL_NEUTRAL;
	/** 邪恶度：敌对生物 */
	private static final ForgeConfigSpec.DoubleValue EVIL_HOSTILE;
	/** 邪恶度：监守者 / 凋灵 */
	private static final ForgeConfigSpec.DoubleValue EVIL_WARDEN_WITHER;
	/** 邪恶度：末影龙 */
	private static final ForgeConfigSpec.DoubleValue EVIL_DRAGON;
	/** 邪恶度：每游戏日增益总量上限 */
	private static final ForgeConfigSpec.DoubleValue EVIL_DAILY_CAP;
	/** 邪恶度：每游戏日自然衰减 */
	private static final ForgeConfigSpec.DoubleValue EVIL_DAILY_DECAY;
	/** 邪恶度：友善档每日上限 */
	private static final ForgeConfigSpec.DoubleValue EVIL_FRIENDLY_DAILY_CAP;

	// ===== 战斗手感 =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_INVULNERABILITY_CHANGE;
	/** 1.8.6：真伤命中后是否清掉受害者的保护帧 */
	private static final ForgeConfigSpec.BooleanValue CLEAR_IFRAMES_AFTER_TRUE_DAMAGE;
	/** 2.0.0 / 2.17：定值真伤是否吃七罪、七德、最终倍率与条件乘区 */
	private static final ForgeConfigSpec.BooleanValue EXACT_DAMAGE_GETS_MULTIPLIER;
	/** 2.0.0 / 2.9：真伤是否补齐被第三方数值上限削掉的差额 */
	private static final ForgeConfigSpec.BooleanValue TRUE_DAMAGE_IGNORES_DAMAGE_LIMITS;
	/** 2.0.0 / 2.9：补差是否也对玩家目标生效 */
	private static final ForgeConfigSpec.BooleanValue TRUE_DAMAGE_LIMIT_AFFECTS_PLAYERS;
	private static final ForgeConfigSpec.IntValue INVULNERABILITY_TICKS;
	private static final ForgeConfigSpec.DoubleValue MAX_ATTACK_SPEED;

	// ===== 光环 =====
	private static final ForgeConfigSpec.DoubleValue HALO_MAX_HEALTH;
	private static final ForgeConfigSpec.DoubleValue HALO_ATTACK_DAMAGE;
	private static final ForgeConfigSpec.DoubleValue HALO_ATTACK_SPEED;
	private static final ForgeConfigSpec.DoubleValue HALO_ARMOR;
	private static final ForgeConfigSpec.DoubleValue HALO_ARMOR_TOUGHNESS;
	private static final ForgeConfigSpec.IntValue HALO_MOVEMENT_PERCENT;
	private static final ForgeConfigSpec.IntValue HALO_BREAK_SPEED_PERCENT;
	private static final ForgeConfigSpec.DoubleValue HALO_SIN_MULTIPLIER;
	private static final ForgeConfigSpec.DoubleValue HALO_VIRTUE_MULTIPLIER;
	/** 光环：生命值低于该百分比时获得「生命回复」（1.7.1，需已获取启示） */
	private static final ForgeConfigSpec.IntValue HALO_REGEN_THRESHOLD_PERCENT;
	/** 光环：生命回复的等级（amplifier；0 = 生命回复 I） */
	private static final ForgeConfigSpec.IntValue HALO_REGEN_AMPLIFIER;

	// ===== 恶魔王冠（1.7.1） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_DEVIL_CROWN;
	private static final ForgeConfigSpec.IntValue DEVIL_CROWN_MOVEMENT_PERCENT;
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_ATTACK_SPEED;
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_MELEE_DAMAGE;
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_MAX_HEALTH;
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_ARMOR;
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_ARMOR_TOUGHNESS;
	/** 恶魔王冠：每损失 10% 生命值提升的造成伤害（百分比） */
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_DAMAGE_PER_DECILE_PERCENT;
	/** 恶魔王冠：上述加成的上限（百分比） */
	private static final ForgeConfigSpec.DoubleValue DEVIL_CROWN_DAMAGE_CAP_PERCENT;

	// ===== 遁入暗影（1.7.5：献祭匕首 / 暗仪刺刀） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_SHADOW_DASH;
	/** 献祭匕首：技能判定时长（tick） */
	private static final ForgeConfigSpec.IntValue SHADOW_SACRIFICIAL_DURATION_TICKS;
	/** 暗仪刺刀：技能判定时长（tick） */
	private static final ForgeConfigSpec.IntValue SHADOW_DARK_ARTS_DURATION_TICKS;
	/** 献祭匕首：基础斩击倍率 */
	private static final ForgeConfigSpec.DoubleValue SHADOW_SACRIFICIAL_MULTIPLIER;
	/** 暗仪刺刀：基础斩击倍率 */
	private static final ForgeConfigSpec.DoubleValue SHADOW_DARK_ARTS_MULTIPLIER;
	/** 接触判定半径 */
	private static final ForgeConfigSpec.DoubleValue SHADOW_CONTACT_RADIUS;
	/** 强力斩击半径 */
	private static final ForgeConfigSpec.DoubleValue SHADOW_HEAVY_RADIUS;
	/** 技能期间移动速度加成（百分比） */
	private static final ForgeConfigSpec.IntValue SHADOW_MOVEMENT_PERCENT;
	/** 冷却（tick，从无敌解除开始计时） */
	private static final ForgeConfigSpec.IntValue SHADOW_COOLDOWN_TICKS;
	/** 逐个结算标记目标的间隔（tick） */
	private static final ForgeConfigSpec.IntValue SHADOW_RESOLVE_INTERVAL_TICKS;
	/** 献祭匕首：连续多少秒身上没有匕首才开放"防丢失配方" */
	private static final ForgeConfigSpec.IntValue DAGGER_RECOVERY_SECONDS;
	/** 亚巴顿联动：遁入暗影时长加成（tick，1.7.10） */
	private static final ForgeConfigSpec.IntValue SHADOW_ABADDON_DURATION_TICKS;
	/** 亚巴顿联动：接触判定半径加成（格，1.7.10） */
	private static final ForgeConfigSpec.DoubleValue SHADOW_ABADDON_CONTACT_RADIUS;
	/** 亚巴顿联动：强力斩击半径加成（格，1.7.10） */
	private static final ForgeConfigSpec.DoubleValue SHADOW_ABADDON_HEAVY_RADIUS;

	// ===== 献祭（1.8.2：献祭匕首的右键技能） =====
	/** 献祭：总开关 */
	private static final ForgeConfigSpec.BooleanValue ENABLE_SACRIFICE;
	/** 献祭：对自身造成的伤害点数（不致死） */
	private static final ForgeConfigSpec.DoubleValue SACRIFICE_SELF_DAMAGE;
	/** 献祭：近战增伤（百分比，随时间线性衰减到 0） */
	private static final ForgeConfigSpec.IntValue SACRIFICE_DAMAGE_PERCENT;
	/** 献祭：增伤持续秒数 */
	private static final ForgeConfigSpec.DoubleValue SACRIFICE_DURATION_SECONDS;
	/** 献祭：冷却秒数 */
	private static final ForgeConfigSpec.IntValue SACRIFICE_COOLDOWN_SECONDS;

	// ===== 神圣行动（1.8.2：神性回溯 / 亚巴顿恶魔形态的 X 键） =====
	/** X 技能：长按蓄力秒数 */
	private static final ForgeConfigSpec.DoubleValue DIVINE_ACTION_CHARGE_SECONDS;

	// ===== 金刀片（1.7.10：无属性、右键投掷、固定伤害、可穿透） =====
	private static final ForgeConfigSpec.BooleanValue ENABLE_GOLDEN_RAZOR;
	/** 金刀片：命中伤害点数（不吃任何加成） */
	private static final ForgeConfigSpec.DoubleValue RAZOR_DAMAGE;
	/** 金刀片：投掷冷却（tick，10 = 0.5 秒） */
	private static final ForgeConfigSpec.IntValue RAZOR_COOLDOWN_TICKS;
	/** 金刀片：出手速度 */
	private static final ForgeConfigSpec.DoubleValue RAZOR_VELOCITY;
	/** 金刀片：穿透等级（原版口径：可穿透 等级+1 个生物） */
	private static final ForgeConfigSpec.IntValue RAZOR_PIERCE_LEVEL;
	/** 金刀片：幻影存活上限（tick 兜底删除） */
	private static final ForgeConfigSpec.IntValue RAZOR_MAX_LIFE_TICKS;
	/** 金刀片：命中方块后插在原地停留多久再清除（tick，100 = 5 秒） */
	private static final ForgeConfigSpec.IntValue RAZOR_STUCK_TICKS;

	// ===== 启示之座（伯列恒之星 / 终末天启） =====
	private static final ForgeConfigSpec.IntValue REVEAL_SECONDS;
	private static final ForgeConfigSpec.IntValue REVEAL_RADIUS;
	private static final ForgeConfigSpec.IntValue STAR_ATTACK_SPEED_PERCENT;
	private static final ForgeConfigSpec.IntValue STAR_DAMAGE_PERCENT;
	private static final ForgeConfigSpec.IntValue FINAL_SOUL_HEARTS;
	private static final ForgeConfigSpec.DoubleValue FLIGHT_SPEED_MULTIPLIER;
	private static final ForgeConfigSpec.IntValue TRANSFORM_RADIUS;
	private static final ForgeConfigSpec.IntValue TRANSFORM_SECONDS;
	private static final ForgeConfigSpec.DoubleValue TRANSFORM_MAX_MOVE_BLOCKS;
	private static final ForgeConfigSpec.IntValue BEAM_LENGTH;
	private static final ForgeConfigSpec.IntValue BEAM_RADIUS;
	private static final ForgeConfigSpec.IntValue BEAM_DAMAGE_PER_TICK;
	private static final ForgeConfigSpec.DoubleValue BEAM_DURATION_SECONDS;
	private static final ForgeConfigSpec.DoubleValue BEAM_DAMAGE_INTERVAL_SECONDS;
	private static final ForgeConfigSpec.DoubleValue BEAM_CHARGE_SECONDS;
	private static final ForgeConfigSpec.IntValue BEAM_COOLDOWN_SECONDS;
	private static final ForgeConfigSpec.IntValue BEAM_BROADCAST_RADIUS;
	private static final ForgeConfigSpec.DoubleValue CHARGE_FOV_SCALE;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

		builder.translation("config.summy_reliquary.group.general").push("general");

		builder.translation("config.summy_reliquary.group.general.maid")
				.comment("邦邦女仆状态下，附近的掉落物会被吸向玩家。").push("maid");
		RADIUS = builder
				.comment("掉落物吸附半径（格）")
				.translation("config.summy_reliquary.option.maid.radius")
				.defineInRange("radius", DEFAULT_RADIUS, MIN_RADIUS, MAX_RADIUS);
		builder.pop();

		builder.translation("config.summy_reliquary.group.general.start")
				.comment("每名玩家在同一存档可领取一次起始饰品。").push("start");
		GRANT_START_ITEMS = builder
				.comment("是否发放七罪之源和光环")
				.translation("config.summy_reliquary.option.start.grant_items")
				.define("grant_items", true);
		AUTO_EQUIP_SOURCE_OF_SINS = builder
				.comment("发放时是否自动将七罪之源装入魂印栏")
				.translation("config.summy_reliquary.option.start.auto_equip_source_of_sins")
				.define("auto_equip_source_of_sins", false);
		builder.pop();

		builder.translation("config.summy_reliquary.group.general.covenant_acquisition")
				.comment("誓约饰品可从自然生成的战利品容器中获得，天使和恶魔路线分别计算保底。").push("covenant_acquisition");
		ENABLE_COVENANT_ACQUISITION = builder.comment("是否启用誓约饰品的开箱获取")
				.translation("config.summy_reliquary.option.covenant_acquisition.enable_covenant_loot")
				.define("enable_covenant_loot", true);
		COVENANT_LOOT_CHANCE_PERCENT = builder.comment("每个合格容器开出誓约饰品的概率（%）")
				.translation("config.summy_reliquary.option.covenant_acquisition.loot_chance_percent")
				.defineInRange("loot_chance_percent", 15, 0, 100);
		COVENANT_PITY_CHESTS = builder.comment("分路线触发保底所需的箱数（0 关闭保底）")
				.translation("config.summy_reliquary.option.covenant_acquisition.pity_chests")
				.defineInRange("pity_chests", 10, 0, 1000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.general.humbleing_bundle")
				.comment("慈善捆绑包可让击杀和开箱额外结算一次战利品。").push("humbleing_bundle");
		ENABLE_HUMBLEING_BUNDLE = builder.comment("是否启用慈善捆绑包")
				.translation("config.summy_reliquary.option.humbleing_bundle.enable_humbleing_bundle")
				.define("enable_humbleing_bundle", true);
		HUMBLEING_BUNDLE_EXTRA_LOOT_CHANCE = builder.comment("额外结算战利品的概率（%）")
				.translation("config.summy_reliquary.option.humbleing_bundle.extra_loot_chance_percent")
				.defineInRange("extra_loot_chance_percent", 50, 0, 100);
		HUMBLEING_BUNDLE_NATURAL_LOOT_CHANCE = builder.comment("自然生成的战利品容器开出捆绑包的概率（%）")
				.translation("config.summy_reliquary.option.humbleing_bundle.natural_loot_chance_percent")
				.defineInRange("natural_loot_chance_percent", 5, 0, 100);
		builder.pop();

		builder.translation("config.summy_reliquary.group.general.shared_abilities").push("shared_abilities");
		DIVINE_ACTION_CHARGE_SECONDS = builder
				.comment("神圣行动键的长按蓄力时间（秒）")
				.translation("config.summy_reliquary.option.divine_action.charge_seconds")
				.defineInRange("charge_seconds", 1.0D, 0.1D, 60.0D);
		FLIGHT_SPEED_MULTIPLIER = builder
				.comment("终末天启、夜之幽魂和玄秘魔眼的飞行速度倍率（1 为原版创造飞行速度）")
				.translation("config.summy_reliquary.option.revelation.flight_speed_multiplier")
				.defineInRange("flight_speed_multiplier", 0.5D, 0.0D, 10.0D);
		BEAM_BROADCAST_RADIUS = builder.comment("启示之光和恶魔之焰的特效同步半径（格）")
				.translation("config.summy_reliquary.option.revelation.beam_broadcast_radius")
				.defineInRange("beam_broadcast_radius", 128, 8, 1024);
		CHARGE_FOV_SCALE = builder
				.comment("光束和神圣行动蓄力时的最大视野收缩比例（0.2 表示 20%）")
				.translation("config.summy_reliquary.option.revelation.charge_fov_scale")
				.defineInRange("charge_fov_scale", 0.15D, 0.0D, 0.9D);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.combat_rules").push("combat_rules");

		builder.translation("config.summy_reliquary.group.combat_rules.hurt_protection").push("hurt_protection");
		ENABLE_INVULNERABILITY_CHANGE = builder
				.comment("是否启用自定义受伤保护时间")
				.translation("config.summy_reliquary.option.combat.enable_invulnerability_change")
				.define("enable_invulnerability_change", true);
		INVULNERABILITY_TICKS = builder
				.comment("普通伤害的受伤保护时间（游戏刻，0 使用原版）")
				.translation("config.summy_reliquary.option.combat.invulnerability_ticks")
				.defineInRange("invulnerability_ticks", 5, 0, 60);
		INVULNERABILITY_TICKS_FRAME_DAMAGE = builder
				.comment("持续伤害的受伤保护时间（游戏刻，0 使用原版）")
				.translation("config.summy_reliquary.option.combat.invulnerability_ticks_frame_damage")
				.defineInRange("invulnerability_ticks_frame_damage", 10, 0, 60);
		FRAME_DAMAGE_IDS = builder
				.comment("额外按持续伤害处理的伤害类型 ID，如 mod:laser")
				.translation("config.summy_reliquary.option.combat.frame_damage_ids")
				.defineListAllowEmpty("frame_damage_ids", List.of(), element -> element instanceof String);
		builder.pop();

		builder.translation("config.summy_reliquary.group.combat_rules.true_damage").push("true_damage");
		CLEAR_IFRAMES_AFTER_TRUE_DAMAGE = builder
				.comment("本模组真伤命中后是否清除目标的受伤保护")
				.translation("config.summy_reliquary.option.combat.clear_iframes_after_true_damage")
				.define("clear_iframes_after_true_damage", true);
		EXACT_DAMAGE_GETS_MULTIPLIER = builder
				.comment("定值真伤是否享受模组增伤与死神祝福")
				.translation("config.summy_reliquary.option.combat.exact_damage_gets_multiplier")
				.define("exact_damage_gets_multiplier", false);
		TRUE_DAMAGE_IGNORES_DAMAGE_LIMITS = builder
				.comment("是否补齐本模组真伤被数值限伤削减的部分")
				.translation("config.summy_reliquary.option.combat.true_damage_ignores_damage_limits")
				.define("true_damage_ignores_damage_limits", true);
		TRUE_DAMAGE_LIMIT_AFFECTS_PLAYERS = builder
				.comment("是否对玩家目标启用真伤补差")
				.translation("config.summy_reliquary.option.combat.true_damage_limit_affects_players")
				.define("true_damage_limit_affects_players", false);
		builder.pop();

		builder.translation("config.summy_reliquary.group.combat_rules.attack_and_targets").push("attack_and_targets");
		MAX_ATTACK_SPEED = builder
				.comment("攻击速度上限（次/秒）")
				.translation("config.summy_reliquary.option.combat.max_attack_speed")
				.defineInRange("max_attack_speed", 4.0D, 0.0D, 1024.0D);
		AFFECT_TARGET_DUMMIES = builder
				.comment("救恩与神性光环是否影响训练人偶")
				.translation("config.summy_reliquary.option.combat.affect_target_dummies")
				.define("affect_target_dummies", true);
		builder.pop();

		builder.translation("config.summy_reliquary.group.combat_rules.diagnostics").push("diagnostics");
		LOG_IFRAME_THROTTLE = builder
				.comment("是否记录玩家受伤及被保护挡下的次数")
				.translation("config.summy_reliquary.option.combat.log_iframe_throttle")
				.define("log_iframe_throttle", true);
		LOG_DAMAGE_POOLS = builder
				.comment("是否记录魂心与黑心的伤害结算")
				.translation("config.summy_reliquary.option.combat.log_damage_pools")
				.define("log_damage_pools", true);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues").push("sins_and_virtues");

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins")
				.comment("七罪之源提供七罪的效果，下列设置控制各罪的触发条件和数值。").push("sins");
		ENABLE_SIN_EFFECTS = builder
				.comment("是否启用七罪的实际效果")
				.translation("config.summy_reliquary.option.sins.enable_sin_effects")
				.define("enable_sin_effects", true);

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.pride").push("pride");
		PRIDE_KILL_REQUIRED = builder.comment("傲慢所需的友善或中立生物击杀数")
				.translation("config.summy_reliquary.option.sins.pride_kill_required")
				.defineInRange("pride_kill_required", 10, 0, 100000);
		PRIDE_DAMAGE_PER_PERCENT = builder
				.comment("傲慢对目标每损失 1% 生命提供的增伤（%）")
				.translation("config.summy_reliquary.option.sins.pride_damage_per_percent")
				.defineInRange("pride_damage_per_percent", 1.0D, 0.0D, 10.0D);
		PRIDE_INCOMING_DAMAGE_PERCENT = builder.comment("傲慢使自身多承受的伤害（%）")
				.translation("config.summy_reliquary.option.sins.pride_incoming_damage_percent")
				.defineInRange("pride_incoming_damage_percent", 50, 0, 1000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.envy").push("envy");
		ENVY_OBSERVE_RADIUS = builder.comment("嫉妒观察目标的距离（格）")
				.translation("config.summy_reliquary.option.sins.envy_observe_radius")
				.defineInRange("envy_observe_radius", 16, 1, 128);
		ENVY_BONUS_PERCENT = builder.comment("嫉妒对符合条件目标的增伤（%）")
				.translation("config.summy_reliquary.option.sins.envy_bonus_percent")
				.defineInRange("envy_bonus_percent", 50, 0, 1000);
		ENVY_HOSTILE_RADIUS = builder.comment("嫉妒激怒中立生物的范围（格）")
				.translation("config.summy_reliquary.option.sins.envy_hostile_radius")
				.defineInRange("envy_hostile_radius", 8, 1, 64);
		ENVY_HOSTILE_REFRESH_TICKS = builder.comment("嫉妒刷新中立生物仇恨的间隔（游戏刻）")
				.translation("config.summy_reliquary.option.sins.envy_hostile_refresh_ticks")
				.defineInRange("envy_hostile_refresh_ticks", 20, 1, 200);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.wrath").push("wrath");
		WRATH_KILL_REQUIRED = builder.comment("暴怒所需的敌对或中立生物击杀数")
				.translation("config.summy_reliquary.option.sins.wrath_kill_required")
				.defineInRange("wrath_kill_required", 100, 0, 100000);
		WRATH_RANDOM_MIN = builder.comment("暴怒的随机伤害倍率下限")
				.translation("config.summy_reliquary.option.sins.wrath_random_min")
				.defineInRange("wrath_random_min", 0.5D, 0.0D, 10.0D);
		WRATH_RANDOM_MAX = builder.comment("未赎罪时暴怒的随机伤害倍率上限")
				.translation("config.summy_reliquary.option.sins.wrath_random_max")
				.defineInRange("wrath_random_max", 1.5D, 0.0D, 10.0D);
		WRATH_RANDOM_MAX_REDEEMED = builder.comment("赎罪后暴怒的随机伤害倍率上限")
				.translation("config.summy_reliquary.option.sins.wrath_random_max_redeemed")
				.defineInRange("wrath_random_max_redeemed", 2.0D, 0.0D, 10.0D);
		WRATH_SELF_HIT_PERCENT = builder.comment("暴怒攻击时触发自伤的概率（%）")
				.translation("config.summy_reliquary.option.sins.wrath_self_hit_percent")
				.defineInRange("wrath_self_hit_percent", 15, 0, 100);
		WRATH_SELF_HIT_MULTIPLIER = builder
				.comment("暴怒自伤的伤害倍率")
				.translation("config.summy_reliquary.option.sins.wrath_self_hit_multiplier")
				.defineInRange("wrath_self_hit_multiplier", 0.5D, 0.0D, 10.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.sloth").push("sloth");
		SLOTH_SLEEP_REQUIRED = builder.comment("怠惰所需的早睡次数")
				.translation("config.summy_reliquary.option.sins.sloth_sleep_required")
				.defineInRange("sloth_sleep_required", 3, 0, 1000);
		SLOTH_SLEEP_BEFORE_HOUR = builder
				.comment("怠惰判定早睡的截止时刻（游戏内 24 小时制）")
				.translation("config.summy_reliquary.option.sins.sloth_sleep_before_hour")
				.defineInRange("sloth_sleep_before_hour", 20, 0, 24);
		SLOTH_RESISTANCE_AMPLIFIER = builder.comment("未赎罪时的抗性提升等级（0 为 I）")
				.translation("config.summy_reliquary.option.sins.sloth_resistance_amplifier")
				.defineInRange("sloth_resistance_amplifier", 0, 0, 9);
		SLOTH_RESISTANCE_AMPLIFIER_REDEEMED = builder.comment("赎罪后的抗性提升等级（0 为 I）")
				.translation("config.summy_reliquary.option.sins.sloth_resistance_amplifier_redeemed")
				.defineInRange("sloth_resistance_amplifier_redeemed", 1, 0, 9);
		SLOTH_SLOWDOWN_PERCENT = builder.comment("怠惰降低移动、挖掘和攻击速度的比例（%）")
				.translation("config.summy_reliquary.option.sins.sloth_slowdown_percent")
				.defineInRange("sloth_slowdown_percent", 20, 0, 90);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.greed").push("greed");
		GREED_DIAMOND_THRESHOLD = builder.comment("贪婪获得增伤所需的最少钻石数")
				.translation("config.summy_reliquary.option.sins.greed_diamond_threshold")
				.defineInRange("greed_diamond_threshold", 36, 0, 10000);
		GREED_DAMAGE_PER_DIAMOND_PERCENT = builder.comment("贪婪每颗钻石提供的增伤（%）")
				.translation("config.summy_reliquary.option.sins.greed_damage_per_diamond_percent")
				.defineInRange("greed_damage_per_diamond_percent", 1, 0, 100);
		GREED_DAMAGE_CAP_PERCENT = builder.comment("贪婪的钻石增伤上限（%）")
				.translation("config.summy_reliquary.option.sins.greed_damage_cap_percent")
				.defineInRange("greed_damage_cap_percent", 64, 0, 10000);
		GREED_LOW_DIAMOND_DAMAGE_FACTOR = builder.comment("钻石不足时的伤害倍率")
				.translation("config.summy_reliquary.option.sins.greed_low_diamond_damage_factor")
				.defineInRange("greed_low_diamond_damage_factor", 0.10D, 0.0D, 1.0D);
		GREED_DEATH_DIAMOND_MIN = builder.comment("死亡时贪婪扣除的最少钻石数")
				.translation("config.summy_reliquary.option.sins.greed_death_diamond_min")
				.defineInRange("greed_death_diamond_min", 3, 0, 10000);
		GREED_DEATH_DIAMOND_MAX = builder.comment("死亡时贪婪扣除的最多钻石数")
				.translation("config.summy_reliquary.option.sins.greed_death_diamond_max")
				.defineInRange("greed_death_diamond_max", 8, 0, 10000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.gluttony").push("gluttony");
		GLUTTONY_MEAL_REQUIRED = builder.comment("暴食所需的合格进食次数")
				.translation("config.summy_reliquary.option.sins.gluttony_meal_required")
				.defineInRange("gluttony_meal_required", 10, 0, 1000);
		GLUTTONY_SATURATION_THRESHOLD = builder.comment("单份食物的饱和度须高于此值才计入暴食（点）")
				.translation("config.summy_reliquary.option.sins.gluttony_saturation_threshold")
				.defineInRange("gluttony_saturation_threshold", 8.0D, 0.0D, 100.0D);
		GLUTTONY_KILL_HEAL = builder.comment("暴食击杀后回复的生命（点）")
				.translation("config.summy_reliquary.option.sins.gluttony_kill_heal")
				.defineInRange("gluttony_kill_heal", 2.0D, 0.0D, 1024.0D);
		GLUTTONY_KILL_FOOD = builder.comment("暴食击杀后回复的饥饿值和饱和度（点）")
				.translation("config.summy_reliquary.option.sins.gluttony_kill_food")
				.defineInRange("gluttony_kill_food", 1, 0, 100);
		GLUTTONY_FOOD_CAP = builder.comment("暴食未赎罪时的饥饿值上限（点）")
				.translation("config.summy_reliquary.option.sins.gluttony_food_cap")
				.defineInRange("gluttony_food_cap", 18, 0, 100);
		GLUTTONY_DRAIN_SECONDS = builder.comment("暴食扣除饥饿值和饱和度的间隔（秒）")
				.translation("config.summy_reliquary.option.sins.gluttony_drain_seconds")
				.defineInRange("gluttony_drain_seconds", 20, 1, 3600);
		GLUTTONY_WEAK_FOOD_THRESHOLD = builder.comment("暴食触发缓慢和虚弱的低饥饿门槛（点）")
				.translation("config.summy_reliquary.option.sins.gluttony_weak_food_threshold")
				.defineInRange("gluttony_weak_food_threshold", 10, 0, 100);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.sins.lust").push("lust");
		LUST_BREED_REQUIRED = builder.comment("色欲所需的动物繁殖次数")
				.translation("config.summy_reliquary.option.sins.lust_breed_required")
				.defineInRange("lust_breed_required", 10, 0, 1000);
		LUST_STRIP_ARMOR_PERCENT = builder.comment("色欲攻击时卸下目标护甲的概率（%）")
				.translation("config.summy_reliquary.option.sins.lust_strip_armor_percent")
				.defineInRange("lust_strip_armor_percent", 15, 0, 100);
		LUST_ARMOR_REDUCTION_PERCENT = builder.comment("色欲降低自身护甲和盔甲韧性的比例（%）")
				.translation("config.summy_reliquary.option.sins.lust_armor_reduction_percent")
				.defineInRange("lust_armor_reduction_percent", 30, 0, 90);
		LUST_SELF_STRIP_PERCENT = builder.comment("色欲受击时卸下自身护甲的概率（%）")
				.translation("config.summy_reliquary.option.sins.lust_self_strip_percent")
				.defineInRange("lust_self_strip_percent", 15, 0, 100);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.virtues")
				.comment("佩戴美德并赎清七罪后，可获得七德效果。").push("virtues");
		ENABLE_VIRTUE_EFFECTS = builder.comment("是否启用七德效果")
				.translation("config.summy_reliquary.option.virtues.enable_virtue_effects")
				.define("enable_virtue_effects", true);
		HUMILITY_DAMAGE_BONUS_PERCENT = builder
				.comment("谦逊对生命比例或生命上限高于自身的目标增伤（%）")
				.translation("config.summy_reliquary.option.virtues.humility_damage_bonus_percent")
				.defineInRange("humility_damage_bonus_percent", 15, 0, 1000);
		CHARITY_SPEED_PERCENT_PER_DROP = builder.comment("慷慨每次丢弃物品获得的移速加成（%）")
				.translation("config.summy_reliquary.option.virtues.charity_speed_percent_per_drop")
				.defineInRange("charity_speed_percent_per_drop", 2, 0, 100);
		CHARITY_SPEED_CAP_PERCENT = builder.comment("慷慨的移速加成上限（%）")
				.translation("config.summy_reliquary.option.virtues.charity_speed_cap_percent")
				.defineInRange("charity_speed_cap_percent", 10, 0, 100);
		CHARITY_DURATION_SECONDS = builder.comment("慷慨的移速加成持续时间（秒）")
				.translation("config.summy_reliquary.option.virtues.charity_duration_seconds")
				.defineInRange("charity_duration_seconds", 30, 1, 3600);
		CHASTITY_DURABILITY_PER_SECOND = builder.comment("贞洁每秒修复的装备耐久（点）")
				.translation("config.summy_reliquary.option.virtues.chastity_durability_per_second")
				.defineInRange("chastity_durability_per_second", 1, 0, 100);
		KINDNESS_HEAL_PER_SECOND = builder.comment("善意每秒回复的生命（点）")
				.translation("config.summy_reliquary.option.virtues.kindness_heal_per_second")
				.defineInRange("kindness_heal_per_second", 1.0D, 0.0D, 1024.0D);
		KINDNESS_RADIUS = builder.comment("善意为附近友方回复生命的范围（格）")
				.translation("config.summy_reliquary.option.virtues.kindness_radius")
				.defineInRange("kindness_radius", 7, 1, 64);
		PATIENCE_BONUS_PERCENT_PER_HIT = builder
				.comment("耐心每次近战连击同一目标叠加的增伤（%）")
				.translation("config.summy_reliquary.option.virtues.patience_bonus_percent_per_hit")
				.defineInRange("patience_bonus_percent_per_hit", 6, 0, 100);
		PATIENCE_CAP_PERCENT = builder.comment("耐心的连击增伤上限（%）")
				.translation("config.summy_reliquary.option.virtues.patience_cap_percent")
				.defineInRange("patience_cap_percent", 30, 0, 1000);
		PATIENCE_RESET_SECONDS = builder.comment("耐心的连击增伤保留时间（秒）")
				.translation("config.summy_reliquary.option.virtues.patience_reset_seconds")
				.defineInRange("patience_reset_seconds", 4, 1, 600);
		DILIGENCE_SPEED_PERCENT = builder.comment("勤勉的移动、攻击与挖掘速度加成（%）")
				.translation("config.summy_reliquary.option.virtues.diligence_speed_percent")
				.defineInRange("diligence_speed_percent", 10, 0, 1000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.flawless").push("flawless");
		FLAWLESS_MIN_WEARING_PERCENT = builder
				.comment("获得「纯洁无瑕」所需的七罪之源最低佩戴时长占比（%）")
				.translation("config.summy_reliquary.option.sins.flawless_min_wearing_percent")
				.defineInRange("flawless_min_wearing_percent", 99, 0, 100);
		FLAWLESS_UNWORN_GRACE_SECONDS = builder
				.comment("首次获赠七罪之源后的佩戴计时宽限（秒）")
				.translation("config.summy_reliquary.option.sins.flawless_unworn_grace_seconds")
				.defineInRange("flawless_unworn_grace_seconds", 120, 0, 86400);
		builder.pop();

		builder.translation("config.summy_reliquary.group.sins_and_virtues.the_halo")
				.comment("光环提供属性加成，加成倍率随佩戴的魂印和七罪状态变化。").push("the_halo");
		HALO_MAX_HEALTH = builder.comment("生命上限加成（点）")
				.translation("config.summy_reliquary.option.the_halo.max_health")
				.defineInRange("max_health", 4.0D, 0.0D, 1024.0D);
		HALO_ATTACK_DAMAGE = builder.comment("攻击力加成（点）")
				.translation("config.summy_reliquary.option.the_halo.attack_damage")
				.defineInRange("attack_damage", 2.0D, 0.0D, 1024.0D);
		HALO_ATTACK_SPEED = builder.comment("攻击速度加成（次/秒）")
				.translation("config.summy_reliquary.option.the_halo.attack_speed")
				.defineInRange("attack_speed", 0.2D, 0.0D, 64.0D);
		HALO_ARMOR = builder.comment("护甲加成（点）")
				.translation("config.summy_reliquary.option.the_halo.armor")
				.defineInRange("armor", 2.0D, 0.0D, 1024.0D);
		HALO_ARMOR_TOUGHNESS = builder.comment("盔甲韧性加成（点）")
				.translation("config.summy_reliquary.option.the_halo.armor_toughness")
				.defineInRange("armor_toughness", 2.0D, 0.0D, 1024.0D);
		HALO_MOVEMENT_PERCENT = builder.comment("移动速度加成（%）")
				.translation("config.summy_reliquary.option.the_halo.movement_percent")
				.defineInRange("movement_percent", 10, 0, 1000);
		HALO_BREAK_SPEED_PERCENT = builder.comment("挖掘速度加成（%）")
				.translation("config.summy_reliquary.option.the_halo.break_speed_percent")
				.defineInRange("break_speed_percent", 10, 0, 1000);
		HALO_SIN_MULTIPLIER = builder
				.comment("佩戴七罪之源且有已激活未赎清的罪时的属性倍率")
				.translation("config.summy_reliquary.option.the_halo.sin_multiplier")
				.defineInRange("sin_multiplier", 0.5D, 0.0D, 100.0D);
		HALO_VIRTUE_MULTIPLIER = builder
				.comment("佩戴美德时的光环属性倍率")
				.translation("config.summy_reliquary.option.the_halo.virtue_multiplier")
				.defineInRange("virtue_multiplier", 2.0D, 0.0D, 100.0D);
		HALO_REGEN_THRESHOLD_PERCENT = builder
				.comment("获得启示后，触发生命回复的低血量门槛（最大生命的 %）")
				.translation("config.summy_reliquary.option.the_halo.regen_health_threshold_percent")
				.defineInRange("regen_health_threshold_percent", 50, 1, 100);
		HALO_REGEN_AMPLIFIER = builder.comment("生命回复等级（0 为 I）")
				.translation("config.summy_reliquary.option.the_halo.regen_amplifier")
				.defineInRange("regen_amplifier", 0, 0, 9);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path").push("angel_path");

		builder.translation("config.summy_reliquary.group.angel_path.spirit_altar")
				.comment("灵台由肉体、思想和灵魂三件饰品组成，分别提供生命上限、发光和魂心。").push("spirit_altar");

		builder.translation("config.summy_reliquary.group.angel_path.spirit_altar.body").push("body");
		BODY_HEALTH = builder.comment("肉体和咒印的生命上限加成（点）")
				.translation("config.summy_reliquary.option.spirit_altar.body_health")
				.defineInRange("body_health", 10, 0, 1024);
		BODY_SET_DAMAGE_REDUCTION_PERCENT = builder
				.comment("灵台套装或咒印的受伤减免（%）")
				.translation("config.summy_reliquary.option.spirit_altar.body_set_damage_reduction_percent")
				.defineInRange("body_set_damage_reduction_percent", 20, 0, 100);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.spirit_altar.mind").push("mind");
		GLOW_RADIUS = builder.comment("思想和咒印的发光范围（格）")
				.translation("config.summy_reliquary.option.spirit_altar.glow_radius")
				.defineInRange("glow_radius", 24, 1, 128);
		MIND_BONUS_PERCENT = builder.comment("灵台套装或咒印对发光目标的增伤（%）")
				.translation("config.summy_reliquary.option.spirit_altar.mind_bonus_percent")
				.defineInRange("mind_bonus_percent", 10, 0, 1000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.spirit_altar.soul").push("soul");
		SOUL_HEARTS = builder.comment("灵魂提供的魂心数量")
				.translation("config.summy_reliquary.option.spirit_altar.soul_hearts")
				.defineInRange("soul_hearts", 3, 0, 1024);
		ABSORPTION_PER_SOUL_HEART = builder
				.comment("每颗魂心可吸收的伤害（点）")
				.translation("config.summy_reliquary.option.spirit_altar.absorption_per_soul_heart")
				.defineInRange("absorption_per_soul_heart", 2.0D, 0.0D, 1024.0D);
		SOUL_REFRESH_SECONDS = builder.comment("魂心补满间隔（秒）")
				.translation("config.summy_reliquary.option.spirit_altar.soul_refresh_seconds")
				.defineInRange("soul_refresh_seconds", 30, 1, 3600);
		ENABLE_SOUL_HEART_HUD = builder
				.comment("是否显示蓝色魂心")
				.translation("config.summy_reliquary.option.spirit_altar.enable_soul_heart_hud")
				.define("enable_soul_heart_hud", true);
		SOUL_HEART_HUD_LAYOUT = builder
				.comment("额外心条布局（auto 自动，vanilla 原版，single_row 单排血条，classic_row 经典状态条）")
				.translation("config.summy_reliquary.option.spirit_altar.soul_heart_hud_layout")
				.define("soul_heart_hud_layout", "auto");
		SOUL_HEART_HUD_OFFSET_Y = builder
				.comment("额外心条的上下偏移（像素，正数向下，负数向上）")
				.translation("config.summy_reliquary.option.spirit_altar.soul_heart_hud_offset_y")
				.defineInRange("soul_heart_hud_offset_y", 0, -40, 40);
		SOUL_SHATTER_KNOCKBACK = builder
				.comment("魂心耗尽时的击退强度")
				.translation("config.summy_reliquary.option.spirit_altar.soul_shatter_knockback")
				.defineInRange("soul_shatter_knockback", 2.0D, 0.0D, 20.0D);
		SOUL_SHATTER_RADIUS = builder.comment("魂心耗尽时的击退半径（格）")
				.translation("config.summy_reliquary.option.spirit_altar.soul_shatter_radius")
				.defineInRange("soul_shatter_radius", 7, 1, 64);
		SOUL_SHATTER_INVULNERABLE_SECONDS = builder
				.comment("魂心耗尽后的无敌时间（秒）")
				.translation("config.summy_reliquary.option.spirit_altar.soul_shatter_invulnerable_seconds")
				.defineInRange("soul_shatter_invulnerable_seconds", 5.0D, 0.0D, 60.0D);
		DEATH_IMMUNITY_PERCENT = builder.comment("灵台套装或咒印的免死概率（%）")
				.translation("config.summy_reliquary.option.spirit_altar.death_immunity_percent")
				.defineInRange("death_immunity_percent", 20, 0, 100);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.habit")
				.comment("修女服是天使路线的背饰，提供护甲和魂心，受击时可缩短技能冷却。").push("habit");
		ENABLE_HABIT = builder.comment("是否启用修女服效果")
				.translation("config.summy_reliquary.option.habit.enable_habit")
				.define("enable_habit", true);
		HABIT_SOUL_HEARTS = builder.comment("佩戴时提供的魂心数量")
				.translation("config.summy_reliquary.option.habit.habit_soul_hearts")
				.defineInRange("habit_soul_hearts", 2, 0, 100);
		HABIT_ARMOR = builder.comment("佩戴时增加的护甲值（点）")
				.translation("config.summy_reliquary.option.habit.habit_armor")
				.defineInRange("habit_armor", 2.0D, 0.0D, 1024.0D);
		HABIT_CHARGE_PERCENT = builder
				.comment("每次受击推进的冷却比例（各技能总冷却的 %）")
				.translation("config.summy_reliquary.option.habit.habit_charge_percent")
				.defineInRange("habit_charge_percent", 10.0D, 0.0D, 100.0D);
		HABIT_CHARGE_MIN_SECONDS = builder
				.comment("每次受击推进的冷却时间下限（秒）")
				.translation("config.summy_reliquary.option.habit.habit_charge_min_seconds")
				.defineInRange("habit_charge_min_seconds", 1.0D, 0.0D, 600.0D);
		HABIT_CHARGE_INTERVAL_TICKS = builder
				.comment("两次受击充能的最短间隔（游戏刻）")
				.translation("config.summy_reliquary.option.habit.habit_charge_interval_ticks")
				.defineInRange("habit_charge_interval_ticks", 10, 1, 200);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.blessing")
				.comment("救恩在佩戴者周围形成领域，审判停留过久的目标。").push("blessing");
		SALVATION_RADIUS = builder.comment("救恩领域半径（格）")
				.translation("config.summy_reliquary.option.blessing.salvation_radius")
				.defineInRange("salvation_radius", 3.0D, 0.5D, 32.0D);
		SALVATION_RADIUS_EXTENDED = builder.comment("同时佩戴终末天启时的领域半径（格）")
				.translation("config.summy_reliquary.option.blessing.salvation_extended_radius")
				.defineInRange("salvation_extended_radius", 4.0D, 0.5D, 32.0D);
		SALVATION_LOCK_SECONDS = builder.comment("触发审判所需的领域内停留时间（秒）")
				.translation("config.summy_reliquary.option.blessing.salvation_lock_seconds")
				.defineInRange("salvation_lock_seconds", 1.0D, 0.1D, 60.0D);
		SALVATION_DAMAGE = builder.comment("每次审判的伤害（点）")
				.translation("config.summy_reliquary.option.blessing.salvation_damage")
				.defineInRange("salvation_damage", 7, 0, 10000);
		SALVATION_COOLDOWN_SECONDS = builder.comment("同一目标两次审判的间隔（秒）")
				.translation("config.summy_reliquary.option.blessing.salvation_cooldown_seconds")
				.defineInRange("salvation_cooldown_seconds", 0.5D, 0.05D, 60.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.holy_light")
				.comment("圣光饰品和圣光短矛命中时有概率降下圣光，炽天使之枪投掷命中会引发圣光爆发。").push("holy_light");
		ENABLE_HOLY_LIGHT = builder.comment("是否启用命中触发的圣光")
				.translation("config.summy_reliquary.option.holy_light.enable_holy_light")
				.define("enable_holy_light", true);
		HOLY_LIGHT_CHANCE_PERCENT = builder.comment("佩戴圣光时的触发概率（%）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_chance_percent")
				.defineInRange("holy_light_chance_percent", 15, 0, 100);
		HOLY_LIGHT_CHANCE_PERCENT_GODHEAD = builder
				.comment("同时佩戴神性时的圣光触发概率（%）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_chance_percent_godhead")
				.defineInRange("holy_light_chance_percent_godhead", 25, 0, 100);
		HOLY_LIGHT_DAMAGE_PERCENT = builder.comment("圣光伤害占本次命中减伤前伤害的比例（%）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_damage_percent")
				.defineInRange("holy_light_damage_percent", 150, 0, 10000);
		HOLY_LIGHT_RADIUS = builder.comment("圣光余波与投掷强化的半径（格）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_radius")
				.defineInRange("holy_light_radius", 1.75D, 0.0D, 64.0D);
		HOLY_LIGHT_SECONDARY_PERCENT = builder.comment("次目标承受的圣光余波或投掷强化比例（%）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_secondary_percent")
				.defineInRange("holy_light_secondary_percent", 85, 0, 100);
		HOLY_LIGHT_CHANCE_PERCENT_SPEAR = builder
				.comment("圣光短矛命中与炽天使之枪投掷撞击的基础圣光概率（%）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_chance_percent_spear")
				.defineInRange("holy_light_chance_percent_spear", 10, 0, 100);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.holy_mantle")
				.comment("神圣斗篷是天使路线的加护饰品，可在受击后提供短暂无敌。").push("holy_mantle");
		ENABLE_HOLY_MANTLE = builder.comment("是否启用神圣斗篷")
				.translation("config.summy_reliquary.option.holy_mantle.enable_holy_mantle")
				.define("enable_holy_mantle", true);
		HOLY_MANTLE_INVULNERABLE_SECONDS = builder.comment("受击后的无敌时间（秒）")
				.translation("config.summy_reliquary.option.holy_mantle.holy_mantle_invulnerable_seconds")
				.defineInRange("holy_mantle_invulnerable_seconds", 1.0D, 0.05D, 60.0D);
		HOLY_MANTLE_INVULNERABLE_SECONDS_GODHEAD = builder
				.comment("同时佩戴神性时的无敌时间（秒）")
				.translation("config.summy_reliquary.option.holy_mantle.holy_mantle_invulnerable_seconds_godhead")
				.defineInRange("holy_mantle_invulnerable_seconds_godhead", 1.5D, 0.05D, 60.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.sacred_heart")
				.comment("圣心是天使路线的加护饰品，可提升属性，并使射出的箭矢追踪目标。").push("sacred_heart");
		SACRED_HEART_MAX_HEALTH = builder.comment("生命上限加成（点）")
				.translation("config.summy_reliquary.option.sacred_heart.max_health")
				.defineInRange("max_health", 10.0D, 0.0D, 1024.0D);
		SACRED_HEART_ARMOR = builder.comment("护甲加成（点）")
				.translation("config.summy_reliquary.option.sacred_heart.armor")
				.defineInRange("armor", 5.0D, 0.0D, 1024.0D);
		SACRED_HEART_TOUGHNESS = builder.comment("盔甲韧性加成（点）")
				.translation("config.summy_reliquary.option.sacred_heart.armor_toughness")
				.defineInRange("armor_toughness", 5.0D, 0.0D, 1024.0D);
		SACRED_HEART_ATTACK_SPEED = builder.comment("攻击速度加成（次/秒）")
				.translation("config.summy_reliquary.option.sacred_heart.attack_speed")
				.defineInRange("attack_speed", 0.5D, 0.0D, 64.0D);
		SACRED_HEART_MOVEMENT_PERCENT = builder.comment("移动速度加成（%）")
				.translation("config.summy_reliquary.option.sacred_heart.movement_percent")
				.defineInRange("movement_percent", 15, 0, 1000);
		SACRED_HEART_BREAK_SPEED_PERCENT = builder.comment("挖掘速度加成（%）")
				.translation("config.summy_reliquary.option.sacred_heart.break_speed_percent")
				.defineInRange("break_speed_percent", 15, 0, 1000);
		SACRED_HEART_DAMAGE_PERCENT = builder.comment("造成伤害加成（%）")
				.translation("config.summy_reliquary.option.sacred_heart.damage_percent")
				.defineInRange("damage_percent", 30, 0, 10000);
		SACRED_HEART_ARROW_RADIUS = builder.comment("以箭矢为中心的追踪半径（格）")
				.translation("config.summy_reliquary.option.sacred_heart.arrow_homing_radius")
				.defineInRange("arrow_homing_radius", 8.0D, 1.0D, 64.0D);
		SACRED_HEART_ARROW_RADIUS_GODHEAD = builder
				.comment("同时佩戴神性时的箭矢追踪半径（格）")
				.translation("config.summy_reliquary.option.sacred_heart.arrow_homing_radius_godhead")
				.defineInRange("arrow_homing_radius_godhead", 12.0D, 1.0D, 128.0D);
		ENABLE_ARROW_HOMING = builder.comment("是否启用箭矢追踪")
				.translation("config.summy_reliquary.option.sacred_heart.enable_arrow_homing")
				.define("enable_arrow_homing", true);
		SACRED_HEART_THROW_SPEED_PERCENT = builder
				.comment("圣光短矛和炽天使之枪的投掷初速加成（%）")
				.translation("config.summy_reliquary.option.sacred_heart.throw_speed_bonus_percent")
				.defineInRange("throw_speed_bonus_percent", 25, 0, 1000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.godhead")
				.comment("神性继承终末天启的能力，并提供光环审判、环境免疫和免死保护。").push("godhead");
		ENABLE_GODHEAD = builder.comment("是否启用神性")
				.translation("config.summy_reliquary.option.godhead.enable_godhead")
				.define("enable_godhead", true);
		GODHEAD_BEAM_CHARGE_SECONDS = builder.comment("启示之光的蓄力时间（秒）")
				.translation("config.summy_reliquary.option.godhead.beam_charge_seconds")
				.defineInRange("beam_charge_seconds", 1.5D, 0.1D, 60.0D);
		GODHEAD_BEAM_COOLDOWN_SECONDS = builder.comment("启示之光的冷却时间（秒）")
				.translation("config.summy_reliquary.option.godhead.beam_cooldown_seconds")
				.defineInRange("beam_cooldown_seconds", 5.0D, 0.0D, 3600.0D);
		GODHEAD_BEAM_RADIUS = builder.comment("启示之光的光柱半径（格）")
				.translation("config.summy_reliquary.option.godhead.beam_radius")
				.defineInRange("beam_radius", 3, 0, 32);
		GODHEAD_BEAM_LENGTH = builder.comment("启示之光的射程（格）")
				.translation("config.summy_reliquary.option.godhead.beam_length")
				.defineInRange("beam_length", 35, 1, 128);
		GODHEAD_SALVATION_RADIUS = builder.comment("佩戴神性时的救恩领域半径（格）")
				.translation("config.summy_reliquary.option.godhead.salvation_radius")
				.defineInRange("salvation_radius", 5.0D, 0.5D, 32.0D);
		GODHEAD_AURA_RADIUS = builder.comment("神性光环半径（格）")
				.translation("config.summy_reliquary.option.godhead.aura_radius")
				.defineInRange("aura_radius", 8.0D, 0.5D, 32.0D);
		GODHEAD_AURA_DAMAGE = builder.comment("神性光环每次结算的伤害（点）")
				.translation("config.summy_reliquary.option.godhead.aura_damage")
				.defineInRange("aura_damage", 2, 0, 10000);
		GODHEAD_DAMAGE_PERCENT = builder.comment("造成伤害加成（%）")
				.translation("config.summy_reliquary.option.godhead.damage_percent")
				.defineInRange("damage_percent", 20, 0, 10000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.revelation_progression").push("revelation_progression");
		REVEAL_SECONDS = builder.comment("揭示坐标所需的累计佩戴时间（秒）")
				.translation("config.summy_reliquary.option.revelation.reveal_seconds")
				.defineInRange("reveal_seconds", 600, 1, 86400);
		REVEAL_RADIUS = builder.comment("揭示坐标距世界出生点的最大距离（格）")
				.translation("config.summy_reliquary.option.revelation.coordinate_radius")
				.defineInRange("coordinate_radius", 1000, 1, 100000);
		STAR_ATTACK_SPEED_PERCENT = builder.comment("伯列恒之星、终末天启与神性的攻击速度加成（%）")
				.translation("config.summy_reliquary.option.revelation.attack_speed_percent")
				.defineInRange("attack_speed_percent", 20, 0, 1000);
		STAR_DAMAGE_PERCENT = builder.comment("伯列恒之星与终末天启的造成伤害加成（%）")
				.translation("config.summy_reliquary.option.revelation.damage_percent")
				.defineInRange("damage_percent", 20, 0, 1000);
		FINAL_SOUL_HEARTS = builder.comment("终末天启与神性提供的魂心数量")
				.translation("config.summy_reliquary.option.revelation.final_soul_hearts")
				.defineInRange("final_soul_hearts", 2, 0, 1024);
		TRANSFORM_RADIUS = builder.comment("转化时允许偏离揭示坐标的水平距离（格）")
				.translation("config.summy_reliquary.option.revelation.transform_radius")
				.defineInRange("transform_radius", 8, 1, 128);
		TRANSFORM_SECONDS = builder.comment("完成转化需持续满足条件的时间（秒）")
				.translation("config.summy_reliquary.option.revelation.transform_seconds")
				.defineInRange("transform_seconds", 5, 1, 3600);
		TRANSFORM_MAX_MOVE_BLOCKS = builder
				.comment("转化计时中允许的最大移动距离（格）")
				.translation("config.summy_reliquary.option.revelation.transform_max_move_blocks")
				.defineInRange("transform_max_move_blocks", 1.0D, 0.05D, 64.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.revelation_beam").push("revelation_beam");
		BEAM_LENGTH = builder.comment("启示之光的光柱长度（格）")
				.translation("config.summy_reliquary.option.revelation.beam_length")
				.defineInRange("beam_length", 21, 1, 128);
		BEAM_RADIUS = builder.comment("启示之光的光柱半径（格）")
				.translation("config.summy_reliquary.option.revelation.beam_radius")
				.defineInRange("beam_radius", 2, 0, 32);
		BEAM_DAMAGE_PER_TICK = builder
				.comment("启示之光每次结算的伤害（点）")
				.translation("config.summy_reliquary.option.revelation.beam_damage_per_tick")
				.defineInRange("beam_damage_per_tick", 7, 0, 10000);
		BEAM_DURATION_SECONDS = builder.comment("启示之光的照射时长（秒）")
				.translation("config.summy_reliquary.option.revelation.beam_duration_seconds")
				.defineInRange("beam_duration_seconds", 1.5D, 0.1D, 60.0D);
		BEAM_DAMAGE_INTERVAL_SECONDS = builder.comment("启示之光的伤害结算间隔（秒）")
				.translation("config.summy_reliquary.option.revelation.beam_damage_interval_seconds")
				.defineInRange("beam_damage_interval_seconds", 0.1D, 0.05D, 10.0D);
		BEAM_CHARGE_SECONDS = builder.comment("启示之光的蓄力时间（秒）")
				.translation("config.summy_reliquary.option.revelation.beam_charge_seconds")
				.defineInRange("beam_charge_seconds", 2.5D, 0.1D, 60.0D);
		BEAM_COOLDOWN_SECONDS = builder.comment("发射启示之光后的冷却时间（秒）")
				.translation("config.summy_reliquary.option.revelation.beam_cooldown_seconds")
				.defineInRange("beam_cooldown_seconds", 10, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.angel_path.revelation_light")
				.comment("启示伤害可施加启示之光，带有此状态的生物死亡时有概率掉落心之碎片。").push("revelation_light");
		ENABLE_REVELATION_LIGHT_BUFF = builder
				.comment("启示伤害是否施加启示之光")
				.translation("config.summy_reliquary.option.revelation_light.enable_buff")
				.define("enable_buff", true);
		REVELATION_LIGHT_BUFF_SECONDS = builder.comment("启示之光状态持续时间（秒）")
				.translation("config.summy_reliquary.option.revelation_light.buff_seconds")
				.defineInRange("buff_seconds", 7.0D, 0.1D, 600.0D);
		ENABLE_HEART_SHARD_DROP = builder.comment("是否启用心之碎片掉落")
				.translation("config.summy_reliquary.option.revelation_light.enable_heart_shard_drop")
				.define("enable_heart_shard_drop", true);
		HEART_SHARD_DROP_CHANCE = builder.comment("普通生物掉落心之碎片的概率（%）")
				.translation("config.summy_reliquary.option.revelation_light.drop_chance_percent")
				.defineInRange("drop_chance_percent", 0.5D, 0.0D, 100.0D);
		HEART_SHARD_BOSS_CHANCE = builder.comment("凋灵和监守者掉落心之碎片的概率（%）")
				.translation("config.summy_reliquary.option.revelation_light.boss_chance_percent")
				.defineInRange("boss_chance_percent", 5.0D, 0.0D, 100.0D);
		HEART_SHARD_DRAGON_CHANCE = builder.comment("末影龙掉落心之碎片的概率（%）")
				.translation("config.summy_reliquary.option.revelation_light.dragon_chance_percent")
				.defineInRange("dragon_chance_percent", 20.0D, 0.0D, 100.0D);
		LOG_DROP_CHECKS = builder
				.comment("是否记录心之碎片的掉落判定")
				.translation("config.summy_reliquary.option.revelation_light.log_drop_checks")
				.define("log_drop_checks", true);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path").push("demon_path");

		builder.translation("config.summy_reliquary.group.demon_path.demon_deal")
				.comment("持有五芒星时，可在灵魂沙峡谷触发对话并蓄力签约。").push("demon_deal");
		ENABLE_DEMON_DEAL = builder.comment("是否启用交易对话和签约")
				.translation("config.summy_reliquary.option.demon_deal.enable_demon_deal")
				.define("enable_demon_deal", true);
		DEMON_BIOME_DWELL_SECONDS = builder.comment("触发对话所需的峡谷连续停留时间（秒）")
				.translation("config.summy_reliquary.option.demon_deal.biome_dwell_seconds")
				.defineInRange("biome_dwell_seconds", 5, 1, 3600);
		DEMON_CHARGE_SECONDS = builder.comment("长按使用键签约所需的蓄力时间（秒）")
				.translation("config.summy_reliquary.option.demon_deal.charge_seconds")
				.defineInRange("charge_seconds", 5.0D, 0.1D, 60.0D);
		DEMON_LINE_DELAY_TICKS = builder.comment("对话相邻两句的间隔（游戏刻）")
				.translation("config.summy_reliquary.option.demon_deal.line_delay_ticks")
				.defineInRange("line_delay_ticks", 40, 1, 400);
		DEMON_ERROR_COOLDOWN_SECONDS = builder.comment("地点错误提示的最短间隔（秒）")
				.translation("config.summy_reliquary.option.demon_deal.error_message_cooldown_seconds")
				.defineInRange("error_message_cooldown_seconds", 5, 0, 3600);
		DEMON_CHARGE_FOV_SCALE = builder
				.comment("签约蓄力时的最大视野收缩比例（0.2 表示 20%）")
				.translation("config.summy_reliquary.option.demon_deal.charge_fov_scale")
				.defineInRange("charge_fov_scale", 0.20D, 0.0D, 0.9D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.demon_pact")
				.comment("签订恶魔契约后会佩戴契约饰品，可通过献祭、诅咒和邪恶度获得强化。").push("demon_pact");

		builder.translation("config.summy_reliquary.group.demon_path.demon_pact.attributes").push("attributes");
		ENABLE_DEMON_PACT = builder.comment("是否启用恶魔契约效果")
				.translation("config.summy_reliquary.option.demon_pact.enable_demon_pact")
				.define("enable_demon_pact", true);
		PACT_VILLAGER_DAMAGE = builder
				.comment("当份契约完成献祭前，攻击村民的额外真伤（点）")
				.translation("config.summy_reliquary.option.demon_pact.villager_sacrifice_damage")
				.defineInRange("villager_sacrifice_damage", 10000.0D, 0.0D, 1000000.0D);
		PACT_DAMAGE_PERCENT = builder.comment("契约的造成伤害加成（%）")
				.translation("config.summy_reliquary.option.demon_pact.damage_percent")
				.defineInRange("damage_percent", 16.0D, 0.0D, 1000.0D);
		PACT_ATTACK_SPEED_PERCENT = builder.comment("契约的攻击速度加成（%）")
				.translation("config.summy_reliquary.option.demon_pact.attack_speed_percent")
				.defineInRange("attack_speed_percent", 16.0D, 0.0D, 1000.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.demon_pact.black_hearts").push("black_hearts");
		PACT_BLACK_HEARTS = builder.comment("契约提供的基础黑心数量")
				.translation("config.summy_reliquary.option.demon_pact.black_hearts")
				.defineInRange("black_hearts", 2.0D, 0.0D, 100.0D);
		PACT_ABSORPTION_PER_HEART = builder.comment("每颗黑心可吸收的伤害（点）")
				.translation("config.summy_reliquary.option.demon_pact.absorption_per_black_heart")
				.defineInRange("absorption_per_black_heart", 2.0D, 0.0D, 100.0D);
		BLACK_SHATTER_INVULNERABLE_SECONDS = builder
				.comment("黑心耗尽后的无敌时间（秒）")
				.translation("config.summy_reliquary.option.demon_pact.black_shatter_invulnerable_seconds")
				.defineInRange("black_shatter_invulnerable_seconds", 0.5D, 0.0D, 60.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.demon_pact.curses").push("curses");
		PACT_HEALTH_PER_CURSE_PERCENT = builder.comment("每条生效诅咒的生命上限加成（%）")
				.translation("config.summy_reliquary.option.demon_pact.health_per_curse_percent")
				.defineInRange("health_per_curse_percent", 2.0D, 0.0D, 1000.0D);
		PACT_SPEED_PER_CURSE_PERCENT = builder.comment("每条生效诅咒的移动速度加成（%）")
				.translation("config.summy_reliquary.option.demon_pact.speed_per_curse_percent")
				.defineInRange("speed_per_curse_percent", 2.0D, 0.0D, 1000.0D);
		PACT_MAX_EFFECTIVE_CURSES = builder.comment("计入属性和吸血加成的诅咒上限，含已激活的七罪")
				.translation("config.summy_reliquary.option.demon_pact.max_effective_curses")
				.defineInRange("max_effective_curses", 20, 1, 100);
		PACT_SPEED_CAP_PERCENT = builder.comment("诅咒提供的移动速度加成上限（%）")
				.translation("config.summy_reliquary.option.demon_pact.speed_cap_percent")
				.defineInRange("speed_cap_percent", 30.0D, 0.0D, 100.0D);
		PACT_LIFESTEAL_CURSE_THRESHOLD = builder.comment("解锁生命吸取所需的最少装备诅咒数")
				.translation("config.summy_reliquary.option.demon_pact.lifesteal_curse_threshold")
				.defineInRange("lifesteal_curse_threshold", 3, 0, 100);
		PACT_LIFESTEAL_PERCENT = builder.comment("达到诅咒门槛时的基础吸血比例（%）")
				.translation("config.summy_reliquary.option.demon_pact.lifesteal_percent")
				.defineInRange("lifesteal_percent", 6.0D, 0.0D, 1000.0D);
		PACT_LIFESTEAL_PER_EXTRA_CURSE_PERCENT = builder
				.comment("每超过门槛一条有效诅咒的吸血加成（百分点）")
				.translation("config.summy_reliquary.option.demon_pact.lifesteal_per_extra_curse_percent")
				.defineInRange("lifesteal_per_extra_curse_percent", 0.5D, 0.0D, 10.0D);
		PACT_LIFESTEAL_CAP_PERCENT = builder.comment("吸血比例上限（%）")
				.translation("config.summy_reliquary.option.demon_pact.lifesteal_cap_percent")
				.defineInRange("lifesteal_cap_percent", 12.0D, 0.0D, 100.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.demon_pact.evil").push("evil");
		EVIL_MAX = builder.comment("邪恶度上限")
				.translation("config.summy_reliquary.option.demon_pact.evil_max")
				.defineInRange("evil_max", 1000, 1, 1000000);
		EVIL_PER_POINT_PERCENT = builder
				.comment("每点邪恶度的加成（%，奇数点加伤害，偶数点加攻速）")
				.translation("config.summy_reliquary.option.demon_pact.evil_per_point_percent")
				.defineInRange("evil_per_point_percent", 0.1D, 0.0D, 10.0D);
		EVIL_FRIENDLY = builder.comment("击杀友善生物获得的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_friendly")
				.defineInRange("evil_friendly", 1.0D, 0.0D, 1000.0D);
		EVIL_NEUTRAL = builder.comment("击杀中立生物获得的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_neutral")
				.defineInRange("evil_neutral", 0.5D, 0.0D, 1000.0D);
		EVIL_HOSTILE = builder.comment("击杀敌对生物获得的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_hostile")
				.defineInRange("evil_hostile", 0.1D, 0.0D, 1000.0D);
		EVIL_WARDEN_WITHER = builder.comment("击杀监守者或凋灵获得的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_warden_wither")
				.defineInRange("evil_warden_wither", 10.0D, 0.0D, 10000.0D);
		EVIL_DRAGON = builder.comment("击杀末影龙获得的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_dragon")
				.defineInRange("evil_dragon", 20.0D, 0.0D, 10000.0D);
		EVIL_DAILY_CAP = builder.comment("每游戏日可获得的邪恶度上限")
				.translation("config.summy_reliquary.option.demon_pact.evil_daily_cap")
				.defineInRange("evil_daily_cap", 100.0D, 0.0D, 100000.0D);
		EVIL_DAILY_DECAY = builder.comment("未满时每日扣除的基础邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.evil_daily_decay")
				.defineInRange("evil_daily_decay", 5.0D, 0.0D, 10000.0D);
		EVIL_FRIENDLY_DAILY_CAP = builder.comment("击杀友善生物每日可获得的邪恶度上限")
				.translation("config.summy_reliquary.option.demon_pact.evil_friendly_daily_cap")
				.defineInRange("evil_friendly_daily_cap", 20.0D, 0.0D, 100000.0D);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.ceremonial_robes").push("ceremonial_robes");
		ENABLE_ROBE = builder.comment("是否启用仪式法袍")
				.translation("config.summy_reliquary.option.demon_pact.enable_robe")
				.define("enable_robe", true);
		ROBE_BLACK_HEARTS = builder.comment("仪式法袍提供的额外黑心数量")
				.translation("config.summy_reliquary.option.demon_pact.robe_black_hearts")
				.defineInRange("robe_black_hearts", 2.0D, 0.0D, 100.0D);
		ROBE_ATTACK_DAMAGE = builder.comment("仪式法袍的攻击力加成（点）")
				.translation("config.summy_reliquary.option.demon_pact.robe_attack_damage")
				.defineInRange("robe_attack_damage", 2.0D, 0.0D, 1024.0D);
		ROBE_DAILY_DECAY = builder.comment("佩戴仪式法袍时每日自然减少的邪恶度")
				.translation("config.summy_reliquary.option.demon_pact.robe_daily_decay")
				.defineInRange("robe_daily_decay", 3.0D, 0.0D, 10000.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.satanic_bible").push("satanic_bible");
		ENABLE_SATANIC_BIBLE = builder.comment("是否启用撒旦圣经的转化和效果")
				.translation("config.summy_reliquary.option.demon_pact.enable_satanic_bible")
				.define("enable_satanic_bible", true);
		SATANIC_BIBLE_BLACK_HEARTS = builder.comment("撒旦圣经提供的额外黑心数量")
				.translation("config.summy_reliquary.option.demon_pact.satanic_bible_black_hearts")
				.defineInRange("satanic_bible_black_hearts", 1.0D, 0.0D, 100.0D);
		SATANIC_REFILL_SECONDS = builder.comment("佩戴撒旦圣经时补满黑心的间隔（秒）")
				.translation("config.summy_reliquary.option.demon_pact.satanic_pact_refill_seconds")
				.defineInRange("satanic_pact_refill_seconds", 30, 1, 3600);
		SATANIC_SHATTER_RADIUS = builder.comment("黑心爆发半径（格）")
				.translation("config.summy_reliquary.option.demon_pact.satanic_pact_shatter_radius")
				.defineInRange("satanic_pact_shatter_radius", 18, 1, 64);
		SATANIC_SHATTER_DAMAGE = builder.comment("佩戴撒旦圣经时黑心破碎的伤害（点）")
				.translation("config.summy_reliquary.option.demon_pact.satanic_pact_shatter_damage")
				.defineInRange("satanic_pact_shatter_damage", 24.0D, 0.0D, 100000.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.the_mark").push("the_mark");
		MARK_SHATTER_DAMAGE = builder.comment("佩戴咒印时的黑心爆发伤害（点，0 沿用基础值）")
				.translation("config.summy_reliquary.option.demon_pact.mark_shatter_damage")
				.defineInRange("mark_shatter_damage", 40.0D, 0.0D, 100000.0D);
		MARK_SHATTER_DAMAGE_ABADDON = builder
				.comment("同戴咒印与亚巴顿时的黑心爆发伤害（点，0 跳过此档）")
				.translation("config.summy_reliquary.option.demon_pact.mark_shatter_damage_abaddon")
				.defineInRange("mark_shatter_damage_abaddon", 60.0D, 0.0D, 100000.0D);
		MARK_STOPS_EVIL_DECAY = builder.comment("佩戴咒印时是否停止邪恶度自然衰减")
				.translation("config.summy_reliquary.option.demon_pact.mark_stops_evil_decay")
				.define("mark_stops_evil_decay", true);
		MARK_BLACK_HEARTS = builder.comment("咒印提供的额外黑心数量")
				.translation("config.summy_reliquary.option.demon_pact.mark_black_hearts")
				.defineInRange("mark_black_hearts", 3.0D, 0.0D, 100.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.vengeful_spirit").push("vengeful_spirit");
		VENGEFUL_HELLFIRE_DAMAGE = builder.comment("复仇之魂每秒造成的狱火伤害（点）")
				.translation("config.summy_reliquary.option.demon_pact.vengeful_hellfire_damage")
				.defineInRange("vengeful_hellfire_damage", 6.0D, 0.0D, 100000.0D);
		VENGEFUL_HELLFIRE_RADIUS = builder.comment("复仇之魂的狱火范围（格）")
				.translation("config.summy_reliquary.option.demon_pact.vengeful_hellfire_radius")
				.defineInRange("vengeful_hellfire_radius", 3, 1, 32);
		VENGEFUL_HELLFIRE_RADIUS_BRIMSTONE = builder
				.comment("复仇之魂与硫磺火同戴时的狱火范围（格）")
				.translation("config.summy_reliquary.option.demon_pact.vengeful_hellfire_radius_brimstone")
				.defineInRange("vengeful_hellfire_radius_brimstone", 4, 1, 32);
		VENGEFUL_HELLFIRE_RADIUS_ABADDON = builder
				.comment("复仇之魂与亚巴顿同戴时的狱火范围（格）")
				.translation("config.summy_reliquary.option.demon_pact.vengeful_hellfire_radius_abaddon")
				.defineInRange("vengeful_hellfire_radius_abaddon", 5, 1, 64);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.night_wraith").push("night_wraith");
		NIGHT_WRAITH_MOVEMENT_PERCENT = builder.comment("夜之幽魂与玄秘魔眼的移动速度加成（%）")
				.translation("config.summy_reliquary.option.demon_pact.night_wraith_movement_percent")
				.defineInRange("night_wraith_movement_percent", 20.0D, 0.0D, 1000.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.occult_eye")
				.comment("佩戴玄秘魔眼后，注视生物可使其恐惧，并提高对其造成的伤害。").push("occult_eye");
		ENABLE_OCCULT_EYE = builder.comment("是否启用玄秘魔眼效果")
				.translation("config.summy_reliquary.option.occult_eye.enable_occult_eye")
				.define("enable_occult_eye", true);
		FEAR_RADIUS = builder.comment("注视判定的最远距离（格）")
				.translation("config.summy_reliquary.option.occult_eye.fear_radius")
				.defineInRange("fear_radius", 24, 1, 128);
		FEAR_SECONDS = builder.comment("每次施加的恐惧持续时间（秒）")
				.translation("config.summy_reliquary.option.occult_eye.fear_seconds")
				.defineInRange("fear_seconds", 6, 1, 600);
		FEAR_AFFECTS_PLAYERS = builder.comment("恐惧是否影响玩家")
				.translation("config.summy_reliquary.option.occult_eye.fear_affects_players")
				.define("fear_affects_players", true);
		FEAR_GLOW = builder.comment("是否使注视目标发光")
				.translation("config.summy_reliquary.option.occult_eye.fear_glow")
				.define("fear_glow", true);
		FEAR_GLOW_AFFECTS_PLAYERS = builder.comment("注视时是否使玩家发光")
				.translation("config.summy_reliquary.option.occult_eye.fear_glow_affects_players")
				.define("fear_glow_affects_players", true);
		FEAR_DAMAGE_MULTIPLIER = builder.comment("对注视目标的伤害倍率")
				.translation("config.summy_reliquary.option.occult_eye.fear_damage_multiplier")
				.defineInRange("fear_damage_multiplier", 1.3D, 1.0D, 100.0D);
		FEAR_DARKNESS = builder.comment("恐惧是否附带黑暗")
				.translation("config.summy_reliquary.option.occult_eye.fear_darkness")
				.define("fear_darkness", true);
		FEAR_BLINDNESS_LEGACY = builder.comment("旧版黑暗开关，设为 false 仍会关闭黑暗效果")
				.translation("config.summy_reliquary.option.occult_eye.fear_blindness")
				.define("fear_blindness", true);
		FEAR_MINING_FATIGUE_AMPLIFIER = builder.comment("恐惧附带的挖掘疲劳等级（0 为 I）")
				.translation("config.summy_reliquary.option.occult_eye.fear_mining_fatigue_amplifier")
				.defineInRange("fear_mining_fatigue_amplifier", 2, 0, 9);
		FEAR_SLOWNESS_AMPLIFIER = builder.comment("恐惧附带的缓慢等级（0 为 I）")
				.translation("config.summy_reliquary.option.occult_eye.fear_slowness_amplifier")
				.defineInRange("fear_slowness_amplifier", 5, 0, 9);
		FEAR_WEAKNESS_AMPLIFIER = builder.comment("恐惧附带的虚弱等级（0 为 I）")
				.translation("config.summy_reliquary.option.occult_eye.fear_weakness_amplifier")
				.defineInRange("fear_weakness_amplifier", 9, 0, 9);
		FEAR_FREEZE_WITH_ABADDON = builder
				.comment("同时佩戴亚巴顿时，恐惧是否使目标无法移动")
				.translation("config.summy_reliquary.option.occult_eye.fear_freeze_with_abaddon")
				.define("fear_freeze_with_abaddon", true);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.betrayal")
				.comment("背叛是恶魔路线的加护栏位饰品，可让附近的敌对生物互相攻击。").push("betrayal");
		ENABLE_BETRAYAL = builder.comment("是否启用背叛效果")
				.translation("config.summy_reliquary.option.betrayal.enable_betrayal")
				.define("enable_betrayal", true);
		BETRAYAL_RADIUS = builder.comment("以佩戴者为中心的作用半径（格）")
				.translation("config.summy_reliquary.option.betrayal.betrayal_radius")
				.defineInRange("betrayal_radius", 8, 1, 64);
		BETRAYAL_CHANCE_PER_TICK = builder
				.comment("每只敌对生物每游戏刻的触发概率（%）")
				.translation("config.summy_reliquary.option.betrayal.betrayal_chance_per_tick")
				.defineInRange("betrayal_chance_per_tick", 0.5D, 0.0D, 100.0D);
		BETRAYAL_MIN_ENEMIES = builder.comment("触发所需的最少敌对生物数")
				.translation("config.summy_reliquary.option.betrayal.betrayal_min_enemies")
				.defineInRange("betrayal_min_enemies", 2, 2, 64);
		BETRAYAL_TAUNT_SECONDS = builder.comment("效果最长持续时间（秒）")
				.translation("config.summy_reliquary.option.betrayal.betrayal_taunt_seconds")
				.defineInRange("betrayal_taunt_seconds", 18, 1, 600);
		BETRAYAL_COOLDOWN_SECONDS = builder.comment("效果结束后的冷却时间（秒）")
				.translation("config.summy_reliquary.option.betrayal.betrayal_cooldown_seconds")
				.defineInRange("betrayal_cooldown_seconds", 5, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.brimstone")
				.comment("佩戴硫磺火可蓄力发射恶魔之焰。").push("brimstone");
		ENABLE_BRIMSTONE = builder.comment("是否启用硫磺火和恶魔之焰")
				.translation("config.summy_reliquary.option.brimstone.enable_brimstone")
				.define("enable_brimstone", true);
		BRIMSTONE_CHARGE_SECONDS = builder.comment("恶魔之焰的蓄力时间（秒）")
				.translation("config.summy_reliquary.option.brimstone.charge_seconds")
				.defineInRange("charge_seconds", 1.5D, 0.1D, 60.0D);
		BRIMSTONE_BEAM_LENGTH = builder.comment("火柱长度（格）")
				.translation("config.summy_reliquary.option.brimstone.beam_length")
				.defineInRange("beam_length", 18, 1, 128);
		BRIMSTONE_BEAM_RADIUS = builder.comment("火柱半径（格）")
				.translation("config.summy_reliquary.option.brimstone.beam_radius")
				.defineInRange("beam_radius", 2, 0, 32);
		BRIMSTONE_DURATION_SECONDS = builder.comment("火柱持续时间（秒）")
				.translation("config.summy_reliquary.option.brimstone.beam_duration_seconds")
				.defineInRange("beam_duration_seconds", 1.3D, 0.05D, 60.0D);
		BRIMSTONE_DAMAGE_PER_TICK = builder.comment("火柱每次结算的伤害（点）")
				.translation("config.summy_reliquary.option.brimstone.damage_per_tick")
				.defineInRange("damage_per_tick", 6, 0, 100000);
		BRIMSTONE_DAMAGE_INTERVAL_SECONDS = builder.comment("火柱的伤害结算间隔（秒）")
				.translation("config.summy_reliquary.option.brimstone.damage_interval_seconds")
				.defineInRange("damage_interval_seconds", 0.1D, 0.05D, 10.0D);
		BRIMSTONE_COOLDOWN_SECONDS = builder.comment("发射后的冷却时间（秒）")
				.translation("config.summy_reliquary.option.brimstone.cooldown_seconds")
				.defineInRange("cooldown_seconds", 6, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.demonic_brand")
				.comment("恶魔伤害可施加恶魔印记，带有印记的生物死亡时有概率掉落碎心。").push("demonic_brand");
		ENABLE_DEMONIC_BRAND_MARK = builder
				.comment("是否启用恶魔印记")
				.translation("config.summy_reliquary.option.demonic_brand.enable_mark")
				.define("enable_mark", true);
		DEMONIC_BRAND_SECONDS = builder
				.comment("恶魔印记持续时间（秒）")
				.translation("config.summy_reliquary.option.demonic_brand.mark_seconds")
				.defineInRange("mark_seconds", 7.0D, 0.1D, 600.0D);
		ENABLE_BROKEN_HEART_DROP = builder
				.comment("是否启用碎心掉落")
				.translation("config.summy_reliquary.option.demonic_brand.enable_broken_heart_drop")
				.define("enable_broken_heart_drop", true);
		BROKEN_HEART_DROP_CHANCE = builder
				.comment("普通生物掉落碎心的概率（%）")
				.translation("config.summy_reliquary.option.demonic_brand.drop_chance_percent")
				.defineInRange("drop_chance_percent", 0.5D, 0.0D, 100.0D);
		BROKEN_HEART_BOSS_CHANCE = builder
				.comment("凋灵和监守者掉落碎心的概率（%）")
				.translation("config.summy_reliquary.option.demonic_brand.boss_chance_percent")
				.defineInRange("boss_chance_percent", 5.0D, 0.0D, 100.0D);
		BROKEN_HEART_DRAGON_CHANCE = builder
				.comment("末影龙掉落碎心的概率（%）")
				.translation("config.summy_reliquary.option.demonic_brand.dragon_chance_percent")
				.defineInRange("dragon_chance_percent", 20.0D, 0.0D, 100.0D);
		LOG_BROKEN_HEART_DROP_CHECKS = builder
				.comment("是否记录碎心的掉落判定")
				.translation("config.summy_reliquary.option.demonic_brand.log_drop_checks")
				.define("log_drop_checks", true);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.abyss_lord")
				.comment("深渊领主是恶魔路线的加护饰品，可通过攻击给目标叠加狱火。").push("abyss_lord");
		ENABLE_ABYSS_LORD = builder.comment("是否启用深渊领主和狱火")
				.translation("config.summy_reliquary.option.abyss_lord.enable_abyss_lord")
				.define("enable_abyss_lord", true);
		HELLFIRE_SECONDS = builder.comment("狱火持续时间（秒）")
				.translation("config.summy_reliquary.option.abyss_lord.hellfire_seconds")
				.defineInRange("hellfire_seconds", 6, 1, 600);
		HELLFIRE_MAX_LEVEL = builder.comment("狱火等级上限")
				.translation("config.summy_reliquary.option.abyss_lord.hellfire_max_level")
				.defineInRange("hellfire_max_level", 10, 1, 100);
		HELLFIRE_ARMOR_PERCENT_PER_LEVEL = builder
				.comment("每级狱火降低的护甲比例（%）")
				.translation("config.summy_reliquary.option.abyss_lord.hellfire_armor_percent_per_level")
				.defineInRange("hellfire_armor_percent_per_level", 10.0D, 0.0D, 100.0D);
		HELLFIRE_DAMAGE_PER_LEVEL_PER_SECOND = builder
				.comment("每级狱火每秒造成的伤害（点）")
				.translation("config.summy_reliquary.option.abyss_lord.hellfire_damage_per_level_per_second")
				.defineInRange("hellfire_damage_per_level_per_second", 1.0D, 0.0D, 1000.0D);
		ENABLE_DEMON_FIRE_IMMUNITY = builder
				.comment("持有恶魔标记的玩家是否免疫火焰类伤害")
				.translation("config.summy_reliquary.option.abyss_lord.enable_demon_fire_immunity")
				.define("enable_demon_fire_immunity", true);
		HELLFIRE_HALVES_RESISTANCE_WITH_ABADDON = builder
				.comment("佩戴亚巴顿时，满级狱火是否将抗性提升等级减半")
				.translation("config.summy_reliquary.option.abyss_lord.hellfire_max_level_halves_resistance_with_abaddon")
				.define("hellfire_max_level_halves_resistance_with_abaddon", true);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.abaddon")
				.comment("亚巴顿是恶魔路线的启示之座饰品，可强化恶魔之焰并开启恶魔形态。").push("abaddon");
		ENABLE_ABADDON = builder.comment("是否启用亚巴顿")
				.translation("config.summy_reliquary.option.abaddon.enable_abaddon")
				.define("enable_abaddon", true);
		ABADDON_BEAM_CHARGE_SECONDS = builder
				.comment("佩戴亚巴顿时恶魔之焰的蓄力时间（秒）")
				.translation("config.summy_reliquary.option.abaddon.beam_charge_seconds")
				.defineInRange("beam_charge_seconds", 1.0D, 0.1D, 60.0D);
		ABADDON_BEAM_DAMAGE_PER_TICK = builder
				.comment("佩戴亚巴顿时恶魔之焰每次结算的伤害（点）")
				.translation("config.summy_reliquary.option.abaddon.beam_damage_per_tick")
				.defineInRange("beam_damage_per_tick", 9, 0, 100000);
		ABADDON_BEAM_LENGTH = builder.comment("佩戴亚巴顿时恶魔之焰的长度（格）")
				.translation("config.summy_reliquary.option.abaddon.beam_length")
				.defineInRange("beam_length", 32, 1, 256);
		ABADDON_BEAM_RADIUS = builder.comment("佩戴亚巴顿时恶魔之焰的半径（格）")
				.translation("config.summy_reliquary.option.abaddon.beam_radius")
				.defineInRange("beam_radius", 3, 0, 32);
		ABADDON_REVIVE_COOLDOWN_SECONDS = builder
				.comment("恶魔形态的冷却时间（秒，主动和免死共用）")
				.translation("config.summy_reliquary.option.abaddon.revive_cooldown_seconds")
				.defineInRange("revive_cooldown_seconds", 1200, 0, 86400);
		ABADDON_REVIVE_INVULNERABLE_SECONDS = builder
				.comment("恶魔形态的无敌和光环持续时间（秒）")
				.translation("config.summy_reliquary.option.abaddon.revive_invulnerable_seconds")
				.defineInRange("revive_invulnerable_seconds", 8, 0, 600);
		ABADDON_AURA_RADIUS = builder.comment("恶魔光环半径（格）")
				.translation("config.summy_reliquary.option.abaddon.aura_radius")
				.defineInRange("aura_radius", 5.0D, 0.0D, 128.0D);
		ABADDON_AURA_DAMAGE_PER_TICK = builder
				.comment("恶魔光环每游戏刻造成的伤害（点）")
				.translation("config.summy_reliquary.option.abaddon.aura_damage_per_tick")
				.defineInRange("aura_damage_per_tick", 6, 0, 100000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.pentagram")
				.comment("五芒星是护符栏位饰品，可增加近战伤害，也是签订恶魔契约的凭证。").push("pentagram");
		PENTAGRAM_ATTACK_DAMAGE = builder.comment("佩戴时的近战伤害加成（点）")
				.translation("config.summy_reliquary.option.pentagram.attack_damage")
				.defineInRange("attack_damage", 1.0D, 0.0D, 1024.0D);
		PENTAGRAM_MESSAGE_SECONDS = builder.comment("触发首次交易提示所需的累计持有时间（秒）")
				.translation("config.summy_reliquary.option.pentagram.message_seconds")
				.defineInRange("message_seconds", 300, 1, 86400);
		builder.pop();

		builder.translation("config.summy_reliquary.group.demon_path.devil_crown")
				.comment("恶魔王冠与撒旦圣经一同佩戴时生效，邪恶度达到 666 后会随失血提高伤害。").push("devil_crown");
		ENABLE_DEVIL_CROWN = builder.comment("是否启用恶魔王冠")
				.translation("config.summy_reliquary.option.devil_crown.enable_devil_crown")
				.define("enable_devil_crown", true);
		DEVIL_CROWN_MOVEMENT_PERCENT = builder.comment("移动速度加成（%）")
				.translation("config.summy_reliquary.option.devil_crown.movement_percent")
				.defineInRange("movement_percent", 20, 0, 1000);
		DEVIL_CROWN_ATTACK_SPEED = builder.comment("攻击速度加成（次/秒）")
				.translation("config.summy_reliquary.option.devil_crown.attack_speed")
				.defineInRange("attack_speed", 0.4D, 0.0D, 64.0D);
		DEVIL_CROWN_MELEE_DAMAGE = builder.comment("近战伤害加成（点）")
				.translation("config.summy_reliquary.option.devil_crown.melee_damage")
				.defineInRange("melee_damage", 6.0D, 0.0D, 1024.0D);
		DEVIL_CROWN_MAX_HEALTH = builder.comment("生命上限加成（点，负数降低）")
				.translation("config.summy_reliquary.option.devil_crown.max_health")
				.defineInRange("max_health", -4.0D, -1024.0D, 1024.0D);
		DEVIL_CROWN_ARMOR = builder.comment("护甲加成（点，负数降低）")
				.translation("config.summy_reliquary.option.devil_crown.armor")
				.defineInRange("armor", -4.0D, -1024.0D, 1024.0D);
		DEVIL_CROWN_ARMOR_TOUGHNESS = builder.comment("盔甲韧性加成（点，负数降低）")
				.translation("config.summy_reliquary.option.devil_crown.armor_toughness")
				.defineInRange("armor_toughness", -4.0D, -1024.0D, 1024.0D);
		DEVIL_CROWN_DAMAGE_PER_DECILE_PERCENT = builder
				.comment("达到 666 邪恶度后，每损失 10% 生命的增伤（%）")
				.translation("config.summy_reliquary.option.devil_crown.damage_per_lost_decile_percent")
				.defineInRange("damage_per_lost_decile_percent", 3.0D, 0.0D, 1000.0D);
		DEVIL_CROWN_DAMAGE_CAP_PERCENT = builder.comment("失血增伤上限（%）")
				.translation("config.summy_reliquary.option.devil_crown.damage_bonus_cap_percent")
				.defineInRange("damage_bonus_cap_percent", 15.0D, 0.0D, 10000.0D);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons").push("covenants_and_weapons");

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants").push("covenants");

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants.life_death")
				.comment("生死逆转让玩家在濒死时进入死形态，并通过击杀争取复活。").push("life_death");
		ENABLE_LIFE_DEATH = builder.comment("是否启用生死逆转")
				.translation("config.summy_reliquary.option.life_death.enable_life_death")
				.define("enable_life_death", true);
		DEATH_FORM_SECONDS = builder.comment("死形态持续时间（秒）")
				.translation("config.summy_reliquary.option.life_death.death_form_seconds")
				.defineInRange("death_form_seconds", 20, 1, 600);
		DEATH_FORM_DAMAGE_BASE = builder.comment("进入死形态时的伤害倍率")
				.translation("config.summy_reliquary.option.life_death.death_form_damage_base")
				.defineInRange("death_form_damage_base", 1.5D, 0.0D, 100.0D);
		DEATH_FORM_DAMAGE_STEP_PERCENT = builder.comment("死形态伤害倍率每秒增加的百分点（5 表示倍率增加 0.05）")
				.translation("config.summy_reliquary.option.life_death.death_form_damage_step_percent")
				.defineInRange("death_form_damage_step_percent", 5.0D, 0.0D, 100.0D);
		DEATH_FORM_DAMAGE_CAP = builder.comment("死形态伤害倍率上限（0 不设上限）")
				.translation("config.summy_reliquary.option.life_death.death_form_damage_cap")
				.defineInRange("death_form_damage_cap", 2.0D, 0.0D, 100.0D);
		DEATH_FORM_MOVE_SPEED_PERCENT = builder.comment("死形态移动速度加成（%）")
				.translation("config.summy_reliquary.option.life_death.death_form_move_speed_percent")
				.defineInRange("death_form_move_speed_percent", 25, 0, 1000);
		DEATH_FORM_ATTACK_SPEED_PERCENT = builder.comment("死形态攻击速度加成（%）")
				.translation("config.summy_reliquary.option.life_death.death_form_attack_speed_percent")
				.defineInRange("death_form_attack_speed_percent", 25, 0, 1000);
		REVIVE_KILL_REQUIRED = builder.comment("复活所需的击杀分数")
				.translation("config.summy_reliquary.option.life_death.revive_kill_required")
				.defineInRange("revive_kill_required", 10, 1, 100000);
		BOSS_WEIGHT_DEFAULT = builder.comment("未单独指定时，击杀首领获得的分数")
				.translation("config.summy_reliquary.option.life_death.boss_weight_default")
				.defineInRange("boss_weight_default", 10, 1, 100000);
		LIFE_DEATH_COOLDOWN_SECONDS = builder.comment("复活后的冷却时间（秒）")
				.translation("config.summy_reliquary.option.life_death.cooldown_seconds")
				.defineInRange("cooldown_seconds", 30, 0, 3600);
		LIFE_DEATH_KILL_WEIGHTS = builder
				.comment("各生物的击杀分数，格式为 模组ID:实体ID=分数")
				.translation("config.summy_reliquary.option.life_death.kill_weights")
				.defineListAllowEmpty("kill_weights",
						List.of("minecraft:piglin_brute=3", "minecraft:warden=5", "minecraft:wither=10"),
						value -> value instanceof String);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants.divine_intervention")
				.comment("神圣干预可反弹伤害，并主动布置屏障。").push("divine_intervention");
		ENABLE_DIVINE_INTERVENTION = builder.comment("是否启用神圣干预")
				.translation("config.summy_reliquary.option.divine_intervention.enable_divine_intervention")
				.define("enable_divine_intervention", true);
		DIVINE_INTERVENTION_REFLECT_PERCENT = builder.comment("反伤比例（减伤后、吸收前伤害的 %）")
				.translation("config.summy_reliquary.option.divine_intervention.reflect_percent")
				.defineInRange("reflect_percent", 50.0D, 0.0D, 1000.0D);
		DIVINE_INTERVENTION_BARRIER_DISTANCE = builder.comment("屏障在视线前方的生成距离（格）")
				.translation("config.summy_reliquary.option.divine_intervention.barrier_distance")
				.defineInRange("barrier_distance", 1.0D, 0.0D, 16.0D);
		DIVINE_INTERVENTION_BARRIER_WIDTH = builder.comment("屏障宽度（格）")
				.translation("config.summy_reliquary.option.divine_intervention.barrier_width")
				.defineInRange("barrier_width", 5.0D, 0.5D, 32.0D);
		DIVINE_INTERVENTION_BARRIER_HEIGHT = builder.comment("屏障高度（格）")
				.translation("config.summy_reliquary.option.divine_intervention.barrier_height")
				.defineInRange("barrier_height", 3.0D, 0.5D, 32.0D);
		DIVINE_INTERVENTION_BARRIER_SECONDS = builder.comment("屏障持续时间（秒）")
				.translation("config.summy_reliquary.option.divine_intervention.barrier_seconds")
				.defineInRange("barrier_seconds", 15, 1, 600);
		DIVINE_INTERVENTION_EDGE_PARTICLES = builder.comment("屏障每游戏刻生成的边缘粒子数")
				.translation("config.summy_reliquary.option.divine_intervention.barrier_edge_particles_per_tick")
				.defineInRange("barrier_edge_particles_per_tick", 24, 0, 128);
		DIVINE_INTERVENTION_PROJECTILE_PERCENT = builder.comment("玩家投射物穿过屏障后的增伤（%）")
				.translation("config.summy_reliquary.option.divine_intervention.player_projectile_damage_percent")
				.defineInRange("player_projectile_damage_percent", 30.0D, 0.0D, 1000.0D);
		DIVINE_INTERVENTION_COOLDOWN_SECONDS = builder.comment("主动技能冷却时间（秒）")
				.translation("config.summy_reliquary.option.divine_intervention.cooldown_seconds")
				.defineInRange("cooldown_seconds", 60, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants.sacred_verdict")
				.comment("神圣裁决可标记目标，使后续攻击附带伤害，也可主动引发圣光爆炸。").push("sacred_verdict");
		ENABLE_SACRED_VERDICT = builder.comment("是否启用神圣裁决")
				.translation("config.summy_reliquary.option.sacred_verdict.enable_sacred_verdict")
				.define("enable_sacred_verdict", true);
		SACRED_VERDICT_PROC_CHANCE = builder.comment("攻击施加裁决标记的概率（%）")
				.translation("config.summy_reliquary.option.sacred_verdict.proc_chance_percent")
				.defineInRange("proc_chance_percent", 20.0D, 0.0D, 100.0D);
		SACRED_VERDICT_PROC_SECONDS = builder.comment("攻击施加的标记持续时间（秒）")
				.translation("config.summy_reliquary.option.sacred_verdict.proc_seconds")
				.defineInRange("proc_seconds", 7, 1, 600);
		SACRED_VERDICT_CAST_RANGE = builder.comment("主动技能瞄准距离（格）")
				.translation("config.summy_reliquary.option.sacred_verdict.cast_range")
				.defineInRange("cast_range", 200.0D, 1.0D, 512.0D);
		SACRED_VERDICT_CAST_RADIUS = builder.comment("主动圣光爆炸半径（格）")
				.translation("config.summy_reliquary.option.sacred_verdict.cast_radius")
				.defineInRange("cast_radius", 8.0D, 0.5D, 64.0D);
		SACRED_VERDICT_CAST_DAMAGE = builder.comment("主动圣光爆炸伤害（点）")
				.translation("config.summy_reliquary.option.sacred_verdict.cast_damage")
				.defineInRange("cast_damage", 21.0D, 0.0D, 100000.0D);
		SACRED_VERDICT_CAST_MARK_SECONDS = builder.comment("主动技能施加的标记持续时间（秒）")
				.translation("config.summy_reliquary.option.sacred_verdict.cast_mark_seconds")
				.defineInRange("cast_mark_seconds", 21, 1, 600);
		SACRED_VERDICT_BONUS_PERCENT = builder.comment("裁决附伤占目标最大生命的比例（%）")
				.translation("config.summy_reliquary.option.sacred_verdict.bonus_damage_percent")
				.defineInRange("bonus_damage_percent", 4.0D, 0.0D, 1000.0D);
		SACRED_VERDICT_BONUS_PLAYER_HEALTH_PERCENT = builder.comment("裁决附伤上限占攻击者最大生命的比例（%）")
				.translation("config.summy_reliquary.option.sacred_verdict.bonus_player_max_health_percent")
				.defineInRange("bonus_player_max_health_percent", 150.0D, 0.0D, 1000.0D);
		SACRED_VERDICT_COOLDOWN_SECONDS = builder.comment("主动技能冷却时间（秒）")
				.translation("config.summy_reliquary.option.sacred_verdict.cooldown_seconds")
				.defineInRange("cooldown_seconds", 60, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants.blood_debt_altar")
				.comment("血债祭坛可延后部分所受伤害，并主动用生命换取护盾。").push("blood_debt_altar");
		ENABLE_BLOOD_DEBT_ALTAR = builder.comment("是否启用血债祭坛")
				.translation("config.summy_reliquary.option.blood_debt_altar.enable_blood_debt_altar")
				.define("enable_blood_debt_altar", true);
		BLOOD_DEBT_REDUCTION_PERCENT = builder.comment("转为血债的所受伤害比例（%）")
				.translation("config.summy_reliquary.option.blood_debt_altar.damage_reduction_percent")
				.defineInRange("damage_reduction_percent", 50.0D, 0.0D, 100.0D);
		BLOOD_DEBT_DEFER_SECONDS = builder.comment("每笔血债的偿还时长（秒）")
				.translation("config.summy_reliquary.option.blood_debt_altar.defer_seconds")
				.defineInRange("defer_seconds", 5.0D, 0.1D, 60.0D);
		BLOOD_DEBT_MIN_DEFERRED = builder.comment("低于或等于此值的血债免除（点，0 关闭此规则）")
				.translation("config.summy_reliquary.option.blood_debt_altar.min_deferred_damage")
				.defineInRange("min_deferred_damage", 1.0D, 0.0D, 1024.0D);
		BLOOD_DEBT_ACTIVE_ABSORB_PERCENT = builder.comment("换得的护盾占所耗生命的比例（%）")
				.translation("config.summy_reliquary.option.blood_debt_altar.active_absorb_percent")
				.defineInRange("active_absorb_percent", 200.0D, 0.0D, 10000.0D);
		BLOOD_DEBT_CAP_PERCENT = builder.comment("血债盾上限占最大生命的比例（%）")
				.translation("config.summy_reliquary.option.blood_debt_altar.absorb_cap_max_health_percent")
				.defineInRange("absorb_cap_max_health_percent", 200.0D, 0.0D, 10000.0D);
		BLOOD_DEBT_KILL_REDUCE_SECONDS = builder.comment("击杀敌对生物后，每笔血债减少的剩余时间（秒）")
				.translation("config.summy_reliquary.option.blood_debt_altar.kill_reduce_seconds")
				.defineInRange("kill_reduce_seconds", 1.0D, 0.0D, 60.0D);
		BLOOD_DEBT_EXTRA_BOSS_ENTITIES = builder.comment("额外视作首领的生物 ID")
				.translation("config.summy_reliquary.option.blood_debt_altar.extra_boss_entities")
				.defineListAllowEmpty("extra_boss_entities", List.of(), value -> value instanceof String);
		BLOOD_DEBT_EXTRA_HOSTILE_ENTITIES = builder.comment("额外可用于击杀减债的生物 ID")
				.translation("config.summy_reliquary.option.blood_debt_altar.extra_hostile_entities")
				.defineListAllowEmpty("extra_hostile_entities", List.of(), value -> value instanceof String);
		BLOOD_DEBT_COOLDOWN_SECONDS = builder.comment("主动换盾冷却时间（秒）")
				.translation("config.summy_reliquary.option.blood_debt_altar.cooldown_seconds")
				.defineInRange("cooldown_seconds", 30, 0, 3600);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.covenants.hex_seal")
				.comment("厄咒之印会加深目标受到的伤害，并把部分伤害传给附近受诅咒的目标。").push("hex_seal");
		ENABLE_HEX_SEAL = builder.comment("是否启用厄咒之印")
				.translation("config.summy_reliquary.option.hex_seal.enable_hex_seal")
				.define("enable_hex_seal", true);
		HEX_SEAL_PROC_CHANCE = builder.comment("攻击施加诅咒的概率（%）")
				.translation("config.summy_reliquary.option.hex_seal.proc_chance_percent")
				.defineInRange("proc_chance_percent", 20.0D, 0.0D, 100.0D);
		HEX_SEAL_PROC_SECONDS = builder.comment("攻击施加的诅咒持续时间（秒）")
				.translation("config.summy_reliquary.option.hex_seal.proc_seconds")
				.defineInRange("proc_seconds", 12, 1, 600);
		HEX_SEAL_CAST_ANGLE = builder.comment("主动诅咒的扇形夹角（度）")
				.translation("config.summy_reliquary.option.hex_seal.cast_angle_degrees")
				.defineInRange("cast_angle_degrees", 90.0D, 1.0D, 360.0D);
		HEX_SEAL_CAST_RANGE = builder.comment("主动诅咒的距离（格）")
				.translation("config.summy_reliquary.option.hex_seal.cast_range")
				.defineInRange("cast_range", 12.0D, 1.0D, 128.0D);
		HEX_SEAL_CAST_SECONDS = builder.comment("主动技能施加的诅咒持续时间（秒）")
				.translation("config.summy_reliquary.option.hex_seal.cast_seconds")
				.defineInRange("cast_seconds", 30, 1, 600);
		HEX_SEAL_DAMAGE_TAKEN_PERCENT = builder.comment("受诅咒目标的受伤增幅（%）")
				.translation("config.summy_reliquary.option.hex_seal.damage_taken_percent")
				.defineInRange("damage_taken_percent", 50.0D, 0.0D, 10000.0D);
		HEX_SEAL_TRANSFER_PERCENT = builder.comment("每名接收者承担的转移伤害比例（%）")
				.translation("config.summy_reliquary.option.hex_seal.transfer_percent")
				.defineInRange("transfer_percent", 50.0D, 0.0D, 1000.0D);
		HEX_SEAL_TRANSFER_RADIUS = builder.comment("以受击目标为中心的伤害转移半径（格）")
				.translation("config.summy_reliquary.option.hex_seal.transfer_radius")
				.defineInRange("transfer_radius", 12.0D, 0.0D, 128.0D);
		HEX_SEAL_PLAYERS_RECEIVE_TRANSFER_DAMAGE = builder.comment("受诅咒的玩家是否承受转移伤害")
				.translation("config.summy_reliquary.option.hex_seal.players_receive_transfer_damage")
				.define("players_receive_transfer_damage", false);
		HEX_SEAL_SPREAD_RADIUS = builder.comment("受诅咒目标死亡时的诅咒传播半径（格）")
				.translation("config.summy_reliquary.option.hex_seal.spread_radius")
				.defineInRange("spread_radius", 6.0D, 0.5D, 64.0D);
		HEX_SEAL_COOLDOWN_SECONDS = builder.comment("主动技能冷却时间（秒）")
				.translation("config.summy_reliquary.option.hex_seal.cooldown_seconds")
				.defineInRange("cooldown_seconds", 60, 0, 3600);
		builder.pop();
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons").push("weapons");

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.dark_arts").push("dark_arts");
		ENABLE_SHADOW_DASH = builder.comment("是否启用遁入暗影")
				.translation("config.summy_reliquary.option.shadow_dash.enable_shadow_dash")
				.define("enable_shadow_dash", true);
		SHADOW_DARK_ARTS_DURATION_TICKS = builder.comment("暗仪刺刀标记目标的持续时间（游戏刻）")
				.translation("config.summy_reliquary.option.shadow_dash.dark_arts_duration_ticks")
				.defineInRange("dark_arts_duration_ticks", 40, 1, 200);
		SHADOW_DARK_ARTS_MULTIPLIER = builder.comment("暗仪刺刀的基础斩击伤害倍率")
				.translation("config.summy_reliquary.option.shadow_dash.dark_arts_slash_multiplier")
				.defineInRange("dark_arts_slash_multiplier", 2.0D, 0.0D, 100.0D);
		SHADOW_CONTACT_RADIUS = builder.comment("贴近目标时的标记范围（格）")
				.translation("config.summy_reliquary.option.shadow_dash.contact_radius")
				.defineInRange("contact_radius", 2.0D, 0.5D, 16.0D);
		SHADOW_HEAVY_RADIUS = builder.comment("终斩半径（格）")
				.translation("config.summy_reliquary.option.shadow_dash.heavy_slash_radius")
				.defineInRange("heavy_slash_radius", 3.0D, 0.5D, 16.0D);
		SHADOW_MOVEMENT_PERCENT = builder.comment("遁入暗影期间的移动速度加成（%）")
				.translation("config.summy_reliquary.option.shadow_dash.movement_percent")
				.defineInRange("movement_percent", 100, 0, 1000);
		SHADOW_COOLDOWN_TICKS = builder.comment("无敌结束后的技能冷却时间（游戏刻）")
				.translation("config.summy_reliquary.option.shadow_dash.cooldown_ticks")
				.defineInRange("cooldown_ticks", 120, 0, 24000);
		SHADOW_RESOLVE_INTERVAL_TICKS = builder.comment("逐个斩击标记目标的间隔（游戏刻）")
				.translation("config.summy_reliquary.option.shadow_dash.resolve_interval_ticks")
				.defineInRange("resolve_interval_ticks", 2, 1, 40);
		SHADOW_ABADDON_DURATION_TICKS = builder
				.comment("佩戴亚巴顿时的暗影持续时间加成（游戏刻）")
				.translation("config.summy_reliquary.option.shadow_dash.abaddon_duration_bonus_ticks")
				.defineInRange("abaddon_duration_bonus_ticks", 20, 0, 600);
		SHADOW_ABADDON_CONTACT_RADIUS = builder
				.comment("佩戴亚巴顿时的接触标记半径加成（格）")
				.translation("config.summy_reliquary.option.shadow_dash.abaddon_contact_radius_bonus")
				.defineInRange("abaddon_contact_radius_bonus", 1.0D, 0.0D, 16.0D);
		SHADOW_ABADDON_HEAVY_RADIUS = builder
				.comment("佩戴亚巴顿时增加的终斩半径（格）")
				.translation("config.summy_reliquary.option.shadow_dash.abaddon_heavy_radius_bonus")
				.defineInRange("abaddon_heavy_radius_bonus", 2.0D, 0.0D, 16.0D);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.sacrificial_dagger").push("sacrificial_dagger");
		ENABLE_SACRIFICE = builder.comment("是否启用献祭")
				.translation("config.summy_reliquary.option.sacrifice.enable_sacrifice")
				.define("enable_sacrifice", true);
		SACRIFICE_SELF_DAMAGE = builder
				.comment("献祭对自身造成的伤害（点，可致死）")
				.translation("config.summy_reliquary.option.sacrifice.self_damage")
				.defineInRange("self_damage", 4.0D, 0.0D, 1024.0D);
		SACRIFICE_DAMAGE_PERCENT = builder
				.comment("献祭刚生效时的左键近战增伤（%）")
				.translation("config.summy_reliquary.option.sacrifice.damage_percent")
				.defineInRange("damage_percent", 40, 0, 1000);
		SACRIFICE_DURATION_SECONDS = builder
				.comment("近战增伤衰减至零所需时间（秒）")
				.translation("config.summy_reliquary.option.sacrifice.duration_seconds")
				.defineInRange("duration_seconds", 8.0D, 0.1D, 600.0D);
		SACRIFICE_COOLDOWN_SECONDS = builder
				.comment("献祭成功后的物品冷却时间（秒）")
				.translation("config.summy_reliquary.option.sacrifice.cooldown_seconds")
				.defineInRange("cooldown_seconds", 8, 0, 86400);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.seraph_spear")
				.comment("设置炽天使之枪的固定投掷爆发。概率圣光在天使路线的圣光页调整。").push("seraph_spear");
		HOLY_LIGHT_BURST_DAMAGE = builder
				.comment("炽天使之枪投掷爆发伤害（点）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_burst_damage")
				.defineInRange("holy_light_burst_damage", 14, 0, 10000);
		HOLY_LIGHT_BURST_RADIUS = builder
				.comment("炽天使之枪投掷爆发半径（格）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_burst_radius")
				.defineInRange("holy_light_burst_radius", 4, 0, 64);
		HOLY_LIGHT_BURST_RADIUS_GODHEAD = builder
				.comment("佩戴神性时的投掷爆发半径加成（格）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_burst_radius_godhead")
				.defineInRange("holy_light_burst_radius_godhead", 1, 0, 32);
		HOLY_LIGHT_BURST_DAMAGE_GODHEAD = builder
				.comment("佩戴神性时的投掷爆发伤害加成（点）")
				.translation("config.summy_reliquary.option.holy_light.holy_light_burst_damage_godhead")
				.defineInRange("holy_light_burst_damage_godhead", 2, 0, 10000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.golden_razor")
				.comment("金刀片可右键投掷，刀片能够穿过多个生物。").push("golden_razor");
		ENABLE_GOLDEN_RAZOR = builder.comment("是否启用金刀片的投掷")
				.translation("config.summy_reliquary.option.golden_razor.enable_golden_razor")
				.define("enable_golden_razor", true);
		RAZOR_DAMAGE = builder.comment("刀片命中的基础伤害（点）")
				.translation("config.summy_reliquary.option.golden_razor.razor_damage")
				.defineInRange("razor_damage", 5.0D, 0.0D, 10000.0D);
		RAZOR_COOLDOWN_TICKS = builder.comment("两次投掷之间的冷却时间（游戏刻）")
				.translation("config.summy_reliquary.option.golden_razor.razor_cooldown_ticks")
				.defineInRange("razor_cooldown_ticks", 10, 0, 24000);
		RAZOR_VELOCITY = builder.comment("刀片的投掷初速（格/游戏刻）")
				.translation("config.summy_reliquary.option.golden_razor.razor_velocity")
				.defineInRange("razor_velocity", 1.8D, 0.1D, 20.0D);
		RAZOR_PIERCE_LEVEL = builder.comment("穿透等级（最多命中等级加 1 个目标）")
				.translation("config.summy_reliquary.option.golden_razor.razor_pierce_level")
				.defineInRange("razor_pierce_level", 127, 0, 127);
		RAZOR_MAX_LIFE_TICKS = builder.comment("刀片最长存在时间（游戏刻）")
				.translation("config.summy_reliquary.option.golden_razor.razor_max_life_ticks")
				.defineInRange("razor_max_life_ticks", 200, 20, 12000);
		RAZOR_STUCK_TICKS = builder.comment("刀片插入方块后的停留时间（游戏刻）")
				.translation("config.summy_reliquary.option.golden_razor.razor_stuck_ticks")
				.defineInRange("razor_stuck_ticks", 100, 20, 12000);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.recovery").push("recovery");
		DAGGER_RECOVERY_SECONDS = builder
				.comment("匕首或长矛丢失后，解锁对应找回配方的等待时间（秒）")
				.translation("config.summy_reliquary.option.shadow_dash.recovery_missing_seconds")
				.defineInRange("recovery_missing_seconds", 300, 1, 86400);
		builder.pop();

		builder.translation("config.summy_reliquary.group.covenants_and_weapons.weapons.legacy")
				.comment("保留旧版献祭匕首的遁入暗影配置。").push("legacy");
		SHADOW_SACRIFICIAL_DURATION_TICKS = builder
				.comment("旧版献祭匕首的暗影持续时间（游戏刻，仅保留旧配置兼容）")
				.translation("config.summy_reliquary.option.shadow_dash.sacrificial_duration_ticks")
				.defineInRange("sacrificial_duration_ticks", 20, 1, 200);
		SHADOW_SACRIFICIAL_MULTIPLIER = builder
				.comment("旧版献祭匕首的斩击倍率（仅保留旧配置兼容）")
				.translation("config.summy_reliquary.option.shadow_dash.sacrificial_slash_multiplier")
				.defineInRange("sacrificial_slash_multiplier", 1.0D, 0.0D, 100.0D);
		builder.pop();
		builder.pop();
		builder.pop();

		SPEC = builder.build();
	}

	private ReliquaryConfig() {
	}

	/** 配置还没加载时退回默认值，避免启动早期读配置报错 */
	private static int intOr(ForgeConfigSpec.IntValue value, int fallback) {
		try {
			return value.get();
		} catch (IllegalStateException exception) {
			return fallback;
		}
	}

	private static double doubleOr(ForgeConfigSpec.DoubleValue value, double fallback) {
		try {
			return value.get();
		} catch (IllegalStateException exception) {
			return fallback;
		}
	}

	/** 吸附半径（格） */
	public static int radius() {
		return intOr(RADIUS, DEFAULT_RADIUS);
	}

	public static int bodyHealth() {
		return intOr(BODY_HEALTH, 10);
	}

	public static boolean enableHabit() {
		return boolOr(ENABLE_HABIT, true);
	}

	public static int habitSoulHearts() {
		return intOr(HABIT_SOUL_HEARTS, 2);
	}

	public static double habitArmor() {
		return doubleOr(HABIT_ARMOR, 2.0D);
	}

	public static double habitChargePercent() {
		return doubleOr(HABIT_CHARGE_PERCENT, 10.0D);
	}

	public static double habitChargeMinSeconds() {
		return doubleOr(HABIT_CHARGE_MIN_SECONDS, 1.0D);
	}

	public static int habitChargeIntervalTicks() {
		return Math.max(1, intOr(HABIT_CHARGE_INTERVAL_TICKS, 10));
	}

	public static boolean enableBetrayal() {
		return boolOr(ENABLE_BETRAYAL, true);
	}

	public static int betrayalRadius() {
		return intOr(BETRAYAL_RADIUS, 8);
	}

	public static double betrayalChancePerTick() {
		return doubleOr(BETRAYAL_CHANCE_PER_TICK, 0.5D);
	}

	public static int betrayalMinEnemies() {
		return Math.max(2, intOr(BETRAYAL_MIN_ENEMIES, 2));
	}

	public static int betrayalTauntSeconds() {
		return Math.max(1, intOr(BETRAYAL_TAUNT_SECONDS, 18));
	}

	public static int betrayalCooldownSeconds() {
		return Math.max(0, intOr(BETRAYAL_COOLDOWN_SECONDS, 5));
	}

	// ==================== 誓约主动饰品（2.3） ====================

	public static boolean enableLifeDeath() {
		return boolOr(ENABLE_LIFE_DEATH, true);
	}

	public static int lifeDeathDeathFormSeconds() {
		return Math.max(1, intOr(DEATH_FORM_SECONDS, 20));
	}

	public static int lifeDeathDeathFormTicks() {
		return lifeDeathDeathFormSeconds() * 20;
	}

	public static double lifeDeathDamageBase() {
		return doubleOr(DEATH_FORM_DAMAGE_BASE, 1.5D);
	}

	public static double lifeDeathDamageStepPercent() {
		return doubleOr(DEATH_FORM_DAMAGE_STEP_PERCENT, 5.0D);
	}

	public static double lifeDeathDamageCap() {
		return doubleOr(DEATH_FORM_DAMAGE_CAP, 2.0D);
	}

	public static int lifeDeathMoveSpeedPercent() {
		return intOr(DEATH_FORM_MOVE_SPEED_PERCENT, 25);
	}

	public static int lifeDeathAttackSpeedPercent() {
		return intOr(DEATH_FORM_ATTACK_SPEED_PERCENT, 25);
	}

	public static int lifeDeathReviveKillRequired() {
		return Math.max(1, intOr(REVIVE_KILL_REQUIRED, 10));
	}

	public static int lifeDeathBossWeight() {
		return Math.max(1, intOr(BOSS_WEIGHT_DEFAULT, 10));
	}

	public static int lifeDeathCooldownSeconds() {
		return Math.max(0, intOr(LIFE_DEATH_COOLDOWN_SECONDS, 30));
	}

	public static int lifeDeathCooldownTicks() {
		return lifeDeathCooldownSeconds() * 20;
	}

	public static List<? extends String> lifeDeathKillWeights() {
		try {
			return LIFE_DEATH_KILL_WEIGHTS.get();
		} catch (IllegalStateException exception) {
			return List.of("minecraft:piglin_brute=3", "minecraft:warden=5", "minecraft:wither=10");
		}
	}

	public static boolean enableDivineIntervention() {
		return boolOr(ENABLE_DIVINE_INTERVENTION, true);
	}

	public static double divineInterventionReflectPercent() {
		return doubleOr(DIVINE_INTERVENTION_REFLECT_PERCENT, 50.0D);
	}

	public static double divineInterventionBarrierDistance() {
		return doubleOr(DIVINE_INTERVENTION_BARRIER_DISTANCE, 1.0D);
	}

	public static double divineInterventionBarrierWidth() {
		return doubleOr(DIVINE_INTERVENTION_BARRIER_WIDTH, 5.0D);
	}

	public static double divineInterventionBarrierHeight() {
		return doubleOr(DIVINE_INTERVENTION_BARRIER_HEIGHT, 3.0D);
	}

	public static int divineInterventionBarrierTicks() {
		return Math.max(1, intOr(DIVINE_INTERVENTION_BARRIER_SECONDS, 15)) * 20;
	}

	public static int divineInterventionEdgeParticles() {
		return Math.max(0, intOr(DIVINE_INTERVENTION_EDGE_PARTICLES, 24));
	}

	public static double divineInterventionProjectileDamagePercent() {
		return doubleOr(DIVINE_INTERVENTION_PROJECTILE_PERCENT, 30.0D);
	}

	public static int divineInterventionCooldownSeconds() {
		return Math.max(0, intOr(DIVINE_INTERVENTION_COOLDOWN_SECONDS, 60));
	}

	public static int divineInterventionCooldownTicks() {
		return divineInterventionCooldownSeconds() * 20;
	}

	public static boolean enableSacredVerdict() {
		return boolOr(ENABLE_SACRED_VERDICT, true);
	}

	public static double sacredVerdictProcChancePercent() {
		return doubleOr(SACRED_VERDICT_PROC_CHANCE, 20.0D);
	}

	public static int sacredVerdictProcTicks() {
		return Math.max(1, intOr(SACRED_VERDICT_PROC_SECONDS, 7)) * 20;
	}

	public static double sacredVerdictCastRange() {
		return doubleOr(SACRED_VERDICT_CAST_RANGE, 200.0D);
	}

	public static double sacredVerdictCastRadius() {
		return doubleOr(SACRED_VERDICT_CAST_RADIUS, 8.0D);
	}

	public static float sacredVerdictCastDamage() {
		return (float) doubleOr(SACRED_VERDICT_CAST_DAMAGE, 21.0D);
	}

	public static int sacredVerdictCastMarkTicks() {
		return Math.max(1, intOr(SACRED_VERDICT_CAST_MARK_SECONDS, 21)) * 20;
	}

	public static double sacredVerdictBonusDamagePercent() {
		return doubleOr(SACRED_VERDICT_BONUS_PERCENT, 4.0D);
	}

	public static double sacredVerdictBonusPlayerHealthPercent() {
		return doubleOr(SACRED_VERDICT_BONUS_PLAYER_HEALTH_PERCENT, 150.0D);
	}

	public static int sacredVerdictCooldownSeconds() {
		return Math.max(0, intOr(SACRED_VERDICT_COOLDOWN_SECONDS, 60));
	}

	public static int sacredVerdictCooldownTicks() {
		return sacredVerdictCooldownSeconds() * 20;
	}

	public static boolean enableBloodDebtAltar() {
		return boolOr(ENABLE_BLOOD_DEBT_ALTAR, true);
	}

	public static double bloodDebtReductionPercent() {
		return doubleOr(BLOOD_DEBT_REDUCTION_PERCENT, 50.0D);
	}

	public static int bloodDebtDeferTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BLOOD_DEBT_DEFER_SECONDS, 5.0D) * 20.0D));
	}

	public static double bloodDebtMinDeferredDamage() {
		return doubleOr(BLOOD_DEBT_MIN_DEFERRED, 1.0D);
	}

	public static double bloodDebtActiveAbsorbPercent() {
		return doubleOr(BLOOD_DEBT_ACTIVE_ABSORB_PERCENT, 200.0D);
	}

	public static double bloodDebtCapMaxHealthPercent() {
		return doubleOr(BLOOD_DEBT_CAP_PERCENT, 200.0D);
	}

	public static double bloodDebtKillReduceSeconds() {
		return doubleOr(BLOOD_DEBT_KILL_REDUCE_SECONDS, 1.0D);
	}

	public static List<? extends String> bloodDebtExtraBossEntities() {
		try {
			return BLOOD_DEBT_EXTRA_BOSS_ENTITIES.get();
		} catch (IllegalStateException exception) {
			return List.of();
		}
	}

	public static List<? extends String> bloodDebtExtraHostileEntities() {
		try {
			return BLOOD_DEBT_EXTRA_HOSTILE_ENTITIES.get();
		} catch (IllegalStateException exception) {
			return List.of();
		}
	}

	public static int bloodDebtCooldownSeconds() {
		return Math.max(0, intOr(BLOOD_DEBT_COOLDOWN_SECONDS, 30));
	}

	public static int bloodDebtCooldownTicks() {
		return bloodDebtCooldownSeconds() * 20;
	}

	public static boolean enableHexSeal() {
		return boolOr(ENABLE_HEX_SEAL, true);
	}

	public static double hexSealProcChancePercent() {
		return doubleOr(HEX_SEAL_PROC_CHANCE, 20.0D);
	}

	public static int hexSealProcTicks() {
		return Math.max(1, intOr(HEX_SEAL_PROC_SECONDS, 12)) * 20;
	}

	public static double hexSealCastAngleDegrees() {
		return doubleOr(HEX_SEAL_CAST_ANGLE, 90.0D);
	}

	public static double hexSealCastRange() {
		return doubleOr(HEX_SEAL_CAST_RANGE, 12.0D);
	}

	public static int hexSealCastTicks() {
		return Math.max(1, intOr(HEX_SEAL_CAST_SECONDS, 30)) * 20;
	}

	public static double hexSealDamageTakenPercent() {
		return doubleOr(HEX_SEAL_DAMAGE_TAKEN_PERCENT, 50.0D);
	}

	public static double hexSealTransferPercent() {
		return doubleOr(HEX_SEAL_TRANSFER_PERCENT, 50.0D);
	}

	public static double hexSealTransferRadius() {
		return doubleOr(HEX_SEAL_TRANSFER_RADIUS, 12.0D);
	}

	public static boolean hexSealPlayersReceiveTransferDamage() {
		return boolOr(HEX_SEAL_PLAYERS_RECEIVE_TRANSFER_DAMAGE, false);
	}

	public static double hexSealSpreadRadius() {
		return doubleOr(HEX_SEAL_SPREAD_RADIUS, 6.0D);
	}

	public static int hexSealCooldownSeconds() {
		return Math.max(0, intOr(HEX_SEAL_COOLDOWN_SECONDS, 60));
	}

	public static int hexSealCooldownTicks() {
		return hexSealCooldownSeconds() * 20;
	}

	public static boolean enableCovenantAcquisition() {
		return boolOr(ENABLE_COVENANT_ACQUISITION, true);
	}

	public static int covenantLootChancePercent() {
		return Math.max(0, Math.min(100, intOr(COVENANT_LOOT_CHANCE_PERCENT, 15)));
	}

	public static int covenantPityChests() {
		return Math.max(0, intOr(COVENANT_PITY_CHESTS, 10));
	}

	public static boolean enableHumbleingBundle() {
		return boolOr(ENABLE_HUMBLEING_BUNDLE, true);
	}

	public static int humbleingBundleExtraLootChancePercent() {
		return Math.max(0, Math.min(100, intOr(HUMBLEING_BUNDLE_EXTRA_LOOT_CHANCE, 50)));
	}

	public static int humbleingBundleNaturalLootChancePercent() {
		return Math.max(0, Math.min(100, intOr(HUMBLEING_BUNDLE_NATURAL_LOOT_CHANCE, 5)));
	}

	public static int bodySetDamageReductionPercent() {
		return intOr(BODY_SET_DAMAGE_REDUCTION_PERCENT, 20);
	}

	public static boolean enableInvulnerabilityChange() {
		try {
			return ENABLE_INVULNERABILITY_CHANGE.get();
		} catch (IllegalStateException exception) {
			return true;
		}
	}

	/** 1.8.6：真伤命中后是否清帧（默认开） */
	public static boolean clearIframesAfterTrueDamage() {
		try {
			return CLEAR_IFRAMES_AFTER_TRUE_DAMAGE.get();
		} catch (IllegalStateException exception) {
			return true;
		}
	}

	/** 2.0.0 / 2.17：定值真伤是否吃本模组的出伤乘区（默认关） */
	public static boolean exactDamageGetsMultiplier() {
		try {
			return EXACT_DAMAGE_GETS_MULTIPLIER.get();
		} catch (IllegalStateException exception) {
			return false;
		}
	}

	/** 2.0.0 / 2.9：真伤是否补齐第三方限伤差额（默认开） */
	public static boolean trueDamageIgnoresDamageLimits() {
		try {
			return TRUE_DAMAGE_IGNORES_DAMAGE_LIMITS.get();
		} catch (IllegalStateException exception) {
			return true;
		}
	}

	/** 2.0.0 / 2.9：补差是否对玩家目标生效（默认关） */
	public static boolean trueDamageLimitAffectsPlayers() {
		try {
			return TRUE_DAMAGE_LIMIT_AFFECTS_PLAYERS.get();
		} catch (IllegalStateException exception) {
			return false;
		}
	}

	/** 自检专用：临时切换 2.17 开关，调用方必须在 finally 中恢复 */
	public static void setExactDamageGetsMultiplierForDevCheck(boolean enabled) {
		EXACT_DAMAGE_GETS_MULTIPLIER.set(enabled);
	}

	/** 自检专用：临时切换 2.9 总开关，调用方必须在 finally 中恢复 */
	public static void setTrueDamageIgnoresDamageLimitsForDevCheck(boolean enabled) {
		TRUE_DAMAGE_IGNORES_DAMAGE_LIMITS.set(enabled);
	}

	/** 自检专用：临时切换 2.9 玩家目标开关，调用方必须在 finally 中恢复 */
	public static void setTrueDamageLimitAffectsPlayersForDevCheck(boolean enabled) {
		TRUE_DAMAGE_LIMIT_AFFECTS_PLAYERS.set(enabled);
	}

	public static int invulnerabilityTicks() {
		return intOr(INVULNERABILITY_TICKS, 5);
	}

	/** 帧伤 / 持续环境伤害的有效无敌窗口（tick） */
	public static int invulnerabilityTicksFrameDamage() {
		return intOr(INVULNERABILITY_TICKS_FRAME_DAMAGE, 10);
	}

	/** 额外按「帧伤」处理的伤害类型 id 列表 */
	public static List<? extends String> frameDamageIds() {
		try {
			return FRAME_DAMAGE_IDS.get();
		} catch (IllegalStateException exception) {
			return List.of();
		}
	}

	/** 是否每 5 秒汇总一条受伤节流日志 */
	public static boolean logIframeThrottle() {
		return boolOr(LOG_IFRAME_THROTTLE, true);
	}

	public static double maxAttackSpeed() {
		return doubleOr(MAX_ATTACK_SPEED, 4.0D);
	}

	public static int glowRadius() {
		// 1.8.3：兜底值与注册默认值统一为 24（旧注释与兜底值写的 15 是过期数据）
		return intOr(GLOW_RADIUS, 24);
	}

	public static int mindBonusPercent() {
		return intOr(MIND_BONUS_PERCENT, 10);
	}

	public static double soulHearts() {
		return intOr(SOUL_HEARTS, 3);
	}

	/** 每点魂心换算的黄血量 */
	public static double absorptionPerSoulHeart() {
		return doubleOr(ABSORPTION_PER_SOUL_HEART, 2.0D);
	}

	/** 魂心 HUD：是否启用自绘魂心 */
	public static boolean enableSoulHeartHud() {
		return boolOr(ENABLE_SOUL_HEART_HUD, true);
	}

	/**
	 * 魂心 HUD 的布局模式（1.8.5）：`auto` / `vanilla` / `single_row`，统一小写。
	 *
	 * <p>非法值一律按 `auto` 处理，避免手改配置文件写出拼写错误时 HUD 直接消失。
	 */
	public static String soulHeartHudLayout() {
		String raw;
		try {
			raw = SOUL_HEART_HUD_LAYOUT.get();
		} catch (IllegalStateException exception) {
			return "auto";
		}
		if (raw == null) {
			return "auto";
		}
		String normalized = raw.trim().toLowerCase(java.util.Locale.ROOT);
		return switch (normalized) {
			case "vanilla", "single_row", "classic_row" -> normalized;
			default -> "auto";
		};
	}

	/** 魂心 HUD 的额外纵向偏移（像素，正数向下） */
	public static int soulHeartHudOffsetY() {
		return intOr(SOUL_HEART_HUD_OFFSET_Y, 0);
	}

	/** 魂心破碎：击退强度 */
	public static double soulShatterKnockback() {
		return doubleOr(SOUL_SHATTER_KNOCKBACK, 2.0D);
	}

	/** 魂心破碎：作用半径（格） */
	public static double soulShatterRadius() {
		return intOr(SOUL_SHATTER_RADIUS, 7);
	}

	/** 魂心破碎：无敌秒数 */
	public static double soulShatterInvulnerableSeconds() {
		return doubleOr(SOUL_SHATTER_INVULNERABLE_SECONDS, 5.0D);
	}

	public static int soulRefreshSeconds() {
		return intOr(SOUL_REFRESH_SECONDS, 30);
	}

	/** 三件套齐时的免死几率（百分比） */
	public static int deathImmunityPercent() {
		return intOr(DEATH_IMMUNITY_PERCENT, 20);
	}

	// ==================== 七罪效果 ====================

	private static boolean boolOr(ForgeConfigSpec.BooleanValue value, boolean fallback) {
		try {
			return value.get();
		} catch (IllegalStateException exception) {
			return fallback;
		}
	}

	/** 七罪效果总开关 */
	public static boolean enableSinEffects() {
		return boolOr(ENABLE_SIN_EFFECTS, true);
	}

	public static int prideKillRequired() {
		return intOr(PRIDE_KILL_REQUIRED, 10);
	}

	public static double prideDamagePerPercent() {
		return doubleOr(PRIDE_DAMAGE_PER_PERCENT, 1.0D);
	}

	public static int prideIncomingDamagePercent() {
		return intOr(PRIDE_INCOMING_DAMAGE_PERCENT, 50);
	}

	public static int envyObserveRadius() {
		return intOr(ENVY_OBSERVE_RADIUS, 16);
	}

	public static int envyBonusPercent() {
		return intOr(ENVY_BONUS_PERCENT, 50);
	}

	public static int envyHostileRadius() {
		return intOr(ENVY_HOSTILE_RADIUS, 8);
	}

	public static int envyHostileRefreshTicks() {
		return intOr(ENVY_HOSTILE_REFRESH_TICKS, 20);
	}

	public static int wrathKillRequired() {
		return intOr(WRATH_KILL_REQUIRED, 100);
	}

	public static double wrathRandomMin() {
		return doubleOr(WRATH_RANDOM_MIN, 0.5D);
	}

	public static double wrathRandomMax() {
		return doubleOr(WRATH_RANDOM_MAX, 1.5D);
	}

	public static double wrathRandomMaxRedeemed() {
		return doubleOr(WRATH_RANDOM_MAX_REDEEMED, 2.0D);
	}

	public static int wrathSelfHitPercent() {
		return intOr(WRATH_SELF_HIT_PERCENT, 15);
	}

	/** 暴怒自伤倍率（1.8.0；自伤只会把血量打到 1 点，永不致死） */
	public static double wrathSelfHitMultiplier() {
		return doubleOr(WRATH_SELF_HIT_MULTIPLIER, 0.5D);
	}

	public static int slothSleepRequired() {
		return intOr(SLOTH_SLEEP_REQUIRED, 3);
	}

	/** 「早睡」的判定小时（20 = 晚上 8 点）：入睡时刻的游戏时钟早于该小时才算 */
	public static int slothSleepBeforeHour() {
		return intOr(SLOTH_SLEEP_BEFORE_HOUR, 20);
	}

	public static int slothResistanceAmplifier() {
		return intOr(SLOTH_RESISTANCE_AMPLIFIER, 0);
	}

	public static int slothResistanceAmplifierRedeemed() {
		return intOr(SLOTH_RESISTANCE_AMPLIFIER_REDEEMED, 1);
	}

	public static int slothSlowdownPercent() {
		return intOr(SLOTH_SLOWDOWN_PERCENT, 20);
	}

	public static int greedDiamondThreshold() {
		return intOr(GREED_DIAMOND_THRESHOLD, 36);
	}

	/** 「纯洁无瑕」：要求的最低佩戴率（百分比） */
	public static int flawlessMinWearingPercent() {
		return intOr(FLAWLESS_MIN_WEARING_PERCENT, 99);
	}

	/** 「纯洁无瑕」：开局宽限（秒） */
	public static int flawlessUnwornGraceSeconds() {
		return intOr(FLAWLESS_UNWORN_GRACE_SECONDS, 120);
	}

	public static int greedDamagePerDiamondPercent() {
		return intOr(GREED_DAMAGE_PER_DIAMOND_PERCENT, 1);
	}

	public static int greedDamageCapPercent() {
		return intOr(GREED_DAMAGE_CAP_PERCENT, 64);
	}

	public static double greedLowDiamondDamageFactor() {
		return doubleOr(GREED_LOW_DIAMOND_DAMAGE_FACTOR, 0.10D);
	}

	public static int greedDeathDiamondMin() {
		return intOr(GREED_DEATH_DIAMOND_MIN, 3);
	}

	public static int greedDeathDiamondMax() {
		return intOr(GREED_DEATH_DIAMOND_MAX, 8);
	}

	public static int gluttonyMealRequired() {
		return intOr(GLUTTONY_MEAL_REQUIRED, 10);
	}

	public static double gluttonySaturationThreshold() {
		return doubleOr(GLUTTONY_SATURATION_THRESHOLD, 8.0D);
	}

	public static double gluttonyKillHeal() {
		return doubleOr(GLUTTONY_KILL_HEAL, 2.0D);
	}

	public static int gluttonyKillFood() {
		return intOr(GLUTTONY_KILL_FOOD, 1);
	}

	public static int gluttonyFoodCap() {
		return intOr(GLUTTONY_FOOD_CAP, 18);
	}

	public static int gluttonyDrainSeconds() {
		return intOr(GLUTTONY_DRAIN_SECONDS, 20);
	}

	public static int gluttonyWeakFoodThreshold() {
		return intOr(GLUTTONY_WEAK_FOOD_THRESHOLD, 10);
	}

	public static int lustBreedRequired() {
		return intOr(LUST_BREED_REQUIRED, 10);
	}

	public static int lustStripArmorPercent() {
		return intOr(LUST_STRIP_ARMOR_PERCENT, 15);
	}

	public static int lustArmorReductionPercent() {
		return intOr(LUST_ARMOR_REDUCTION_PERCENT, 30);
	}

	public static int lustSelfStripPercent() {
		return intOr(LUST_SELF_STRIP_PERCENT, 15);
	}

	// ==================== 七德加成 ====================

	public static boolean enableVirtueEffects() {
		return boolOr(ENABLE_VIRTUE_EFFECTS, true);
	}

	public static int humilityDamageBonusPercent() {
		return intOr(HUMILITY_DAMAGE_BONUS_PERCENT, 15);
	}

	public static int charitySpeedPercentPerDrop() {
		return intOr(CHARITY_SPEED_PERCENT_PER_DROP, 2);
	}

	public static int charitySpeedCapPercent() {
		return intOr(CHARITY_SPEED_CAP_PERCENT, 10);
	}

	public static int charityDurationSeconds() {
		return intOr(CHARITY_DURATION_SECONDS, 30);
	}

	public static int chastityDurabilityPerSecond() {
		return intOr(CHASTITY_DURABILITY_PER_SECOND, 1);
	}

	public static double kindnessHealPerSecond() {
		return doubleOr(KINDNESS_HEAL_PER_SECOND, 1.0D);
	}

	public static int kindnessRadius() {
		return intOr(KINDNESS_RADIUS, 7);
	}

	public static int patienceBonusPercentPerHit() {
		return intOr(PATIENCE_BONUS_PERCENT_PER_HIT, 6);
	}

	public static int patienceCapPercent() {
		return intOr(PATIENCE_CAP_PERCENT, 30);
	}

	public static int patienceResetSeconds() {
		return intOr(PATIENCE_RESET_SECONDS, 4);
	}

	public static int diligenceSpeedPercent() {
		return intOr(DILIGENCE_SPEED_PERCENT, 10);
	}

	// ==================== 加护（救恩的领域） ====================

	public static double salvationRadius() {
		return doubleOr(SALVATION_RADIUS, 3.0D);
	}

	public static double salvationExtendedRadius() {
		return doubleOr(SALVATION_RADIUS_EXTENDED, 4.0D);
	}

	public static double salvationLockSeconds() {
		return doubleOr(SALVATION_LOCK_SECONDS, 1.0D);
	}

	public static int salvationDamage() {
		return intOr(SALVATION_DAMAGE, 7);
	}

	public static double salvationCooldownSeconds() {
		return doubleOr(SALVATION_COOLDOWN_SECONDS, 0.5D);
	}

	// ==================== 圣光 / 神圣斗篷（1.5.4） ====================

	public static boolean enableHolyLight() {
		return boolOr(ENABLE_HOLY_LIGHT, true);
	}

	public static int holyLightChancePercent() {
		return intOr(HOLY_LIGHT_CHANCE_PERCENT, 15);
	}

	/** 圣光：与神性同戴时的触发几率（百分比，1.6.10 联动） */
	public static int holyLightChancePercentGodhead() {
		return intOr(HOLY_LIGHT_CHANCE_PERCENT_GODHEAD, 25);
	}

	public static int holyLightDamagePercent() {
		return intOr(HOLY_LIGHT_DAMAGE_PERCENT, 150);
	}

	public static double holyLightRadius() {
		return doubleOr(HOLY_LIGHT_RADIUS, 1.75D);
	}

	public static int holyLightSecondaryPercent() {
		return intOr(HOLY_LIGHT_SECONDARY_PERCENT, 85);
	}

	/** 两把长矛触发圣光的基础概率（%）。 */
	public static int holyLightChancePercentSpear() {
		return intOr(HOLY_LIGHT_CHANCE_PERCENT_SPEAR, 10);
	}

	/** 炽天使之枪：投掷命中落点的圣光爆发真伤（1.7.9） */
	public static int holyLightBurstDamage() {
		return intOr(HOLY_LIGHT_BURST_DAMAGE, 14);
	}

	/** 炽天使之枪：落点圣光爆发的半径（格，1.7.9） */
	public static int holyLightBurstRadius() {
		return intOr(HOLY_LIGHT_BURST_RADIUS, 4);
	}

	/** 炽天使之枪 + 神性：落点爆发的半径加成（格，1.7.10 联动） */
	public static int holyLightBurstRadiusGodhead() {
		return intOr(HOLY_LIGHT_BURST_RADIUS_GODHEAD, 1);
	}

	/** 炽天使之枪 + 神性：落点爆发的伤害加成（点，1.7.10 联动） */
	public static int holyLightBurstDamageGodhead() {
		return intOr(HOLY_LIGHT_BURST_DAMAGE_GODHEAD, 2);
	}

	public static boolean enableHolyMantle() {
		return boolOr(ENABLE_HOLY_MANTLE, true);
	}

	/** 神圣斗篷的无敌窗口（tick）：秒数 × 20 */
	public static int holyMantleInvulnerableTicks() {
		return Math.max(1, (int) Math.round(doubleOr(HOLY_MANTLE_INVULNERABLE_SECONDS, 1.0D) * 20.0D));
	}

	/** 神圣斗篷 + 神性（联动）的无敌窗口（tick）：秒数 × 20 */
	public static int holyMantleInvulnerableTicksGodhead() {
		return Math.max(1,
				(int) Math.round(doubleOr(HOLY_MANTLE_INVULNERABLE_SECONDS_GODHEAD, 1.5D) * 20.0D));
	}

	// ==================== 圣心（1.5.5） ====================

	public static double sacredHeartMaxHealth() {
		return doubleOr(SACRED_HEART_MAX_HEALTH, 10.0D);
	}

	public static double sacredHeartArmor() {
		return doubleOr(SACRED_HEART_ARMOR, 5.0D);
	}

	public static double sacredHeartToughness() {
		return doubleOr(SACRED_HEART_TOUGHNESS, 5.0D);
	}

	public static double sacredHeartAttackSpeed() {
		return doubleOr(SACRED_HEART_ATTACK_SPEED, 0.5D);
	}

	public static int sacredHeartMovementPercent() {
		return intOr(SACRED_HEART_MOVEMENT_PERCENT, 15);
	}

	public static int sacredHeartBreakSpeedPercent() {
		return intOr(SACRED_HEART_BREAK_SPEED_PERCENT, 15);
	}

	public static int sacredHeartDamagePercent() {
		return intOr(SACRED_HEART_DAMAGE_PERCENT, 30);
	}

	public static double sacredHeartArrowRadius() {
		return doubleOr(SACRED_HEART_ARROW_RADIUS, 8.0D);
	}

	/** 圣心 + 神性（联动）的箭矢追踪半径（格） */
	public static double sacredHeartArrowRadiusGodhead() {
		return doubleOr(SACRED_HEART_ARROW_RADIUS_GODHEAD, 12.0D);
	}

	/** 圣心：投掷初速加成（百分比，1.7.10 联动） */
	public static int sacredHeartThrowSpeedPercent() {
		return intOr(SACRED_HEART_THROW_SPEED_PERCENT, 25);
	}

	public static boolean enableArrowHoming() {
		return boolOr(ENABLE_ARROW_HOMING, true);
	}

	// ==================== 神性（1.5.5） ====================

	public static boolean enableGodhead() {
		return boolOr(ENABLE_GODHEAD, true);
	}

	public static int godheadBeamChargeTicks() {
		return Math.max(1, (int) Math.round(doubleOr(GODHEAD_BEAM_CHARGE_SECONDS, 1.5D) * 20.0D));
	}

	public static int godheadBeamCooldownTicks() {
		return Math.max(0, (int) Math.round(doubleOr(GODHEAD_BEAM_COOLDOWN_SECONDS, 5.0D) * 20.0D));
	}

	public static int godheadBeamRadius() {
		return intOr(GODHEAD_BEAM_RADIUS, 3);
	}

	public static int godheadBeamLength() {
		return intOr(GODHEAD_BEAM_LENGTH, 35);
	}

	public static double godheadSalvationRadius() {
		return doubleOr(GODHEAD_SALVATION_RADIUS, 5.0D);
	}

	public static double godheadAuraRadius() {
		return doubleOr(GODHEAD_AURA_RADIUS, 8.0D);
	}

	public static int godheadAuraDamage() {
		return intOr(GODHEAD_AURA_DAMAGE, 2);
	}

	public static int godheadDamagePercent() {
		return intOr(GODHEAD_DAMAGE_PERCENT, 20);
	}

	// ==================== 训练人偶 / 启示之光 / 心之碎片（1.5.6） ====================

	/** 救恩领域与神性光环是否把训练人偶当作目标 */
	public static boolean affectTargetDummies() {
		return boolOr(AFFECT_TARGET_DUMMIES, true);
	}

	public static boolean enableRevelationLightBuff() {
		return boolOr(ENABLE_REVELATION_LIGHT_BUFF, true);
	}

	/** 启示之光 buff 时长（tick） */
	public static int revelationLightBuffTicks() {
		return Math.max(1, (int) Math.round(doubleOr(REVELATION_LIGHT_BUFF_SECONDS, 7.0D) * 20.0D));
	}

	public static boolean enableHeartShardDrop() {
		return boolOr(ENABLE_HEART_SHARD_DROP, true);
	}

	public static double heartShardDropChance() {
		return doubleOr(HEART_SHARD_DROP_CHANCE, 0.5D);
	}

	public static double heartShardBossChance() {
		return doubleOr(HEART_SHARD_BOSS_CHANCE, 5.0D);
	}

	public static double heartShardDragonChance() {
		return doubleOr(HEART_SHARD_DRAGON_CHANCE, 20.0D);
	}

	/** 心之碎片：是否打印判定过程日志 */
	public static boolean logDropChecks() {
		return boolOr(LOG_DROP_CHECKS, true);
	}

	public static boolean enableDemonicBrandMark() {
		return boolOr(ENABLE_DEMONIC_BRAND_MARK, true);
	}

	public static int demonicBrandTicks() {
		return Math.max(1, (int) Math.round(doubleOr(DEMONIC_BRAND_SECONDS, 7.0D) * 20.0D));
	}

	public static boolean enableBrokenHeartDrop() {
		return boolOr(ENABLE_BROKEN_HEART_DROP, true);
	}

	public static double brokenHeartDropChance() {
		return doubleOr(BROKEN_HEART_DROP_CHANCE, 0.5D);
	}

	public static double brokenHeartBossChance() {
		return doubleOr(BROKEN_HEART_BOSS_CHANCE, 5.0D);
	}

	public static double brokenHeartDragonChance() {
		return doubleOr(BROKEN_HEART_DRAGON_CHANCE, 20.0D);
	}

	public static boolean logBrokenHeartDropChecks() {
		return boolOr(LOG_BROKEN_HEART_DROP_CHECKS, true);
	}

	// ==================== 恶魔交易（1.5.9） ====================

	public static boolean enableDemonDeal() {
		return boolOr(ENABLE_DEMON_DEAL, true);
	}

	/** 灵魂沙峡谷驻留秒数 */
	public static int demonBiomeDwellSeconds() {
		return intOr(DEMON_BIOME_DWELL_SECONDS, 5);
	}

	/** 签约蓄力 tick 数 */
	public static int demonChargeTicks() {
		return Math.max(1, (int) Math.round(doubleOr(DEMON_CHARGE_SECONDS, 5.0D) * 20.0D));
	}

	/** 逐行台词的间隔（tick） */
	public static int demonLineDelayTicks() {
		return Math.max(1, intOr(DEMON_LINE_DELAY_TICKS, 40));
	}

	/** 蓄力时视野最多收缩的比例（0.20 = 20%） */
	public static double demonChargeFovScale() {
		return doubleOr(DEMON_CHARGE_FOV_SCALE, 0.20D);
	}

	/**
	 * 自检用：直接读配置项的**新默认值**（不受"已存在的旧配置文件不会被改写"影响）。
	 */
	public static int demonLineDelayDefaultTicks() {
		return ((Number) DEMON_LINE_DELAY_TICKS.getDefault()).intValue();
	}

	/** 自检用：直接读 {@code charge_fov_scale} 的新默认值 */
	public static double demonChargeFovDefaultScale() {
		return ((Number) DEMON_CHARGE_FOV_SCALE.getDefault()).doubleValue();
	}

	// ==================== 恶魔契约 / 邪恶度（1.6.0） ====================

	public static boolean enableDemonPact() {
		return boolOr(ENABLE_DEMON_PACT, true);
	}

	/** 献祭时对村民追加的真实伤害 */
	public static double pactVillagerSacrificeDamage() {
		return doubleOr(PACT_VILLAGER_DAMAGE, 10000.0D);
	}

	/** 黑心心数 */
	public static double pactBlackHearts() {
		return doubleOr(PACT_BLACK_HEARTS, 2.0D);
	}

	/** 每颗黑心的吸收点数 */
	public static double pactAbsorptionPerBlackHeart() {
		return doubleOr(PACT_ABSORPTION_PER_HEART, 2.0D);
	}

	/** 黑心池上限（点） */
	public static double pactBlackHeartMaxPoints() {
		return pactBlackHearts() * pactAbsorptionPerBlackHeart();
	}

	public static double pactDamagePercent() {
		return doubleOr(PACT_DAMAGE_PERCENT, 16.0D);
	}

	public static double pactAttackSpeedPercent() {
		return doubleOr(PACT_ATTACK_SPEED_PERCENT, 16.0D);
	}

	public static double pactHealthPerCursePercent() {
		return doubleOr(PACT_HEALTH_PER_CURSE_PERCENT, 2.0D);
	}

	public static double pactSpeedPerCursePercent() {
		return doubleOr(PACT_SPEED_PER_CURSE_PERCENT, 2.0D);
	}

	public static int pactMaxEffectiveCurses() {
		return intOr(PACT_MAX_EFFECTIVE_CURSES, 20);
	}

	public static double pactSpeedCapPercent() {
		return doubleOr(PACT_SPEED_CAP_PERCENT, 30.0D);
	}

	public static int pactLifestealCurseThreshold() {
		return intOr(PACT_LIFESTEAL_CURSE_THRESHOLD, 3);
	}

	public static double pactLifestealPercent() {
		return doubleOr(PACT_LIFESTEAL_PERCENT, 6.0D);
	}

	public static double pactLifestealPerExtraCursePercent() {
		return doubleOr(PACT_LIFESTEAL_PER_EXTRA_CURSE_PERCENT, 0.5D);
	}

	public static double pactLifestealCapPercent() {
		return doubleOr(PACT_LIFESTEAL_CAP_PERCENT, 12.0D);
	}

	// ===== 仪式法袍 / 撒旦圣经（1.6.1） =====

	/** 仪式法袍：总开关 */
	public static boolean enableRobe() {
		return boolOr(ENABLE_ROBE, true);
	}

	/** 仪式法袍：黑心池上限加成（心数） */
	public static double robeBlackHearts() {
		return doubleOr(ROBE_BLACK_HEARTS, 2.0D);
	}

	/** 仪式法袍：攻击力加成（加法） */
	public static double robeAttackDamage() {
		return doubleOr(ROBE_ATTACK_DAMAGE, 2.0D);
	}

	/** 仪式法袍：佩戴时替换掉的每日衰减 */
	public static double robeDailyDecay() {
		return doubleOr(ROBE_DAILY_DECAY, 3.0D);
	}

	/** 撒旦圣经：总开关 */
	public static boolean enableSatanicBible() {
		return boolOr(ENABLE_SATANIC_BIBLE, true);
	}

	/** 撒旦圣经：黑心池上限加成（心数） */
	public static double satanicBibleBlackHearts() {
		return doubleOr(SATANIC_BIBLE_BLACK_HEARTS, 1.0D);
	}

	/** 撒旦圣经：黑心补满的间隔（秒） */
	public static int satanicRefillSeconds() {
		return Math.max(1, intOr(SATANIC_REFILL_SECONDS, 30));
	}

	/** 撒旦圣经：黑心碎裂半径（格） */
	public static double satanicShatterRadius() {
		return intOr(SATANIC_SHATTER_RADIUS, 18);
	}

	/** 撒旦圣经：黑心碎裂伤害 */
	public static double satanicShatterDamage() {
		return doubleOr(SATANIC_SHATTER_DAMAGE, 24.0D);
	}

	/** 黑心破碎后的无敌秒数 */
	public static double blackShatterInvulnerableSeconds() {
		return doubleOr(BLACK_SHATTER_INVULNERABLE_SECONDS, 0.5D);
	}

	/** 咒印：佩戴时覆盖的黑心碎裂伤害 */
	public static double markShatterDamage() {
		return doubleOr(MARK_SHATTER_DAMAGE, 40.0D);
	}

	/** 咒印 + 亚巴顿（联动）覆盖的黑心碎裂伤害（默认 60） */
	public static double markShatterDamageAbaddon() {
		return doubleOr(MARK_SHATTER_DAMAGE_ABADDON, 60.0D);
	}

	/** 咒印：佩戴时是否把邪恶每日衰减压到 0 */
	public static boolean markStopsEvilDecay() {
		return boolOr(MARK_STOPS_EVIL_DECAY, true);
	}

	/** 咒印：黑心池上限加成（心数） */
	public static double markBlackHearts() {
		return doubleOr(MARK_BLACK_HEARTS, 3.0D);
	}

	/** 复仇之魂：每秒狱火伤害 */
	public static double vengefulHellfireDamage() {
		return doubleOr(VENGEFUL_HELLFIRE_DAMAGE, 6.0D);
	}

	/** 复仇之魂：狱火半径（格） */
	public static double vengefulHellfireRadius() {
		return intOr(VENGEFUL_HELLFIRE_RADIUS, 3);
	}

	/** 夜之幽魂：移动速度加成（百分比） */
	public static double nightWraithMovementPercent() {
		return doubleOr(NIGHT_WRAITH_MOVEMENT_PERCENT, 20.0D);
	}

	public static int evilMax() {
		return intOr(EVIL_MAX, 1000);
	}

	/** 每 1 点邪恶提供的加成（%，奇偶交替） */
	public static double evilPerPointPercent() {
		return doubleOr(EVIL_PER_POINT_PERCENT, 0.1D);
	}

	public static double evilFriendlyGain() {
		return doubleOr(EVIL_FRIENDLY, 1.0D);
	}

	public static double evilNeutralGain() {
		return doubleOr(EVIL_NEUTRAL, 0.5D);
	}

	public static double evilHostileGain() {
		return doubleOr(EVIL_HOSTILE, 0.1D);
	}

	public static double evilWardenWitherGain() {
		return doubleOr(EVIL_WARDEN_WITHER, 10.0D);
	}

	public static double evilDragonGain() {
		return doubleOr(EVIL_DRAGON, 20.0D);
	}

	public static double evilDailyCap() {
		return doubleOr(EVIL_DAILY_CAP, 100.0D);
	}

	public static double evilDailyDecay() {
		return doubleOr(EVIL_DAILY_DECAY, 5.0D);
	}

	public static double evilFriendlyDailyCap() {
		return doubleOr(EVIL_FRIENDLY_DAILY_CAP, 20.0D);
	}

	/** 错误位置提示的最短间隔（tick） */
	public static int demonErrorCooldownTicks() {
		return Math.max(0, intOr(DEMON_ERROR_COOLDOWN_SECONDS, 5) * 20);
	}

	// ==================== 五芒星（1.5.8） ====================

	/** 五芒星：佩戴时的近战伤害加成（默认 +1） */
	public static double pentagramAttackDamage() {
		return doubleOr(PENTAGRAM_ATTACK_DAMAGE, 1.0D);
	}

	/** 五芒星：累计持有多少秒后发那句「交易」消息（默认 300 秒） */
	public static int pentagramMessageSeconds() {
		return intOr(PENTAGRAM_MESSAGE_SECONDS, 300);
	}

	public static double haloMaxHealth() {
		return doubleOr(HALO_MAX_HEALTH, 4.0D);
	}

	public static double haloAttackDamage() {
		return doubleOr(HALO_ATTACK_DAMAGE, 2.0D);
	}

	public static double haloAttackSpeed() {
		return doubleOr(HALO_ATTACK_SPEED, 0.2D);
	}

	public static double haloArmor() {
		return doubleOr(HALO_ARMOR, 2.0D);
	}

	public static double haloArmorToughness() {
		return doubleOr(HALO_ARMOR_TOUGHNESS, 2.0D);
	}

	public static int haloMovementPercent() {
		return intOr(HALO_MOVEMENT_PERCENT, 10);
	}

	public static int haloBreakSpeedPercent() {
		return intOr(HALO_BREAK_SPEED_PERCENT, 10);
	}

	/** 佩戴七罪之源（且至少激活一项）时光环属性的倍率 */
	public static double haloSinMultiplier() {
		return doubleOr(HALO_SIN_MULTIPLIER, 0.5D);
	}

	/** 佩戴美德时光环属性的倍率 */
	public static double haloVirtueMultiplier() {
		return doubleOr(HALO_VIRTUE_MULTIPLIER, 2.0D);
	}

	/** 光环（1.7.1）：生命值低于该百分比时获得「生命回复」 */
	public static int haloRegenThresholdPercent() {
		return intOr(HALO_REGEN_THRESHOLD_PERCENT, 50);
	}

	/** 光环（1.7.1）：生命回复等级（amplifier；0 = 生命回复 I） */
	public static int haloRegenAmplifier() {
		return intOr(HALO_REGEN_AMPLIFIER, 0);
	}

	// ==================== 恶魔王冠（1.7.1） ====================

	public static boolean enableDevilCrown() {
		return boolOr(ENABLE_DEVIL_CROWN, true);
	}

	public static int devilCrownMovementPercent() {
		return intOr(DEVIL_CROWN_MOVEMENT_PERCENT, 20);
	}

	public static double devilCrownAttackSpeed() {
		return doubleOr(DEVIL_CROWN_ATTACK_SPEED, 0.4D);
	}

	public static double devilCrownMeleeDamage() {
		return doubleOr(DEVIL_CROWN_MELEE_DAMAGE, 6.0D);
	}

	public static double devilCrownMaxHealth() {
		return doubleOr(DEVIL_CROWN_MAX_HEALTH, -4.0D);
	}

	public static double devilCrownArmor() {
		return doubleOr(DEVIL_CROWN_ARMOR, -4.0D);
	}

	public static double devilCrownArmorToughness() {
		return doubleOr(DEVIL_CROWN_ARMOR_TOUGHNESS, -4.0D);
	}

	/** 恶魔王冠：每损失 10% 生命值提升的造成伤害（百分比） */
	public static double devilCrownDamagePerDecilePercent() {
		return doubleOr(DEVIL_CROWN_DAMAGE_PER_DECILE_PERCENT, 3.0D);
	}

	/** 恶魔王冠：上述加成的上限（百分比） */
	public static double devilCrownDamageCapPercent() {
		return doubleOr(DEVIL_CROWN_DAMAGE_CAP_PERCENT, 15.0D);
	}

	// ===== 遁入暗影（1.7.5） =====

	/** 遁入暗影：总开关 */
	public static boolean enableShadowDash() {
		return boolOr(ENABLE_SHADOW_DASH, true);
	}

	/** 遁入暗影：技能判定时长（tick）= 加速时长 */
	public static int shadowDashDurationTicks(boolean darkArts) {
		return darkArts
				? intOr(SHADOW_DARK_ARTS_DURATION_TICKS, 40)
				: intOr(SHADOW_SACRIFICIAL_DURATION_TICKS, 20);
	}

	/** 遁入暗影：基础斩击倍率 */
	public static double shadowDashMultiplier(boolean darkArts) {
		return darkArts
				? doubleOr(SHADOW_DARK_ARTS_MULTIPLIER, 2.0D)
				: doubleOr(SHADOW_SACRIFICIAL_MULTIPLIER, 1.0D);
	}

	/** 遁入暗影：接触判定半径（格） */
	public static double shadowDashContactRadius() {
		return doubleOr(SHADOW_CONTACT_RADIUS, 2.0D);
	}

	/** 遁入暗影：强力斩击半径（格） */
	public static double shadowDashHeavyRadius() {
		return doubleOr(SHADOW_HEAVY_RADIUS, 3.0D);
	}

	/** 遁入暗影：技能判定期间的移动速度加成（百分比） */
	public static int shadowDashMovementPercent() {
		return intOr(SHADOW_MOVEMENT_PERCENT, 100);
	}

	/** 遁入暗影：冷却（tick，从无敌解除开始计时） */
	public static int shadowDashCooldownTicks() {
		return intOr(SHADOW_COOLDOWN_TICKS, 120);
	}

	/** 遁入暗影：逐个结算标记目标的间隔（tick） */
	public static int shadowDashResolveIntervalTicks() {
		return intOr(SHADOW_RESOLVE_INTERVAL_TICKS, 2);
	}

	/** 献祭匕首：连续多少秒没有匕首后开放「防丢失配方」 */
	public static int daggerRecoverySeconds() {
		return intOr(DAGGER_RECOVERY_SECONDS, 300);
	}

	/** 亚巴顿联动：遁入暗影时长加成（tick，1.7.10） */
	public static int shadowDashAbaddonDurationTicks() {
		return intOr(SHADOW_ABADDON_DURATION_TICKS, 20);
	}

	/** 亚巴顿联动：接触判定半径加成（格，1.7.10） */
	public static double shadowDashAbaddonContactRadius() {
		return doubleOr(SHADOW_ABADDON_CONTACT_RADIUS, 1.0D);
	}

	/** 亚巴顿联动：强力斩击半径加成（格，1.7.10） */
	public static double shadowDashAbaddonHeavyRadius() {
		return doubleOr(SHADOW_ABADDON_HEAVY_RADIUS, 2.0D);
	}

	// ==================== 献祭（1.8.2） ====================

	/** 献祭：总开关 */
	public static boolean enableSacrifice() {
		return boolOr(ENABLE_SACRIFICE, true);
	}

	/** 献祭：对自身造成的伤害点数 */
	public static double sacrificeSelfDamage() {
		return doubleOr(SACRIFICE_SELF_DAMAGE, 4.0D);
	}

	/** 献祭：近战增伤（百分比） */
	public static int sacrificeDamagePercent() {
		return intOr(SACRIFICE_DAMAGE_PERCENT, 40);
	}

	/** 献祭：增伤持续（tick） */
	public static int sacrificeDurationTicks() {
		return Math.max(1, (int) Math.round(doubleOr(SACRIFICE_DURATION_SECONDS, 8.0D) * 20.0D));
	}

	/** 献祭：增伤持续（秒，供提示用） */
	public static double sacrificeDurationSeconds() {
		return doubleOr(SACRIFICE_DURATION_SECONDS, 8.0D);
	}

	/** 献祭：冷却（tick） */
	public static int sacrificeCooldownTicks() {
		return Math.max(0, intOr(SACRIFICE_COOLDOWN_SECONDS, 8)) * 20;
	}

	// ==================== 神圣行动（1.8.2） ====================

	/** X 技能：长按蓄力秒数 */
	public static double divineActionChargeSeconds() {
		return doubleOr(DIVINE_ACTION_CHARGE_SECONDS, 1.0D);
	}

	/** X 技能：长按蓄力（tick，默认 1 秒 = 20） */
	public static int divineActionChargeTicks() {
		return Math.max(1, (int) Math.round(divineActionChargeSeconds() * 20.0D));
	}

	// ==================== 金刀片（1.7.10） ====================

	/** 金刀片：总开关 */
	public static boolean enableGoldenRazor() {
		return boolOr(ENABLE_GOLDEN_RAZOR, true);
	}

	/** 金刀片：命中伤害点数（不吃任何加成） */
	public static double razorDamage() {
		return doubleOr(RAZOR_DAMAGE, 5.0D);
	}

	/** 金刀片：投掷间隔（tick，默认 10 = 0.5 秒） */
	public static int razorCooldownTicks() {
		return Math.max(0, intOr(RAZOR_COOLDOWN_TICKS, 10));
	}

	/** 金刀片：出手速度 */
	public static double razorVelocity() {
		return doubleOr(RAZOR_VELOCITY, 1.8D);
	}

	/** 金刀片：穿透等级（原版口径） */
	public static int razorPierceLevel() {
		return intOr(RAZOR_PIERCE_LEVEL, 127);
	}

	/** 金刀片：幻影存活上限（tick） */
	public static int razorMaxLifeTicks() {
		return intOr(RAZOR_MAX_LIFE_TICKS, 200);
	}

	/** 金刀片：命中方块后的停留时长（tick，默认 100 = 5 秒） */
	public static int razorStuckTicks() {
		return Math.max(1, intOr(RAZOR_STUCK_TICKS, 100));
	}

	/** 是否在首次进入世界时发放七罪之源与光环 */
	public static boolean grantStartItems() {
		try {
			return GRANT_START_ITEMS.get();
		} catch (IllegalStateException exception) {
			return true;
		}
	}

	/** 首次发放时是否直接把七罪之源装进魂印栏 */
	public static boolean autoEquipSourceOfSins() {
		try {
			return AUTO_EQUIP_SOURCE_OF_SINS.get();
		} catch (IllegalStateException exception) {
			return false;
		}
	}

	public static int revealSeconds() {
		return intOr(REVEAL_SECONDS, 600);
	}

	public static int revealRadius() {
		return intOr(REVEAL_RADIUS, 1000);
	}

	public static int starAttackSpeedPercent() {
		return intOr(STAR_ATTACK_SPEED_PERCENT, 20);
	}

	public static int starDamagePercent() {
		return intOr(STAR_DAMAGE_PERCENT, 20);
	}

	public static double finalSoulHearts() {
		return intOr(FINAL_SOUL_HEARTS, 2);
	}

	public static double flightSpeedMultiplier() {
		return doubleOr(FLIGHT_SPEED_MULTIPLIER, 0.5D);
	}

	public static int transformRadius() {
		return intOr(TRANSFORM_RADIUS, 8);
	}

	public static int transformSeconds() {
		return intOr(TRANSFORM_SECONDS, 5);
	}

	public static double transformMaxMoveBlocks() {
		return doubleOr(TRANSFORM_MAX_MOVE_BLOCKS, 1.0D);
	}

	public static int beamLength() {
		return intOr(BEAM_LENGTH, 21);
	}

	public static int beamRadius() {
		return intOr(BEAM_RADIUS, 2);
	}

	public static int beamDamagePerTick() {
		return intOr(BEAM_DAMAGE_PER_TICK, 7);
	}

	/** 照射持续 tick 数（最少 1） */
	public static int beamDurationTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BEAM_DURATION_SECONDS, 1.5D) * 20.0D));
	}

	/** 两次结算间隔 tick 数（最少 1） */
	public static int beamDamageIntervalTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BEAM_DAMAGE_INTERVAL_SECONDS, 0.1D) * 20.0D));
	}

	/** 蓄力 tick 数（最少 1 tick） */
	public static int beamChargeTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BEAM_CHARGE_SECONDS, 2.5D) * 20.0D));
	}

	/** 冷却 tick 数 */
	public static int beamCooldownTicks() {
		return Math.max(0, intOr(BEAM_COOLDOWN_SECONDS, 10) * 20);
	}

	/** 光柱渲染的广播半径（格） */
	public static double beamBroadcastRadius() {
		return intOr(BEAM_BROADCAST_RADIUS, 128);
	}

	/** 蓄力时 FOV 最大收缩比例（0.15 = 15%） */
	public static double chargeFovScale() {
		return doubleOr(CHARGE_FOV_SCALE, 0.15D);
	}

	// ===== 硫磺火 / 恶魔之焰（1.6.4） =====

	/** 伤害池结算日志开关 */
	public static boolean logDamagePools() {
		return boolOr(LOG_DAMAGE_POOLS, false);
	}

	/** 是否启用硫磺火与恶魔之焰 */
	public static boolean enableBrimstone() {
		return boolOr(ENABLE_BRIMSTONE, true);
	}

	/** 恶魔之焰：蓄力的秒数（提示文本用） */
	public static double brimstoneChargeSeconds() {
		return doubleOr(BRIMSTONE_CHARGE_SECONDS, 1.5D);
	}

	/** 恶魔之焰：蓄力 tick 数（最少 1） */
	public static int brimstoneChargeTicks() {
		return Math.max(1, (int) Math.round(brimstoneChargeSeconds() * 20.0D));
	}

	/** 恶魔之焰：火柱长度（格） */
	public static int brimstoneBeamLength() {
		return intOr(BRIMSTONE_BEAM_LENGTH, 18);
	}

	/** 恶魔之焰：火柱半径（格） */
	public static int brimstoneBeamRadius() {
		return intOr(BRIMSTONE_BEAM_RADIUS, 2);
	}

	/** 恶魔之焰：持续照射 tick 数（最少 1） */
	public static int brimstoneDurationTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BRIMSTONE_DURATION_SECONDS, 1.3D) * 20.0D));
	}

	/** 恶魔之焰：每次结算的伤害点数 */
	public static int brimstoneDamagePerTick() {
		return intOr(BRIMSTONE_DAMAGE_PER_TICK, 6);
	}

	/** 恶魔之焰：两次结算之间的间隔 tick 数（最少 1） */
	public static int brimstoneDamageIntervalTicks() {
		return Math.max(1, (int) Math.round(doubleOr(BRIMSTONE_DAMAGE_INTERVAL_SECONDS, 0.1D) * 20.0D));
	}

	/** 恶魔之焰：冷却秒数（提示文本用） */
	public static int brimstoneCooldownSeconds() {
		return intOr(BRIMSTONE_COOLDOWN_SECONDS, 6);
	}

	/** 恶魔之焰：冷却 tick 数 */
	public static int brimstoneCooldownTicks() {
		return Math.max(0, brimstoneCooldownSeconds() * 20);
	}

	// ===== 玄秘魔眼 / 恐惧（1.6.5） =====

	/** 是否启用玄秘魔眼与「恐惧」 */
	public static boolean enableOccultEye() {
		return boolOr(ENABLE_OCCULT_EYE, true);
	}

	/** 注视距离（格） */
	public static double fearRadius() {
		return intOr(FEAR_RADIUS, 24);
	}

	/** 恐惧持续时间（tick） */
	public static int fearTicks() {
		return Math.max(1, intOr(FEAR_SECONDS, 6)) * 20;
	}

	/** 恐惧是否对玩家生效 */
	public static boolean fearAffectsPlayers() {
		return boolOr(FEAR_AFFECTS_PLAYERS, true);
	}

	/** 是否给注视目标施加发光 */
	public static boolean fearGlow() {
		return boolOr(FEAR_GLOW, true);
	}

	/** 发光是否对玩家生效 */
	public static boolean fearGlowAffectsPlayers() {
		return boolOr(FEAR_GLOW_AFFECTS_PLAYERS, true);
	}

	/** 对注视目标的伤害倍率 */
	public static double fearDamageMultiplier() {
		return doubleOr(FEAR_DAMAGE_MULTIPLIER, 1.3D);
	}

	/**
	 * 恐惧是否附带「黑暗」（1.6.6：新键 {@code fear_darkness}；旧键 {@code fear_blindness} 显式关闭时仍然尊重）。
	 */
	public static boolean fearDarkness() {
		return boolOr(FEAR_DARKNESS, true) && boolOr(FEAR_BLINDNESS_LEGACY, true);
	}

	public static int fearMiningFatigueAmplifier() {
		return intOr(FEAR_MINING_FATIGUE_AMPLIFIER, 2);
	}

	public static int fearSlownessAmplifier() {
		return intOr(FEAR_SLOWNESS_AMPLIFIER, 5);
	}

	public static int fearWeaknessAmplifier() {
		return intOr(FEAR_WEAKNESS_AMPLIFIER, 9);
	}

	/** 恐惧 + 亚巴顿（联动）：是否额外把目标移速归零 */
	public static boolean fearFreezeWithAbaddon() {
		return boolOr(FEAR_FREEZE_WITH_ABADDON, true);
	}

	// ==================== 深渊领主 / 狱火（1.6.7） ====================

	public static boolean enableAbyssLord() {
		return boolOr(ENABLE_ABYSS_LORD, true);
	}

	/** 狱火持续时间（tick）：每次命中刷新 */
	public static int hellfireTicks() {
		return Math.max(1, intOr(HELLFIRE_SECONDS, 6)) * 20;
	}

	/** 狱火持续时间（秒）—— 只用于提示文本 */
	public static int hellfireSeconds() {
		return Math.max(1, intOr(HELLFIRE_SECONDS, 6));
	}

	public static int hellfireMaxLevel() {
		return Math.max(1, intOr(HELLFIRE_MAX_LEVEL, 10));
	}

	/** 狱火 + 亚巴顿（联动）：满级时是否把目标「抗性提升」等级减半并持续覆盖 */
	public static boolean hellfireHalvesResistanceWithAbaddon() {
		return boolOr(HELLFIRE_HALVES_RESISTANCE_WITH_ABADDON, true);
	}

	/** 每级降低的护甲百分比（10 = 每级 -10%） */
	public static double hellfireArmorPercentPerLevel() {
		return doubleOr(HELLFIRE_ARMOR_PERCENT_PER_LEVEL, 10.0D);
	}

	/** 每级每秒的狱火伤害 */
	public static double hellfireDamagePerLevelPerSecond() {
		return doubleOr(HELLFIRE_DAMAGE_PER_LEVEL_PER_SECOND, 1.0D);
	}

	/** 恶魔线（当前持恶魔标记）是否免疫火焰并保持不着火 */
	public static boolean enableDemonFireImmunity() {
		return boolOr(ENABLE_DEMON_FIRE_IMMUNITY, true);
	}

	/** 复仇之魂：同时佩戴硫磺火时的作用半径（格） */
	public static int vengefulHellfireRadiusBrimstone() {
		return intOr(VENGEFUL_HELLFIRE_RADIUS_BRIMSTONE, 4);
	}

	// ==================== 亚巴顿（1.6.8） ====================

	public static boolean enableAbaddon() {
		return boolOr(ENABLE_ABADDON, true);
	}

	/** 亚巴顿继承的恶魔之焰：每次结算的狱火（真伤）点数 */
	public static int abaddonBeamDamagePerTick() {
		return intOr(ABADDON_BEAM_DAMAGE_PER_TICK, 9);
	}

	/** 亚巴顿继承的恶魔之焰：长按 V 的蓄力（tick，默认 1.0 秒） */
	public static int abaddonBeamChargeTicks() {
		return Math.max(1, (int) Math.round(doubleOr(ABADDON_BEAM_CHARGE_SECONDS, 1.0D) * 20.0D));
	}

	/** 亚巴顿继承的恶魔之焰：火柱长度（格） */
	public static int abaddonBeamLength() {
		return intOr(ABADDON_BEAM_LENGTH, 32);
	}

	/** 亚巴顿继承的恶魔之焰：火柱半径（格） */
	public static int abaddonBeamRadius() {
		return intOr(ABADDON_BEAM_RADIUS, 3);
	}

	/** 亚巴顿：被击杀复活后的冷却（tick） */
	public static int abaddonReviveCooldownTicks() {
		return Math.max(0, intOr(ABADDON_REVIVE_COOLDOWN_SECONDS, 1200)) * 20;
	}

	/** 亚巴顿：复活后的无敌与恶魔光环持续（tick） */
	public static int abaddonReviveTicks() {
		return Math.max(0, intOr(ABADDON_REVIVE_INVULNERABLE_SECONDS, 8)) * 20;
	}

	/** 恶魔光环半径（格） */
	public static double abaddonAuraRadius() {
		return doubleOr(ABADDON_AURA_RADIUS, 5.0D);
	}

	/** 恶魔光环每 tick 的真实伤害 */
	public static int abaddonAuraDamagePerTick() {
		return intOr(ABADDON_AURA_DAMAGE_PER_TICK, 6);
	}

	/** 复仇之魂：同时佩戴亚巴顿时的作用半径（格） */
	public static int vengefulHellfireRadiusAbaddon() {
		return intOr(VENGEFUL_HELLFIRE_RADIUS_ABADDON, 5);
	}
}
