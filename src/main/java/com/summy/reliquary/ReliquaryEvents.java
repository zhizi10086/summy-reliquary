package com.summy.reliquary;

import com.summy.reliquary.command.ReliquaryCommand;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.effect.AttributeManager;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.effect.DemonShadow;
import com.summy.reliquary.effect.HardcoreRevivalState;
import com.summy.reliquary.effect.SpearCombat;
import com.summy.reliquary.effect.DeathImmunity;
import com.summy.reliquary.effect.HaloState;
import com.summy.reliquary.effect.RiceHungerLock;
import com.summy.reliquary.effect.RevelationTracker;
import com.summy.reliquary.effect.RevelationAscension;
import com.summy.reliquary.effect.RevelationBeam;
import com.summy.reliquary.effect.RedemptionRecipeGate;
import com.summy.reliquary.effect.PlayerFlags;
import com.summy.reliquary.effect.SinRedemption;
import com.summy.reliquary.effect.SinFragments;
import com.summy.reliquary.effect.SpiritAltarSet;
import com.summy.reliquary.effect.ShadowStrikes;
import com.summy.reliquary.effect.SoulShield;
import com.summy.reliquary.effect.StarterKit;
import com.summy.reliquary.maid.MaidModeManager;
import com.summy.reliquary.advancement.SinChallenges;
import com.summy.reliquary.sin.SinManager;
import com.summy.reliquary.sin.SinEffects;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * 服务端 / 通用事件入口（全部走 Forge 事件总线，不依赖任何 Mixin）。
 */
@EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class ReliquaryEvents {
	/** 上次同步给客户端的「主世界有个人重生点」值（只在变化时补发包，避免每秒刷屏） */
	private static final java.util.Map<java.util.UUID, Boolean> LAST_OVERWORLD_RESPAWN = new java.util.HashMap<>();
	/** 1.7.9：上次看到的**主手物品**（天使线长矛的攻击距离加成要"切换物品即生效"） */
	private static final java.util.Map<java.util.UUID, net.minecraft.world.item.Item> LAST_MAIN_HAND =
			new java.util.HashMap<>();

	private ReliquaryEvents() {
	}

	/** 服务器启动完成后探测 LivingDamageEvent 金额写回是否真实生效。 */
	@SubscribeEvent
	public static void onServerStarted(ServerStartedEvent event) {
		com.summy.reliquary.effect.DamagePools.probeWritebackSupport(event.getServer());
	}

	/** 每个服务端 tick：维护邦邦女仆状态并锁定白饭佩戴者的饥饿值 */
	@SubscribeEvent
	public static void onServerTick(ServerTickEvent.Post event) {
		MinecraftServer server = event.getServer();
		MaidModeManager.tickServer(server);
		// 恶魔交易的台词逐行延迟发送（1.5.9）
		com.summy.reliquary.effect.DelayedChat.tick(server);
		// 天使名单：每秒兜底比对一次（登录 / 登出 / 标记变化时也会立刻重算）
		if (server.getTickCount() % 20 == 0) {
			com.summy.reliquary.effect.AngelRoster.refresh(server);
			// 恶魔名单：同口径兜底（1.5.9）
			com.summy.reliquary.effect.DemonRoster.refresh(server);
				// 1.7.6：献祭匕首的「防丢失配方」状态机（每秒一次）
				com.summy.reliquary.effect.DaggerRecovery.tickServer(server);
				// 1.7.9：圣光短矛的「防丢失配方」状态机（每秒一次）
				com.summy.reliquary.effect.SpearRecovery.tickServer(server);
			}
		RiceHungerLock.tick(server);
		SpiritAltarSet.tickServer(server);
		RevelationTracker.tickServer(server);
		RevelationAscension.tickServer(server);
		// 启示之光：驱动持续照射（结算 + 粒子）
		RevelationBeam.tickServer(server);
		// 救恩：领域审判（半径、锁定、伤害与粒子）
		com.summy.reliquary.effect.SalvationDomain.tickServer(server);
		// 免死后的 2 秒无敌守卫：清理过期项
		DeathImmunity.tick(server);
		// 神圣斗篷的无敌守卫：清理过期项
		com.summy.reliquary.effect.HolyMantle.tick(server);
		// 圣光：结算本 tick 记录的命中 + 重画还没过期的光柱
		com.summy.reliquary.effect.HolyLightEffect.tickServer(server);
		// 圣心：箭矢追踪（以箭矢为中心找最近的敌对生物）
		com.summy.reliquary.effect.SacredHeart.tick(server);
		// 誓约：推进神圣干预屏障与神圣裁决。
		com.summy.reliquary.effect.DivineIntervention.tickServer(server);
		com.summy.reliquary.effect.SacredVerdict.tickServer(server);
		// 玄秘魔眼（1.6.10 联动）：清理过期的"恐惧移速归零"
		com.summy.reliquary.effect.OccultEye.tickServer(server);
		// 遁入暗影（1.7.5）：推进两把仪式匕首的右键技能
		com.summy.reliquary.effect.ShadowDash.tickServer(server);
		// 神性：8 格光环审判（内部按每秒结算）
		com.summy.reliquary.effect.Godhead.tickAura(server);
		AttributeManager.tickServer(server);
	}

	/** 在服务端 tick 末收齐本刻厄咒命中，再按接收者结算。 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void settleHexTransfers(ServerTickEvent.Post event) {
		com.summy.reliquary.effect.HexSeal.tickServer(event.getServer());
	}

	/** 服务端停止时清掉活动光束与登记，避免残留到下一个存档 */
	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		RevelationBeam.clear();
		com.summy.reliquary.effect.ShadowDash.clear();
		com.summy.reliquary.sin.SinEffects.clearAllEnvyTargets();
		com.summy.reliquary.effect.AngelRoster.clear();
		com.summy.reliquary.effect.DemonRoster.clear();
		com.summy.reliquary.effect.DemonDeal.clear();
		com.summy.reliquary.effect.DelayedChat.clear();
		com.summy.reliquary.effect.PlayerFlags.clearDataReady();
		com.summy.reliquary.effect.DemonPact.clear();
		com.summy.reliquary.effect.Betrayal.clear();
		com.summy.reliquary.effect.HolyLightEffect.clear();
		com.summy.reliquary.effect.SalvationDomain.clear();
		SoulShield.clear();
		com.summy.reliquary.effect.Habit.clear();
		com.summy.reliquary.effect.CombatTuning.clear();
		com.summy.reliquary.effect.DamagePools.clear();
		com.summy.reliquary.effect.LifeDeath.clear();
		com.summy.reliquary.effect.DivineIntervention.clear();
		com.summy.reliquary.effect.SacredVerdict.clear();
		com.summy.reliquary.effect.BloodDebtAltar.clear();
		com.summy.reliquary.effect.HexSeal.clear();
		// 1.8.5 第二轮：换服务器 / 换加载器后必须重新探测 LivingDamageEvent 是否可用
		com.summy.reliquary.effect.DamagePools.resetCapabilityProbe();
		com.summy.reliquary.effect.Abaddon.clear();
		com.summy.reliquary.effect.Godhead.clearGuards();
		com.summy.reliquary.effect.Sacrifice.clear();
	}

	/**
	 * 玩家 tick 结束后维护黄血。
	 *
	 * <p>时机很关键：{@code PlayerTickEvent} 的 END 阶段发生在 {@code Player#tick()} 的最后，
	 * 也就是 summy-enchantment 那类"在 {@code LivingEntity#tick()} 末尾重写吸收值"的模组之后，
	 * 因此被它们清掉的黄血能在同一 tick 内补回来。
	 */
	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		SpearCombat.updateGrip(player);
		// 1.5.9：本模组数据就绪登记（"这个实体实例 tick 过"）—— 读档阶段的 canEquip 一律放行
		com.summy.reliquary.effect.PlayerFlags.markDataReady(player);
		// 1.7.9：主手换了就立刻重算属性 —— 长矛的"攻击距离 +0.5 / +1.0"不能等下一次 10 tick 校准
		net.minecraft.world.item.Item mainHand = player.getMainHandItem().getItem();
		if (LAST_MAIN_HAND.put(player.getUUID(), mainHand) != mainHand) {
			AttributeManager.apply(player);
		}
		// 伤害池（1.6.4）：清掉跨 tick 还没结算的"临时并入吸收值"残留
		com.summy.reliquary.effect.DamagePools.tickPlayer(player);
		HardcoreRevivalState.tick(player);
		DemonShadow.tick(player);
		boolean knockedOut = HardcoreRevivalCompat.isKnockedOut(player);
		com.summy.reliquary.effect.VengefulSpirit.updateRange(player, knockedOut);
		if (knockedOut) {
			return;
		}
		// 无敌帧窗口（1.6.5）：Fabric 侧在 tick 末尾把窗口钳到"有效窗口 + 10"
		com.summy.reliquary.effect.CombatTuning.clampFabricWindow(player);
		// 真伤"命中后清帧"（1.8.6）：Fabric 侧登记的清除要排在窗口钳位之后
		com.summy.reliquary.effect.CombatTuning.applyFabricClear(player);
		// 受伤节流汇总日志（1.6.3）：每 5 秒一条，便于确认"帧伤"来自哪个伤害类型
		if (player.tickCount % 100 == 0) {
			com.summy.reliquary.effect.CombatTuning.flushLog(player);
		}
		// 防火（1.6.7 恶魔线 / 1.8.5 扩到神性）：保持"不着火"，连同步位一起压掉
		keepNotOnFire(player);
		// 亚巴顿（1.6.8）：恶魔光环每 tick 结算 + 球内黑烟；顺带清理过期的无敌记录
		com.summy.reliquary.effect.Abaddon.tickPlayer(player);
		// 背叛（2.0）：每 tick 扫描 / 强制敌人攻击靶子 / 结束与冷却
		com.summy.reliquary.effect.Betrayal.tickPlayer(player);
		// 誓约：生死逆转倒计时与血债祭坛静默还款
		com.summy.reliquary.effect.CovenantActions.tickPlayer(player);
		// 神性（1.8.2）：清理过期的"死亡拦截后 2 秒无敌"记录
		com.summy.reliquary.effect.Godhead.tickPlayer(player);
		// 献祭（1.8.2）：清理过期的近战增伤记录
		com.summy.reliquary.effect.Sacrifice.tickPlayer(player);
		// 七罪：每 tick 的即时压制（暴食的饥饿上限必须是每 tick 生效，否则吃东西后会闪回 19/20）
		SinEffects.tickPlayerEveryTick(player);
		com.summy.reliquary.effect.VirtuesEffects.tickPlayerEveryTick(player);
		// 七罪：每秒维护一次（触发条件检测 + 持续性效果）
		if (player.tickCount % 20 == 0) {
			com.summy.reliquary.sin.SinEffects.tickPlayer(player);
			// 「有罪之人」的兜底判定：每秒检查是否持有七罪之源
			SinChallenges.tickObtained(player);
			// 「心」/「神」的兜底判定：每秒检查是否持有圣心 / 神性（1.5.6）
			com.summy.reliquary.advancement.ItemObtained.tick(player);
			// 五芒星：兜底补发（老存档） + 累计持有时间（1.5.8）
			com.summy.reliquary.effect.Pentagram.tick(player);
			// 伯列恒之星（1.6.10）：与「三位一体」同条件（真三件套）的每秒兜底
			com.summy.reliquary.advancement.SinChallenges.tickStar(player);
			// 「是否获取过启示」（1.6.10）：持有终末天启 / 神性 → 置位；顺带做老存档一次性迁移
			if (com.summy.reliquary.effect.RevelationTracker.updateObtained(player)) {
				com.summy.reliquary.effect.RevelationTracker.sync(player);
			}
			// 恶魔交易：灵魂沙峡谷驻留 / 离场 / 回归（1.5.9）
			com.summy.reliquary.effect.DemonDeal.tick(player);
			// 恶魔契约（1.6.0）：契约自愈 + 每日邪恶度刷新 + 里程碑兜底
			com.summy.reliquary.effect.DemonPact.tickPlayer(player);
			// 魂心（1.6.9）：补满计时按"秒"走，所以必须放在每秒分支（以前每 tick 递减 → 30 tick ≈ 1.5 秒）
			SoulShield.tickPlayer(player);
			// 复仇之魂（1.6.2）：每秒对半径内的敌人结算一次狱火伤害（范围圈见上面的每 tick 调用）
			com.summy.reliquary.effect.VengefulSpirit.tick(player);
			// 玄秘魔眼（1.6.5）：每秒给"注视到的那一具"施加/刷新恐惧
			com.summy.reliquary.effect.OccultEye.tickPlayer(player);
			// 圣心 / 神性（1.6.7）：每秒清掉身上已有的黑暗与恐惧（拦住"先中招、后戴上"的情况）
			com.summy.reliquary.effect.DivineImmunity.tickPlayer(player);
			// 神性 / 亚巴顿（1.8.2）：每秒清掉身上已有的**原版负面效果**
			com.summy.reliquary.effect.DebuffImmunity.tickPlayer(player);
			// 光环（1.7.1）：获取过启示后，低血时每秒刷新「生命回复」
			com.summy.reliquary.effect.HaloBlessing.tickPlayer(player);
			// 栏位阶段化（1.6.2）：灵台 / 启示之座 / 加护的格数按当前阶段校正
			com.summy.reliquary.effect.SlotSizing.tickPlayer(player);
			// 标记自愈：老存档补发天使 / 放弃一切标记，补做「纯洁无瑕」的转化
			SinChallenges.selfHeal(player);
			com.summy.reliquary.effect.VirtuesEffects.tickPlayer(player);
			// 佩戴伯列恒之星且还没揭示时，每秒把"剩余秒数"同步给客户端（提示里的倒计时）
			if (CurioHelper.wears(player, SummyReliquary.STAR_OF_BETHLEHEM.get())
					&& !RevelationTracker.isRevealed(player)) {
				RevelationTracker.sync(player);
			}
			// 「主世界有个人重生点」只在状态**变化**时补发一次同步（痛悔短祷的风味文本要用）
			boolean overworldRespawn = com.summy.reliquary.effect.PlayerFlags.hasOverworldRespawn(player);
			if (LAST_OVERWORLD_RESPAWN.getOrDefault(player.getUUID(), false) != overworldRespawn) {
				LAST_OVERWORLD_RESPAWN.put(player.getUUID(), overworldRespawn);
				RevelationTracker.sync(player);
			}
		}
	}

	/**
	 * 受伤尝试（在原版 {@code invulnerableTime = 20} 与 {@code markHurt()} **之前**）：
	 * 既用于受伤节流的汇总日志，也承担"完全拦截"的**提前取消**（1.8.5）。
	 *
	 * <p>为什么必须提前到这一层：原版 {@code LivingEntity#hurt} 在触发 {@code LivingIncomingDamageEvent} 之前
	 * 就已经写好了 {@code invulnerableTime = 20} 并调用 {@code markHurt()}。只在 Hurt 层取消的话，
	 * 伤害虽然不落地，但 ① 客户端仍会因为速度同步**抖一下**；② 这一击**白吃一次原版无敌帧**，
	 * 会把紧接其后的真伤害一起挡掉（"戴神性站火里被打反而不掉血"这种假象）。
	 * 在 Attack 层取消则整个 {@code hurt()} 直接返回，两者都不会发生。
	 *
	 * <p>注意 {@link #blocksDamageEntirely} 覆盖不到「死亡拦截的首次触发」—— 那一次走的是
	 * {@code DamagePools.prepare} → {@code tryNullify}，位于 {@code markHurt()} 之后，
	 * 所以只剩客户端视觉抖动、不占用无敌帧（{@code DamagePools.cancelHit} 已把
	 * {@code invulnerableTime} 清 0）；Attack 层前移已于 2026-10-20 决定不做
	 * （估算误判风险大于收益）。
	 */
	@SubscribeEvent
	public static void onLivingAttack(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide()) {
			return;
		}
		com.summy.reliquary.effect.CombatTuning.recordAttempt(event);
		if (event.getEntity() instanceof ServerPlayer player
				&& blocksDamageEntirely(player, event.getSource())) {
			event.setCanceled(true);
		}
	}

	/**
	 * 投射物命中（{@code ProjectileImpactEvent}：原版 {@code AbstractArrow.onHit} 内就会触发，**早于伤害结算**）。
	 *
	 * <p>1.8.6：把「这支投射物碰过谁」记给圣心的箭矢追踪 —— 追踪据此把已经打过（含"碰过但打不动"）的目标
	 * 排除在候选之外，避免箭被拽回同一个目标身边打转。
	 */
	@SubscribeEvent
	public static void onProjectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
		if (event.getProjectile().level().isClientSide()) {
			return;
		}
		if (event.getRayTraceResult().getType() != net.minecraft.world.phys.HitResult.Type.MISS
				&& com.summy.reliquary.effect.DivineIntervention.blockProjectileImpact(
						event.getProjectile(), event.getRayTraceResult().getLocation())) {
			event.setCanceled(true);
			return;
		}
		if (!(event.getProjectile() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow)) {
			return;
		}
		if (!(event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit)) {
			return;
		}
		Entity collided = hit.getEntity();
		// 碰撞事件给出龙部件，追踪候选使用父龙的 UUID。
		Entity target = collided instanceof EnderDragonPart part ? part.getParent() : collided;
		if (!(target instanceof LivingEntity) || target == arrow.getOwner()) {
			return;
		}
		com.summy.reliquary.effect.SacredHeart.recordHit(arrow, target);
	}

	/** 1.8.8：发射瞬间玩家蹲下 → 该投射物永久不参与圣心追踪 */
	public static final String NO_HOMING_TAG = "summy_reliquary_no_homing";

	/** 生物载入时校准纯视觉状态，清理服务端重启后残留的誓约图标。 */
	@SubscribeEvent
	public static void onLivingJoinLevel(EntityJoinLevelEvent event) {
		if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living) {
			com.summy.reliquary.effect.SacredVerdict.reconcileMarker(living);
			com.summy.reliquary.effect.HexSeal.reconcileMarker(living);
		}
	}

	/**
	 * 投射物加入世界：在发射瞬间按玩家是否蹲下打标记。
	 *
	 * <p>只看发射瞬间；之后玩家蹲下 / 站起都不改变这支投射物的追踪状态。
	 */
	@SubscribeEvent
	public static void onProjectileJoin(EntityJoinLevelEvent event) {
		if (event.getLevel().isClientSide()) {
			return;
		}
		com.summy.reliquary.effect.DivineIntervention.onProjectileJoin(event);
		if (!(event.getEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow)) {
			return;
		}
		if (!(arrow.getOwner() instanceof Player player)) {
			return;
		}
		if (player.isShiftKeyDown()) {
			arrow.getPersistentData().putBoolean(NO_HOMING_TAG, true);
		}
		com.summy.reliquary.effect.SacredVerdict.onProjectileJoin(event);
	}

	/** 投射物离开世界：立即从神圣干预索引删除。 */
	@SubscribeEvent
	public static void onProjectileLeave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
		if (!event.getLevel().isClientSide()) {
			com.summy.reliquary.effect.DivineIntervention.onProjectileLeave(event);
		}
	}

	/** 神圣干预屏障拦截爆炸射线：盾后的方块与实体从受影响列表中移除。 */
	@SubscribeEvent
	public static void onExplosionDetonate(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
		if (!event.getLevel().isClientSide()) {
			com.summy.reliquary.effect.DivineIntervention.onExplosionDetonate(event);
		}
	}

	/**
	 * 这次伤害是否会被本模组**完全拦下**（不落地、也不该产生任何受伤反馈）。
	 *
	 * <p>只收"玩家处在无敌 / 免疫状态"这类判定。**不含**「武器门槛归零」——那种语义是"这次攻击无效"，
	 * 提前取消会连击退与音效一起吞掉，必须留在 {@code LivingIncomingDamageEvent} 里。
	 *
	 * <p>设为 public 是为了让自检直接断言真值表。
	 */
	public static boolean blocksDamageEntirely(ServerPlayer player,
			net.minecraft.world.damagesource.DamageSource source) {
		if (player == null || source == null) {
			return false;
		}
		if (HardcoreRevivalCompat.bypassesReliquary(player, source)) {
			return false;
		}
		boolean shieldSuppressed = com.summy.reliquary.effect.LifeDeath.shieldSuppressed(player);
		return com.summy.reliquary.effect.Godhead.isEnvironmentImmune(player, source)
				|| com.summy.reliquary.effect.Godhead.isGuarded(player)
				|| com.summy.reliquary.effect.Abaddon.isGuarded(player)
				|| com.summy.reliquary.effect.DeathImmunity.isGuarded(player)
				|| com.summy.reliquary.effect.LifeDeath.isGuarded(player, source)
				|| (!shieldSuppressed && (com.summy.reliquary.effect.HolyMantle.isGuarded(player)
						|| com.summy.reliquary.effect.SoulShield.isGuarded(player)
						|| com.summy.reliquary.effect.DemonPact.isGuarded(player)))
				|| com.summy.reliquary.effect.ShadowDash.isInvulnerable(player)
				// 恶魔线完全防火（1.6.7）：按住 #is_fire 标签全集拦截，同属"完全拦截"
				|| (isDemonFireImmune(player)
						&& source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))
				// 本模组授予飞行时免摔（1.6.8）：同理
				|| (com.summy.reliquary.effect.AttributeManager.hasGrantedFlight(player)
						&& source.is(net.minecraft.tags.DamageTypeTags.IS_FALL));
	}

	/** 生物死亡：七罪的击杀计数与暴食的击杀回复；玩家自己死亡时结算贪婪的死亡惩罚 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingDeath(LivingDeathEvent event) {
		if (event.getEntity().level().isClientSide()) {
			return;
		}
		Entity source = event.getSource().getEntity();
		if (source instanceof ServerPlayer killer && killer != event.getEntity()) {
			com.summy.reliquary.sin.SinEffects.onKill(killer, event.getEntity());
			com.summy.reliquary.effect.LifeDeath.onKill(killer, event.getEntity());
			com.summy.reliquary.effect.BloodDebtAltar.onKill(killer, event.getEntity());
			// 末影龙：两条挑战成就（与「解放末地」同口径 —— 击杀者是该玩家）
			if (event.getEntity() instanceof EnderDragon) {
				SinChallenges.onDragonSlainBy(killer);
			}
		}
		if (event.getEntity() instanceof ServerPlayer victim) {
			com.summy.reliquary.effect.LifeDeath.onPlayerDeath(victim);
			com.summy.reliquary.effect.BloodDebtAltar.onDeathOrUnequip(victim);
			com.summy.reliquary.sin.SinEffects.onPlayerDeath(victim);
			// 1.8.2：记录死亡地点，供神性「回溯」（X）使用
			com.summy.reliquary.effect.PlayerFlags.setLastDeath(victim,
					victim.level().dimension().location().toString(),
					victim.getX(), victim.getY(), victim.getZ());
			// 1.8.2：献祭的近战增伤不跨死亡保留
			com.summy.reliquary.effect.Sacrifice.forget(victim);
		}
		com.summy.reliquary.effect.SacredVerdict.onDeath(event.getEntity());
		com.summy.reliquary.effect.HexSeal.onDeath(event.getEntity());
		// 恶魔契约（1.6.0）：献祭完成判定 + 邪恶度积攒
		com.summy.reliquary.effect.DemonPact.onDeath(event.getEntity(), event.getSource().getEntity());
	}

	/** 丢弃物品：慷慨叠层（七德） */
	@SubscribeEvent
	public static void onItemToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
		if (event.getPlayer() instanceof ServerPlayer player) {
			com.summy.reliquary.effect.VirtuesEffects.onItemToss(player);
		}
		// 1.7.3：创世纪的掉落实体加"防丢失"保护（不烧不炸不自然消失）。
		// 主动丢弃本身仍然算"玩家自己的选择" —— 死亡时不会补发（见 onPlayerClone）。
		protectKeyDrop(event.getEntity());
	}

	/**
	 * 1.7.3：全模组"创世纪掉落物"的防丢失保护。
	 *
	 * <p>任何途径产生的创世纪掉落物（丢弃 / 死亡掉落前的瞬间 / 指令 / 背包满掉脚下）都会经过这里 ——
	 * 设成 {@code invulnerable}（免疫仙人掌、爆炸等会毁掉掉落物的伤害）并把 {@code lifespan} 拉满
	 * （原版 5 分钟会 despawn）。掉进虚空仍会被移除，那是"主动丢弃"，按需求不补发。
	 */
	@SubscribeEvent
	public static void onEntityJoinLevel(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
		if (event.getLevel().isClientSide()) {
			return;
		}
		protectKeyDrop(event.getEntity());
	}

	/** 是创世纪 / 四把仪式武器的掉落物就加保护；其它实体原样返回 */
	private static void protectKeyDrop(Entity entity) {
		if (entity instanceof net.minecraft.world.entity.item.ItemEntity item
				&& (item.getItem().is(SummyReliquary.GENESIS.get())
						|| item.getItem().is(SummyReliquary.SACRIFICIAL_DAGGER.get())
						|| item.getItem().is(SummyReliquary.DARK_ARTS.get())
						// 1.7.9：两把天使线长矛同样"不烧不炸不自然消失"
						|| item.getItem().is(SummyReliquary.HOLY_SPEAR.get())
						|| item.getItem().is(SummyReliquary.SERAPH_SPEAR.get()))) {
			com.summy.reliquary.item.GenesisItem.protectDrop(item);
		}
	}

	/**
	 * 1.7.3：创世纪"死亡不掉落" —— 死亡时**不产生**创世纪掉落物（避免和复活补发重复）。
	 *
	 * <p>复活补发在 {@link #onPlayerClone}：只要"原玩家身上有、新玩家身上没有"就补一个；
	 * 因此主动丢弃（丢出 / 丢入虚空）之后再死不会补发 —— 那时原玩家身上本来就没有。
	 * 非玩家目标则在此阶段结算心之碎片与碎心，确保实体战利品表已经建立捆绑包事务。
	 */
	@SubscribeEvent
	public static void onLivingDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
		if (event.getEntity().level().isClientSide() || event.isCanceled()) {
			return;
		}
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			// 稀有材料晚于实体战利品表结算，才能读取慈善捆绑包本 tick 的成功事务。
			com.summy.reliquary.effect.HeartShardDrop.onDeath(
					event.getEntity(), event.getSource().getEntity());
			com.summy.reliquary.effect.BrokenHeartDrop.onDeath(
					event.getEntity(), event.getSource().getEntity());
			return;
		}
		// 1.7.6 / 1.7.9：创世纪与四把仪式武器都是"死亡不掉落"（复活时补发，见 onPlayerClone）
		event.getDrops().removeIf(drop -> drop.getItem().is(SummyReliquary.GENESIS.get())
				|| drop.getItem().is(SummyReliquary.SACRIFICIAL_DAGGER.get())
				|| drop.getItem().is(SummyReliquary.DARK_ARTS.get())
				|| drop.getItem().is(SummyReliquary.HOLY_SPEAR.get())
				|| drop.getItem().is(SummyReliquary.SERAPH_SPEAR.get()));
	}

	/** 进度达成：纯洁之人 → 天使标记；无罪之人 → 放弃一切；解放末地 → 判定两条末影龙挑战 */
	@SubscribeEvent
	public static void onAdvancementEarned(net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SinChallenges.onAdvancementEarned(player, event.getAdvancement());
		}
	}

	/** 玩家显示名（聊天栏、死亡提示等）：恶魔标记 = 深红（优先），否则天使标记 = 金色 */
	@SubscribeEvent
	public static void onNameFormat(PlayerEvent.NameFormat event) {
		if (com.summy.reliquary.effect.PlayerFlags.isDemon(event.getEntity())) {
			event.setDisplayname(net.minecraft.network.chat.Component
					.literal(event.getUsername().getString())
					.withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(
							net.minecraft.network.chat.TextColor.fromRgb(
									com.summy.reliquary.effect.DemonDeal.CHAT_RED))));
			return;
		}
		if (PlayerFlags.hasAngel(event.getEntity())) {
			event.setDisplayname(net.minecraft.network.chat.Component
					.literal(event.getUsername().getString())
					.withStyle(net.minecraft.ChatFormatting.GOLD));
		}
	}

	/** Tab 列表里的名字：恶魔 = 深红（优先），否则天使 = 金色 */
	@SubscribeEvent
	public static void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
		if (com.summy.reliquary.effect.PlayerFlags.isDemon(event.getEntity())) {
			net.minecraft.network.chat.Component base = event.getDisplayName() != null
					? event.getDisplayName()
					: event.getEntity().getName();
			event.setDisplayName(net.minecraft.network.chat.Component
					.literal(base.getString())
					.withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(
							net.minecraft.network.chat.TextColor.fromRgb(
									com.summy.reliquary.effect.DemonDeal.CHAT_RED))));
			return;
		}
		if (PlayerFlags.hasAngel(event.getEntity())) {
			// TabListNameFormat 没有 getUsername()：优先用事件自带的显示名，没有就用实体名
			net.minecraft.network.chat.Component base = event.getDisplayName() != null
					? event.getDisplayName()
					: event.getEntity().getName();
			event.setDisplayName(net.minecraft.network.chat.Component
					.literal(base.getString())
					.withStyle(net.minecraft.ChatFormatting.GOLD));
		}
	}

	/** 上床睡觉：怠惰的「早睡」计数 */
	@SubscribeEvent
	public static void onSleepInBed(CanPlayerSleepEvent event) {
		if (event.getProblem() == null) {
			ServerPlayer player = event.getEntity();
			com.summy.reliquary.sin.SinEffects.onSleep(player);
		}
	}

	/** 动物繁殖成功：色欲的繁殖计数 */
	@SubscribeEvent
	public static void onBabySpawn(BabyEntitySpawnEvent event) {
		if (event.getCausedByPlayer() instanceof ServerPlayer player) {
			com.summy.reliquary.sin.SinEffects.onBred(player);
		}
	}

	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onRicePlayerTick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player) RiceHungerLock.afterPlayerTick(player);
	}

	@SubscribeEvent
	public static void onRiceUseStart(LivingEntityUseItemEvent.Start event) {
		if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player
				&& RiceHungerLock.blocksUse(event.getItem()) && RiceHungerLock.active(player)) {
			event.setCanceled(true);
		}
	}

	/** 吃完 / 喝完一件物品：暴食的高饱和度进食计数 */
	@SubscribeEvent
	public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			com.summy.reliquary.sin.SinEffects.onItemConsumed(player, event.getItem());
		}
	}

	/** 玩家退出时清掉邦邦女仆状态，避免重新进来还是开启状态 */
	@SubscribeEvent
	public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			com.summy.reliquary.effect.ShadowDash.forget(player);
			com.summy.reliquary.effect.SacredVerdict.cancelCast(player);
			// 1.5.8 诊断：离场瞬间的栏位快照 —— 配合登录 / 保存三条日志，用来定位"重登丢饰品"
			logSlotSnapshot(player, "离场");
			MaidModeManager.forget(player);
			SoulShield.forget(player);
			com.summy.reliquary.effect.DemonPact.forget(player);
			com.summy.reliquary.effect.Habit.forget(player);
			com.summy.reliquary.effect.Betrayal.forget(player);
			com.summy.reliquary.effect.LifeDeath.forget(player);
			com.summy.reliquary.effect.DivineIntervention.forget(player);
			com.summy.reliquary.effect.BloodDebtAltar.forget(player);
			com.summy.reliquary.effect.CombatTuning.forget(player);
			com.summy.reliquary.effect.CombatTuning.onLoggedOut(player);
			// 1.6.4：还原可能残留的"临时并入吸收值"，并清掉挂起记录
			com.summy.reliquary.effect.DamagePools.forget(player);
			com.summy.reliquary.effect.Abaddon.forget(player);
			com.summy.reliquary.effect.Godhead.forget(player);
			com.summy.reliquary.effect.Sacrifice.forget(player);
			com.summy.reliquary.effect.DemonPact.onLoggedOut(player);
			RevelationAscension.forget(player);
			RevelationBeam.forget(player);
			AttributeManager.forget(player);
			SinEffects.forget(player);
			DeathImmunity.forget(player);
			com.summy.reliquary.effect.VirtuesEffects.forget(player);
			// 痛悔短祷的失败提示节流表
			com.summy.reliquary.item.ActOfContritionItem.forget(player);
			// 救恩：清掉该玩家的锁定进度与还在重画的粒子束
			com.summy.reliquary.effect.SalvationDomain.forget(player);
			com.summy.reliquary.effect.HolyMantle.forget(player);
			// 1.5.9：清掉"数据就绪"登记、恶魔交易的驻留状态与延迟台词队列
				com.summy.reliquary.effect.PlayerFlags.forgetDataReady(player);
				com.summy.reliquary.effect.DemonDeal.forget(player);
				LAST_OVERWORLD_RESPAWN.remove(player.getUUID());
				LAST_MAIN_HAND.remove(player.getUUID());
			// 名单里去掉他，并把新名单广播给剩下的人
			com.summy.reliquary.effect.AngelRoster.refresh(player.getServer());
			com.summy.reliquary.effect.DemonRoster.refresh(player.getServer());
		}
	}

	/** 登录时把七罪状态与启示坐标同步给客户端（提示文本要用） */
	@SubscribeEvent
	public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			// 1.5.8 诊断：**最开始**先打一条快照 —— 这样能被用来判断
			// "饰品位在登录前就已经是空的（写盘/读档丢）" 还是 "登录后的自愈/反序列化把它卸了"。
			logSlotSnapshot(player, "登录早期");
			// 首次进入世界：发放七罪之源与光环（只发一次；是否自动佩戴七罪之源按配置）
			StarterKit.grantIfFirst(player);
			HardcoreRevivalState.onLogin(player);
			com.summy.reliquary.effect.BloodDebtAltar.sync(player);
			com.summy.reliquary.effect.LifeDeath.syncDisplayState(player);
			RevelationTracker.sync(player);
			AttributeManager.apply(player);
			SoulShield.onJoin(player);
			// 1.6.9：黑心补满口径与魂心对齐（戴撒旦圣经且池子空了就补满）
			com.summy.reliquary.effect.DemonPact.onJoin(player);
			// 每次登录重新开放吸血与受伤窗口的低噪声诊断。
			com.summy.reliquary.effect.DemonPact.onLoggedIn(player);
			com.summy.reliquary.effect.CombatTuning.onLoggedIn(player);
			// 老存档自愈：过期存档里可能已有纯洁之人 / 无罪之人，但没有对应的标记
			SinChallenges.selfHeal(player);
			com.summy.reliquary.effect.VirtuesEffects.tickPlayer(player);
			// 自愈 / 首次发放可能刚给了天使标记：重算并广播天使名单
			com.summy.reliquary.effect.AngelRoster.refresh(player.getServer());
			com.summy.reliquary.effect.DemonRoster.refresh(player.getServer());
			// 1.5.7：登录快照 —— 出现"重登后饰品位空了"时，一眼能看出是登录前就被卸还是别的原因
			logSlotSnapshot(player, "登录");
		}
	}

	/**
	 * 通用栏位快照（1.5.8）：6 个本模组栏位的内容 + 背包里的本模组物品 + 天使标记。
	 *
	 * <p>在**登录早期 / 登录 / 离场 / 保存**四个时点各打一条，用来定位"重登后天使门槛饰品掉回背包"：
	 * 只要对比"离场还戴着"和"下次登录早期已经空了"，就能判断是写盘 / 读档丢的，
	 * 还是读档之后被 Curios 的反序列化 / 重算卸掉的。
	 */
	public static void logSlotSnapshot(ServerPlayer player, String tag) {
		StringBuilder slots = new StringBuilder();
		top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
			for (String identifier : new String[]{com.summy.reliquary.slot.ReliquarySlots.HALO,
					com.summy.reliquary.slot.ReliquarySlots.STOMACH,
					com.summy.reliquary.slot.ReliquarySlots.SOUL_SEAL,
					com.summy.reliquary.slot.ReliquarySlots.SPIRIT_ALTAR,
					com.summy.reliquary.slot.ReliquarySlots.REVELATION,
					com.summy.reliquary.slot.ReliquarySlots.BLESSING,
					com.summy.reliquary.slot.ReliquarySlots.CHARM,
					com.summy.reliquary.slot.ReliquarySlots.DEMON_PACT,
					com.summy.reliquary.slot.ReliquarySlots.BACK,
					com.summy.reliquary.slot.ReliquarySlots.COVENANT}) {
				var stacksHandler = handler.getCurios().get(identifier);
				if (stacksHandler == null) {
					continue;
				}
				for (int index = 0; index < stacksHandler.getSlots(); index++) {
					net.minecraft.world.item.ItemStack stack =
							stacksHandler.getStacks().getStackInSlot(index);
					if (!stack.isEmpty()) {
						slots.append(identifier).append('#').append(index).append('=')
								.append(net.minecraft.core.registries.BuiltInRegistries.ITEM
										.getKey(stack.getItem()).getPath())
								.append(' ');
					}
				}
			}
		});
		StringBuilder carried = new StringBuilder();
		for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
			net.minecraft.world.item.ItemStack stack = player.getInventory().getItem(index);
			if (stack.isEmpty()) {
				continue;
			}
			net.minecraft.resources.ResourceLocation id =
					net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (!SummyReliquary.NAMESPACE.equals(id.getNamespace())) {
				continue;
			}
			carried.append(id.getPath()).append('x').append(stack.getCount()).append(' ');
		}
		SummyReliquary.LOGGER.info("[Summy Reliquary] {}快照：天使标记={}、栏位内容={}、背包内本模组物品={}",
				tag,
				com.summy.reliquary.effect.PlayerFlags.hasAngel(player),
				slots.length() == 0 ? "（空）" : slots.toString().trim(),
				carried.length() == 0 ? "（无）" : carried.toString().trim());
	}

	/** 写盘时打一条快照（1.5.8）：用来区分"离场就丢"还是"写盘/读档丢" */
	@SubscribeEvent
	public static void onPlayerSaveToFile(PlayerEvent.SaveToFile event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			logSlotSnapshot(player, "保存");
		}
	}

	@SubscribeEvent
	public static void onShadowTargetLeave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
		if (event.getEntity() instanceof LivingEntity target) {
			DemonShadow.removeTarget(target);
		}
	}

	/** 换维度后重新同步客户端显示 */
	@SubscribeEvent
	public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			com.summy.reliquary.effect.SacredVerdict.cancelCast(player);
			com.summy.reliquary.effect.ShadowDash.endForDimensionChange(player);
			DemonShadow.refresh(player);
			com.summy.reliquary.effect.LifeDeath.syncDisplayState(player);
			com.summy.reliquary.effect.BloodDebtAltar.sync(player);
			RevelationTracker.sync(player);
			SoulShield.onJoin(player);
			com.summy.reliquary.effect.DemonPact.onJoin(player);
			com.summy.reliquary.effect.Betrayal.endFor(player);
		}
	}

	/** 饰品装卸后立刻重算属性（血条/攻速/生命上限都不再等 1 秒） */
	@SubscribeEvent
	public static void onCurioChange(CurioChangeEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			AttributeManager.apply(player);
			com.summy.reliquary.effect.BloodDebtAltar.sync(player);
		}
	}

	/** 合成产物被取走：检查「赎罪」配方的开放条件 */
	@SubscribeEvent
	public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
		RedemptionRecipeGate.onCrafted(event);
		// 天使线配方（三件套 / 圣光 / 斗篷 / 神性 / 救恩 / 圣心）与仪式法袍的门禁：
		// 判据不满足时收走产物并按该配方材料原样退回
		com.summy.reliquary.effect.SpiritAltarRecipeGate.onCrafted(event);
		// 邪恶度门禁（1.6.0）：未解锁时收走产物、退回材料
		com.summy.reliquary.effect.EvilRecipeGate.onCrafted(event);
	}

	/** 死亡/切换维度后把本模组的存档数据带到新实体上 */
	@SubscribeEvent
	public static void onPlayerClone(PlayerEvent.Clone event) {
		RiceHungerLock.copyEquipLock(event.getOriginal(), event.getEntity());
		// 1.8.5：先把旧实体的伤害池挂起记录对账并清掉。这张表以 **UUID** 为键，而 UUID 死亡前后不变 ——
		// 留着它会让新实体拿"旧实体命中前的吸收基线"去还原，表现为复活后魂心 / 护盾数值异常叠加。
		// 必须放在复制持久化数据**之前**：对账会把多扣的池子点数退回旧实体的 NBT，那正是要带给新实体的。
		if (event.getOriginal() instanceof ServerPlayer oldPlayer) {
			if (event.isWasDeath()) {
				com.summy.reliquary.effect.ShadowDash.forget(oldPlayer);
			}
			com.summy.reliquary.effect.DamagePools.forget(oldPlayer);
			com.summy.reliquary.effect.DemonPact.forget(oldPlayer);
			com.summy.reliquary.effect.Habit.forget(oldPlayer);
			com.summy.reliquary.effect.Betrayal.forget(oldPlayer);
			com.summy.reliquary.effect.LifeDeath.forget(oldPlayer);
			com.summy.reliquary.effect.BloodDebtAltar.forget(oldPlayer);
		}
		CompoundTag oldData = event.getOriginal().getPersistentData();
		if (oldData.contains(SinManager.ROOT, CompoundTag.TAG_COMPOUND)) {
			event.getEntity().getPersistentData().put(SinManager.ROOT,
					oldData.getCompound(SinManager.ROOT).copy());
		}
		if (event.getEntity() instanceof ServerPlayer player) {
			// 复活 / 换维度后按当前装备状态重建黄血
			SoulShield.onJoin(player);
			com.summy.reliquary.effect.DemonPact.onJoin(player);
			com.summy.reliquary.effect.BloodDebtAltar.sync(player);
			// 1.7.3：创世纪"死亡不掉落" —— 只按"原玩家身上有没有"判定补发
			// （主动丢弃后原玩家身上本来就没有 → 不补发；掉入虚空同理）
			if (event.isWasDeath()) {
				com.summy.reliquary.effect.TimedMarkerState.clear(player);
				com.summy.reliquary.effect.HellfireState.clear(player);
				com.summy.reliquary.item.GenesisItem.restoreOnDeath(player,
						com.summy.reliquary.item.GenesisItem.holdsGenesis(event.getOriginal()));
				// 1.7.6：两把仪式匕首同样"死亡不掉落"
					com.summy.reliquary.item.RitualDaggerItem.restoreOnDeath(player,
							com.summy.reliquary.effect.DaggerRecovery.holds(event.getOriginal(),
									SummyReliquary.SACRIFICIAL_DAGGER.get()),
							com.summy.reliquary.effect.DaggerRecovery.holds(event.getOriginal(),
									SummyReliquary.DARK_ARTS.get()));
					// 1.7.9：两把天使线长矛同样"死亡不掉落"
					com.summy.reliquary.effect.SpearRecovery.restoreOnDeath(player,
							com.summy.reliquary.effect.SpearRecovery.holds(event.getOriginal(),
									SummyReliquary.HOLY_SPEAR.get()),
							com.summy.reliquary.effect.SpearRecovery.holds(event.getOriginal(),
									SummyReliquary.SERAPH_SPEAR.get()));
				}
			// 死形态内实际死亡：持久标记已经随 NBT 复制，冷却从重生这一刻完整起算。
			if (event.isWasDeath()) {
				HardcoreRevivalState.onRespawn(player);
				com.summy.reliquary.effect.LifeDeath.onRespawn(player);
			}
		}
	}

	/** 战斗结算：套装加成、投射物免疫、伯列恒之星加伤 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST, receiveCanceled = true)
	public static void onLivingHurtTraceSacredVerdict(LivingIncomingDamageEvent event) {
		com.summy.reliquary.effect.TrueDamageLimits.captureHurtStart(event);
		if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
			com.summy.reliquary.effect.SacredVerdictTrace.onHurt(event);
		}
	}

	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
	public static void onLivingDamageTraceSacredVerdict(
			net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
		com.summy.reliquary.effect.TrueDamageLimits.captureDamageStart(event);
		if (!event.getEntity().level().isClientSide()) {
			com.summy.reliquary.effect.SacredVerdictTrace.onDamage(event);
		}
	}

	/** 在所有受击取消与改伤逻辑之后写入内部标记，保证致死事件能读取。 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingHurtApplyMarkers(LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide() || event.isCanceled()
				|| event.getAmount() <= 0.0F) {
			return;
		}
		if (com.summy.reliquary.effect.TimedMarkerState.isRevelationDamage(event.getSource())) {
			com.summy.reliquary.effect.TimedMarkerState.markRevelation(event.getEntity());
		}
		if (com.summy.reliquary.effect.TimedMarkerState.isDemonicDamage(event.getSource())) {
			com.summy.reliquary.effect.TimedMarkerState.markDemonicBrand(event.getEntity());
		}
	}

	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onShadowTargetChange(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
		if (event.getEntity() instanceof net.minecraft.world.entity.Mob && DemonShadow.hidden(event.getNewAboutToBeSetTarget())) {
			event.setCanceled(true);
		}
	}

	/** 实体服务端 tick 更新狱火与暗影仇恨。 */
	@SubscribeEvent
	public static void onLivingTickHellfire(
			EntityTickEvent.Post event) {
		if (event.getEntity() instanceof LivingEntity living && !living.level().isClientSide()) {
			com.summy.reliquary.effect.HellfireState.tick(living);
			if (living instanceof net.minecraft.world.entity.Mob mob) {
				DemonShadow.clearAggro(mob);
			}
		}
	}

	@SubscribeEvent
	public static void onLivingHurt(LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide()
				|| HardcoreRevivalCompat.bypassesReliquary(event.getEntity(), event.getSource())) {
			return;
		}
		// 1.7.9：四把仪式武器的门槛 —— 未达标时"完全禁用所有能力"，左键近战伤害整体归零。
		// 判据只看**主手**：其余武器 / 空手 / 别人的攻击一律不受影响。
		if (event.getSource().getEntity() instanceof ServerPlayer gateAttacker
				&& gateAttacker != event.getEntity()
				&& !com.summy.reliquary.effect.WeaponGates.mainHandAttackAllowed(gateAttacker)) {
			event.setAmount(0.0F);
			event.setCanceled(true);
			return;
		}
		// 遁入暗影（1.7.5）：技能期间无敌 —— 从按下右键开始、到全部斩击完成结束，整击取消
		if (event.getEntity() instanceof ServerPlayer dashPlayer
				&& com.summy.reliquary.effect.ShadowDash.isInvulnerable(dashPlayer)) {
			event.setAmount(0.0F);
			event.setCanceled(true);
			return;
		}
		// 恶魔线补强（1.6.7）：当前持恶魔标记的玩家完全免疫火焰类伤害（火焰 / 着火 / 岩浆 / 岩浆块地板）
		if (event.getEntity() instanceof ServerPlayer demonPlayer
				&& isDemonFireImmune(demonPlayer)
				&& event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
			event.setAmount(0.0F);
			event.setCanceled(true);
			return;
		}
		// 飞行免摔（1.6.8）：处于**本模组授予的飞行**（幽魂 / 魔眼 / 终末天启 / 亚巴顿 / 神性）时免疫摔落伤害
		if (event.getEntity() instanceof ServerPlayer flyer
				&& AttributeManager.hasGrantedFlight(flyer)
				&& event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
			event.setAmount(0.0F);
			event.setCanceled(true);
			return;
		}
		// 亚巴顿复活后的 8 秒无敌：取消一切来源的伤害
		com.summy.reliquary.effect.Abaddon.onHurt(event);
		if (event.isCanceled()) {
			return;
		}
		// 神性死亡拦截后的 2 秒无敌：同样取消一切来源的伤害（1.8.2）
		com.summy.reliquary.effect.Godhead.onHurt(event);
		if (event.isCanceled()) {
			return;
		}
		// 免死后的 2 秒无敌：直接取消这次伤害
		DeathImmunity.onHurt(event);
		if (event.isCanceled()) {
			return;
		}
		// 生死逆转转形态后的 2 秒无敌
		com.summy.reliquary.effect.LifeDeath.onHurt(event);
		if (event.isCanceled()) {
			return;
		}
		// 神圣斗篷：无敌期内取消伤害；否则佩戴者受击后开启无敌窗口（1.5.4）
		if (!(event.getEntity() instanceof ServerPlayer shieldPlayer
				&& com.summy.reliquary.effect.LifeDeath.shieldSuppressed(shieldPlayer))) {
			com.summy.reliquary.effect.HolyMantle.onHurt(event);
			if (event.isCanceled()) {
				return;
			}
		}
		// 魂心完全破碎后的无敌：同样取消一切来源的伤害（1.6.2）
		if (!(event.getEntity() instanceof ServerPlayer shieldPlayer
				&& com.summy.reliquary.effect.LifeDeath.shieldSuppressed(shieldPlayer))) {
			SoulShield.onHurt(event);
			if (event.isCanceled()) {
				return;
			}
		}
		// 黑心完全破碎后的 0.5 秒短无敌：只挡之后到来的伤害，不挽回打空这一击。
		if (!(event.getEntity() instanceof ServerPlayer shieldPlayer
				&& com.summy.reliquary.effect.LifeDeath.shieldSuppressed(shieldPlayer))) {
			com.summy.reliquary.effect.DemonPact.onHurt(event);
			if (event.isCanceled()) {
				return;
			}
		}
		// 神性：清单里的原版环境伤害全部免疫（虚空不在清单内，不免疫）
		if (event.getEntity() instanceof ServerPlayer protectedPlayer
				&& com.summy.reliquary.effect.Godhead.isEnvironmentImmune(protectedPlayer, event.getSource())) {
			event.setAmount(0.0F);
			event.setCanceled(true);
			return;
		}
		// 受伤无敌帧（1.6.3）：沿用原版逻辑，只把窗口长度改写成"有效窗口 + 10"
		com.summy.reliquary.effect.CombatTuning.applyWindow(event);
		boolean shadowFinisher = ShadowStrikes.finisher(event.getEntity(), event.getSource());
		SpiritAltarSet.applyIncoming(event);
		float beforeOutgoing = event.getAmount();
		if (!shadowFinisher) {
			event.setAmount(SpiritAltarSet.modifyOutgoing(event.getEntity(), event.getSource(), beforeOutgoing));
		}

		// 七罪：攻击者是本模组玩家时的增伤与暴怒自伤
		boolean fixedDamageWithoutBonus = com.summy.reliquary.effect.HolyLightEffect
				.isFixedDamageWithoutBonus(event.getSource());
		boolean exactDamageBonuses = !fixedDamageWithoutBonus
				&& com.summy.reliquary.effect.HolyLightEffect.isExactDamage(event.getSource())
				&& ReliquaryConfig.exactDamageGetsMultiplier();
		boolean regularDamageBonuses = !fixedDamageWithoutBonus
				&& !com.summy.reliquary.effect.HolyLightEffect.isDivine(event.getSource())
				&& !com.summy.reliquary.effect.HolyLightEffect.isExactDamage(event.getSource());
		if (!shadowFinisher && event.getSource().getEntity() instanceof ServerPlayer attacker
				&& attacker != event.getEntity() && !event.isCanceled()) {
			if (regularDamageBonuses) {
				event.setAmount(modifyOrdinaryOutgoing(attacker, event.getEntity(), event.getSource(), event.getAmount(), true));
			} else if (exactDamageBonuses) {
				float sinDamage = SinEffects.modifyOutgoingAllDamage(attacker, event.getEntity(), event.getAmount());
				float virtueDamage = com.summy.reliquary.effect.VirtuesEffects.modifyOutgoingAllDamage(
						attacker, event.getEntity(), sinDamage);
				event.setAmount(com.summy.reliquary.compat.EnchantmentReforgedCompat.applyDeathsBlessingToFixedDamage(
						virtueDamage * finalDamageMultiplier(attacker, event.getSource(), false), attacker, event.getSource(), true));
			}
		}
		ShadowStrikes.recordOutgoing(event.getEntity(), event.getSource(), beforeOutgoing, event.getAmount());

		// 恶魔契约：普通伤害按“SR 全部出伤倍率之后、目标承伤修正之前”的事件金额吸血。
		if (!event.isCanceled() && regularDamageBonuses
				&& event.getSource().getEntity() instanceof ServerPlayer pactAttacker
				&& pactAttacker != event.getEntity()
				&& com.summy.reliquary.effect.DemonPact.lifestealActive(pactAttacker)) {
			com.summy.reliquary.effect.DemonPact.applyLifesteal(
					pactAttacker, event.getEntity(), event.getAmount());
		}
		// 七罪：受害者是本模组玩家时的受伤增加与色欲受击脱甲
		// 1.8.2：献祭的自伤不触发傲慢放大与色欲脱甲
		if (event.getEntity() instanceof ServerPlayer victim && !event.isCanceled()
				&& !com.summy.reliquary.effect.Sacrifice.isSelfDamage(event.getSource())) {
			event.setAmount(SinEffects.modifyIncomingDamage(victim, event.getAmount()));
		}

		// 深渊领主（1.6.7）：佩戴者造成的所有伤害给目标叠一层「狱火」（定值真伤与狱火自身不触发）
		if (!event.isCanceled()
				&& event.getSource().getEntity() instanceof ServerPlayer hellfireOwner
				&& hellfireOwner != event.getEntity()
				&& com.summy.reliquary.effect.AbyssLord.wears(hellfireOwner)
				&& com.summy.reliquary.effect.AbyssLord.shouldApply(event.getSource())) {
			// 1.6.10：把攻击者一并传进去 —— 同时佩戴亚巴顿时要打"抗性联动"时间戳
			com.summy.reliquary.effect.AbyssLord.applyStack(event.getEntity(), hellfireOwner);
		}

		// 2.3 誓约：
		// ① 穿过神圣干预屏障的玩家投射物；② 厄咒增伤与转移候选；
		// 血债祭坛移到减伤后的 LivingDamageEvent.Pre；此处处理神圣干预与神圣裁决。
		com.summy.reliquary.effect.DivineIntervention.onProjectileHurt(event);
		com.summy.reliquary.effect.HexSeal.onIncomingHurt(event);
		com.summy.reliquary.effect.DivineIntervention.onIncomingHurt(event);
		com.summy.reliquary.effect.SacredVerdict.recordOutgoing(event);
		com.summy.reliquary.effect.HexSeal.onOutgoingHurt(event);
		// 记录本次真伤经过全部出伤乘区后的金额，供 TrueDamageLimits 在第三方限伤后补差。
		com.summy.reliquary.effect.TrueDamageLimits.capture(event);
	}

	/**
	 * 1.8.6：真伤「命中后清帧」—— 本模组的真伤命中后不再给受害者留保护帧
	 * （否则下一次真伤会被上一次留下的无敌帧吞掉，表现为"连打同一目标伤害不足额"）。
	 *
	 * <p>在 LOWEST 覆盖本次伤害容器的窗口，原版随后把该值写入实体。
	 * {@code [combat] clear_iframes_after_true_damage} 默认开启。
	 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingHurtClearTrueDamageIframes(LivingIncomingDamageEvent event) {
		// LOWEST 再取一次最大值；其它模组若在前一阶段继续改金额，也能进入补差目标。
		com.summy.reliquary.effect.TrueDamageLimits.capture(event);
		if (event.getEntity().level().isClientSide() || event.isCanceled() || event.getAmount() <= 0.0F) {
			return;
		}
		if (!ReliquaryConfig.clearIframesAfterTrueDamage()) {
			return;
		}
		if (!com.summy.reliquary.effect.HolyLightEffect.isTrueDamage(event.getSource())) {
			return;
		}
		// 此事件先于原版写受伤窗口，直接设置本次伤害容器的窗口。
		event.setInvulnerabilityTicks(0);
	}

	/**
	 * 圣心 / 神性的效果免疫（1.6.7）：拦住新施加的「黑暗」与「恐惧」。
	 *
	 * <p>{@code MobEffectEvent.Applicable} 是 {@code @HasResult} 事件（Forge 自己读的就是 {@code getResult()}），
	 * 所以这里用 {@code setResult(DENY)} 让 {@code addEffect} 直接返回 false。
	 */
	@SubscribeEvent
	public static void onEffectApplicable(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable event) {
		if (event.getEntity().level().isClientSide()) {
			return;
		}
		// 1.8.2：佩戴神性 / 亚巴顿时，所有**原版**负面效果一律拦住
		// （必须放在前面的免疫判定之前：亚巴顿不在 DivineImmunity 的名单里）
		if (com.summy.reliquary.effect.DebuffImmunity.covers(event.getEntity())
				&& com.summy.reliquary.effect.DebuffImmunity.blocks(event.getEffectInstance().getEffect())) {
			event.setResult(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
			return;
		}
		if (!com.summy.reliquary.effect.DivineImmunity.immune(event.getEntity())) {
			return;
		}
		if (com.summy.reliquary.effect.DivineImmunity.blocks(event.getEffectInstance().getEffect())) {
			event.setResult(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
		}
	}

	/**
	 * 恶魔线火焰免疫的判定（1.6.7）：开关开、且**当前**持恶魔标记。
	 *
	 * <p>忏悔换回天使标记后自动失效（= "仅当前恶魔线"，与"签过约就永久"区分开）。
	 *
	 * <p>1.8.5：参数放宽到 {@code LivingEntity} —— 客户端（本地玩家）也要用这条判据清火焰特效；
	 * {@code PlayerFlags.isDemon} 在客户端读的是同步过来的标记，两端语义一致。
	 */
	public static boolean isDemonFireImmune(net.minecraft.world.entity.LivingEntity entity) {
		if (entity == null) {
			return false;
		}
		return com.summy.reliquary.config.ReliquaryConfig.enableDemonFireImmunity()
				&& com.summy.reliquary.effect.PlayerFlags.isDemon(entity);
	}

	/**
	 * 该玩家此刻是否「完全防火」（1.8.5）：恶魔线完全防火（当前持恶魔标记）**或**佩戴神性带来的
	 * {@code #is_fire} 环境免疫。两端通用（客户端只看同步标记 + 本地 Curios 数据）。
	 *
	 * <p>口径说明：只收这两种"防火"；其它无敌窗口（神圣斗篷 / 魂心破碎 / 免死 / 亚巴顿 / 遁入暗影）
	 * **不算防火**，因此不会去压掉它们身上的火焰视觉。
	 */
	public static boolean isFireProof(net.minecraft.world.entity.LivingEntity entity) {
		return entity != null && (isDemonFireImmune(entity)
				|| com.summy.reliquary.effect.Godhead.active(entity));
	}

	/**
	 * 防火时保持"不着火"（1.6.7 起是恶魔线专用，1.8.5 扩到 {@link #isFireProof} 的两种防火）。
	 *
	 * <p><b>为什么不能只调 {@code clearFire()}</b>：原版 {@code Entity#baseTick} 里是
	 * 「先 {@code lavaHurt()}/{@code setSecondsOnFire} 点火 → 再 {@code setSharedFlagOnFire(ticks > 0)}
	 * 把"着火"同步给客户端」，而 {@code clearFire()} 只清 {@code remainingFireTicks}、**不动那个同步位**；
	 * 客户端自己的 {@code isOnFire()} 又会因为本地预测的剩余 tick 而为真 —— 两边叠加的结果就是
	 * "血不掉但屏幕上全是火"。所以这里把**同步位一起压回 false**（客户端侧另有一刀，见
	 * {@code SummyReliquaryClient.ForgeBus#keepNotOnFireOnClient}）。
	 */
	public static void keepNotOnFire(ServerPlayer player) {
		if (!isFireProof(player)) {
			return;
		}
		if (player.isOnFire()) {
			player.clearFire();
		}
		player.setSharedFlagOnFire(false);
	}

	/** 挖掘速度：Forge 1.20.1 没有"挖掘速度"属性，用 BreakSpeed 事件实现 */
	/**
	 * 圣光：记录一次命中（LOWEST 优先级 —— 此时各类倍率都算完了，但目标还没减伤）。
	 *
	 * <p>用 LOWEST 是因为本模组的七罪/七德加成与其它模组的倍率都在更早的优先级里改过数值，
	 * 这样才能拿到你要的「结算各类伤害倍率后、结算减伤前」的基准。
	 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingHurtRecordHolyLight(LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide()) {
			return;
		}
        com.summy.reliquary.effect.HolyLightEffect.record(event);
        // 恶魔契约（1.6.0）：佩戴契约时对村民追加献祭真实伤害（一击必杀）
        com.summy.reliquary.effect.DemonPact.extraSacrificeDamage(event);
    }

	/**
	 * 伤害池（1.6.5）：命中前把魂心 / 黑心点数**当场扣掉、并临时并入原版吸收值**（LOWEST —— 在取消、倍率、献祭追加之后）。
	 *
	 * <p>这样原版自己就会按「吸收 / 护盾 → 生命」的顺序结算；多并入的部分由 {@code DamagePools.reconcile}
	 * （下一次命中前 / 玩家 tick 末尾）退还并还原吸收值。必须排在 LOWEST 的最后，所以写在
	 * {@code onLivingHurtRecordHolyLight} 之后。
	 *
	 * <p>1.8.5 第二轮起：启动探针确认事件和金额写回均有效的环境（Forge / 已修复的 Connector）
	 * 会改走 {@link #onLivingDamagePools} 的「后置扣池」——本方法那时只登记、不并入吸收值。
	 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingHurtPreparePools(LivingIncomingDamageEvent event) {
		if (event.getEntity().level().isClientSide()) {
			return;
		}
		com.summy.reliquary.effect.DamagePools.prepare(event);
		// 2.10：所有伤害拦截与池子准备完成后，若这一击仍会落地，则修女服推进自记冷却。
		com.summy.reliquary.effect.Habit.onHurt(event);
	}

	/**
	 * 伤害池（1.8.5 第二轮）：在 {@code LivingDamageEvent}（LOWEST）里按**真实**"将打到血"的金额扣池。
	 *
	 * <p>原版 {@code LivingEntity#actuallyHurt} 的顺序是 护甲 → 抗性 / 保护 → **扣吸收值** →
	 * {@code LivingDamageEvent}（金额＝扣完吸收后剩下的那份，返回值直接用于扣血）。在这里把金额改小、
	 * 同时扣池，玩家少掉的血正好等于池子承担的量，而**吸收值一个点都不动** ——
	 * 读吸收值做增量记账的模组（Summy Enchantment 的生命护盾）不再被"先并入、再退还"牵连。
	 *
	 * <p>能力探测由服务器启动时的一次性合成玩家探针完成；本处理器不根据“收到事件”直接切换路径，
	 * 因为 Kilt 20.1.22 会派发事件但忽略金额写回。
	 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
	public static void onLivingDamagePools(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
		com.summy.reliquary.effect.DamagePools.applyToHealthDamage(event);
		if (event.getNewDamage() >= 0.0F) {
			com.summy.reliquary.effect.SacredVerdict.confirmLanding(event);
		}
	}

	/**
	 * 血债祭坛：常规护甲、保护与抗性已经完成，原版吸收和伤害池尚未结算。
	 * 必须先于 LOWEST 的伤害池处理，让路线护盾看到减债后的即时金额。
	 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
	public static void onLivingDamageBloodDebt(
			net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
		com.summy.reliquary.effect.HexSeal.confirmIncomingHurt(event);
		com.summy.reliquary.effect.BloodDebtAltar.onPostMitigationDamage(event);
	}

	/** 普斩走原版无敌帧分支时，补记同样的出伤乘区，避免触发命中副作用。 */
	public static float previewOrdinarySlash(ServerPlayer attacker, LivingEntity target, DamageSource source, float amount) {
		return modifyOrdinaryOutgoing(attacker, target, source,
				SpiritAltarSet.modifyOutgoing(target, source, amount), false);
	}

	private static float modifyOrdinaryOutgoing(ServerPlayer attacker, LivingEntity target, DamageSource source,
			float amount, boolean applyHitEffects) {
		float sinDamage = applyHitEffects ? SinEffects.modifyOutgoingDamage(attacker, target, source, amount)
				: SinEffects.previewOutgoingDamage(attacker, target, source, amount);
		float virtueDamage = applyHitEffects
				? com.summy.reliquary.effect.VirtuesEffects.modifyOutgoingDamage(attacker, target, source, sinDamage)
				: com.summy.reliquary.effect.VirtuesEffects.previewOutgoingDamage(attacker, target, source, sinDamage);
		return virtueDamage * finalDamageMultiplier(attacker, source, true)
				* com.summy.reliquary.effect.LifeDeath.outgoingMultiplier(attacker);
	}

	/** 挖掘速度：Forge 1.20.1 没有"挖掘速度"属性，用 BreakSpeed 事件实现 */
	@SubscribeEvent
	public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
		Player player = event.getEntity();
		float speed = event.getNewSpeed();
		if (CurioHelper.wears(player, SummyReliquary.THE_HALO.get())) {
			double factor = HaloState.multiplier(player);
			speed = (float) (speed * (1.0D + ReliquaryConfig.haloBreakSpeedPercent() / 100.0D * factor));
		}
		// 怠惰（未赎罪）：挖掘速度 -20%
		speed *= SinEffects.breakSpeedFactor(player);
		// 勤勉：挖掘速度 +10%（七德）
		speed *= com.summy.reliquary.effect.VirtuesEffects.breakSpeedFactor(player);
		// 圣心：挖掘速度 +15%（与光环同款算法）
		if (CurioHelper.wears(player, SummyReliquary.SACRED_HEART.get())) {
			speed *= 1.0F + ReliquaryConfig.sacredHeartBreakSpeedPercent() / 100.0F;
		}
		if (speed != event.getNewSpeed()) {
			event.setNewSpeed(speed);
		}
	}

	// 「全伤害最终倍率」：圣心 + 神性 + 伯列恒之星 / 终末天启 同属一个乘区，相加后一次性相乘
	// （星 + 圣心 = 1.5 倍，而不是 1.56）。普通伤害与 2.17 开启后的定值真伤会进入本乘区；
	// 纯 isDivine 伤害仍由调用点排除，定值真伤还会跳过献祭的近战专属剩余增伤。
	private static float finalDamageMultiplier(ServerPlayer attacker,
			net.minecraft.world.damagesource.DamageSource source, boolean includeMeleeBonuses) {
		double percent = 0.0D;
		if (CurioHelper.wears(attacker, SummyReliquary.SACRED_HEART.get())) {
			percent += ReliquaryConfig.sacredHeartDamagePercent();
		}
		if (com.summy.reliquary.effect.Godhead.active(attacker)) {
			percent += ReliquaryConfig.godheadDamagePercent();
		}
		// 1.8.3：伯列恒之星 / 终末天启的「造成伤害 +20%」由 SpiritAltarSet 挪进本乘区，
		// 与圣心相加而非相乘；2.17 开启后定值真伤也进入本乘区
		if (CurioHelper.wears(attacker, SummyReliquary.STAR_OF_BETHLEHEM.get())
				|| CurioHelper.wears(attacker, SummyReliquary.FINAL_REVELATION.get())) {
			percent += ReliquaryConfig.starDamagePercent();
		}
		// 恶魔契约（1.6.0）：契约 16% + 邪恶度（奇偶交替）也进同一个乘区
		percent += com.summy.reliquary.effect.DemonPact.attackBonusPercent(attacker);
		// 献祭（1.8.2）：只对严格左键近战生效，并随剩余时间线性衰减
		// 献祭剩余时间属于严格左键近战，2.17 的定值真伤分支必须显式跳过。
		if (includeMeleeBonuses && com.summy.reliquary.effect.Sacrifice.isMeleeHit(attacker, source)) {
			percent += com.summy.reliquary.effect.Sacrifice.bonusPercent(attacker);
		}
		return (float) (1.0D + percent / 100.0D);
	}

	/** 右击空气 / 右击没有交互的方块 */
	@SubscribeEvent
	public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
		// 遁入暗影（1.7.5）：技能期间禁用右键（使用物品 / 交互）
		if (event.getEntity() instanceof ServerPlayer dashPlayer
				&& com.summy.reliquary.effect.ShadowDash.isInvulnerable(dashPlayer)) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
			return;
		}
		var player = event.getEntity();
		var stack = event.getItemStack();
		// 空手交互分支仅拦原版食用，空出的本次操作可继续尝试副手。
		if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft")
				&& RiceHungerLock.blocksUse(stack) && RiceHungerLock.active(player)) {
			event.setCancellationResult(InteractionResult.PASS);
			event.setCanceled(true);
			return;
		}
		if (!event.getLevel().isClientSide()) {
			// 手持七宗罪碎片右击 → 把已激活的那一罪变成「已赎罪」
			if (SinFragments.tryRedeem(event.getEntity(), event)) {
				event.setCanceled(true);
				return;
			}
			SinRedemption.tryRedeem(event.getEntity(), event);
		}
	}

	/** 右击有交互的方块："赎罪→美德"也要覆盖这条路径 */
	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		// 遁入暗影（1.7.5）：技能期间禁用右键（使用物品 / 交互）
		if (event.getEntity() instanceof ServerPlayer dashPlayer
				&& com.summy.reliquary.effect.ShadowDash.isInvulnerable(dashPlayer)) {
			event.setCancellationResult(InteractionResult.FAIL);
			event.setCanceled(true);
			return;
		}
		if (!event.getLevel().isClientSide()) {
			// 手持七宗罪碎片右击 → 把已激活的那一罪变成「已赎罪」
			if (SinFragments.tryRedeem(event.getEntity(), event)) {
				event.setCanceled(true);
				return;
			}
			SinRedemption.tryRedeem(event.getEntity(), event);
		}
	}

	/** 在原版扣血和重置冷却前拒绝抢攻，遁入暗影期间也禁止普通近战。 */
	@SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
	public static void onAttackEntity(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		com.summy.reliquary.effect.ShadowDash.refreshAttackBonus(player);
		if (com.summy.reliquary.effect.ShadowDash.isInvulnerable(player)
				|| (com.summy.reliquary.effect.WeaponGates.isRitualWeapon(player.getMainHandItem().getItem())
						&& (player.isUsingItem() || !com.summy.reliquary.effect.WeaponGates.meleeReady(player)))) {
			event.setCanceled(true);
		}
	}

	/** 主手持仪式武器时拒绝开始挖掘，仍允许原版清除已有挖掘状态。 */
	@SubscribeEvent
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		if (event.getEntity() instanceof ServerPlayer player
				&& event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.ABORT
				&& (com.summy.reliquary.effect.ShadowDash.isInvulnerable(player)
						|| (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
								&& com.summy.reliquary.effect.WeaponGates.isRitualWeapon(player.getMainHandItem().getItem())))) {
			event.setCanceled(true);
		}
	}

	/** 覆盖开始挖掘后换到仪式武器的情况。 */
	@SubscribeEvent
	public static void onBlockBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
		if (event.getPlayer() instanceof ServerPlayer player
				&& com.summy.reliquary.effect.WeaponGates.isRitualWeapon(player.getMainHandItem().getItem())) {
			event.setCanceled(true);
		}
	}

	/** 遁入暗影（1.7.5）：无敌期间免疫击退（只免疫击退，不清除药水效果） */
	@SubscribeEvent
	public static void onLivingKnockBack(
			net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent event) {
		if (event.getEntity() instanceof ServerPlayer player
				&& com.summy.reliquary.effect.ShadowDash.isInvulnerable(player)) {
			event.setStrength(0.0F);
			event.setCanceled(true);
		}
	}

	/** 注册 /summyreliquary slots 诊断命令 */
	@SubscribeEvent
	public static void onRegisterCommands(RegisterCommandsEvent event) {
		ReliquaryCommand.register(event.getDispatcher());
	}
}
