package com.summy.reliquary.entity;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.effect.Godhead;
import com.summy.reliquary.effect.HolyLightEffect;
import com.summy.reliquary.effect.HolyLightVisuals;
import com.summy.reliquary.effect.RevelationBeam;
import com.summy.reliquary.net.WeaponBurstMessage;
import com.summy.reliquary.net.WeaponBurstMessage.Kind;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.summy.reliquary.effect.SpearCombat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 天使线长矛的"幻影矛"（1.7.8）。
 *
 * <p>本体始终留在玩家物品栏里（投掷只扣耐久），飞出去的是这个实体 —— 架构照搬
 * SE（summy-enchantment）的「忠诚改版」：
 * <ul>
 *     <li>拾取权限恒为 {@code DISALLOWED}、{@code getPickupItem()} 返回空栈 →
 *     主人死亡 / 卡进方块 / 区块重载这些分支只会让它消失，**不会复制出一把真矛**；</li>
 *     <li>命中或落地后**原地停留 {@link #STUCK_TICKS}（1 秒）再删除**，全程不往背包塞任何东西
 *     （1.7.9 起不再飞回主人：命中即开始下一轮投掷的倒计时）；</li>
 *     <li>自管理飞行计数，超过 {@link #MAX_LIFE_TICKS} 强制清除，避免孤儿实体永久堆积。</li>
 * </ul>
 *
 * <p><b>伤害口径</b>：命中用 {@code owner.damageSources().playerAttack(owner)} —— 与左键近战**完全同一个伤害源**，
 * 所以本模组判定近战的唯一条件（{@code source.getDirectEntity() == attacker}）成立：
 * 傲慢 / 贪婪等近战专属增伤、五芒星·法袍·王冠的近战属性、以及所有不区分近战远程的乘区全部照常生效。
 *
 * <p><b>1.7.9 的落点圣光爆发</b>：命中目标结算完面板近战伤害后，以落点为中心
 * {@code [holy_light] holy_light_burst_radius}（默认 4 格）内、与神性光环同口径的每个敌人
 * 各吃 {@code holy_light_burst_damage}（默认 14 点）**圣光真伤**：不吃任何倍率、无视无敌帧，
 * 也不吃护甲 / 保护 / 抗性（走独立的 {@code holy_light_burst} 伤害标签，
 * 因此既定的"圣光 proc 仍会被抗性削减"口径不受影响）。命中方块（落地）同样触发。
 */
public class ThrownSpear extends AbstractArrow {
	private static final ThreadLocal<ThrownSpear> RESOLVING_SPEAR = new ThreadLocal<>();

	/** 命中 / 落地后停留多久（tick），到点直接删除 */
	private static final int STUCK_TICKS = 20;
	/** 投掷冷却与"拦截再次投掷"的时间上限（30 秒，照抄 SE 的 PHANTOM_BLOCK_TICKS） */
	public static final int THROW_BLOCK_TICKS = 600;
	/** 幻影总寿命（60 秒，照抄 SE 的 PHANTOM_CLEANUP_TICKS） */
	public static final int MAX_LIFE_TICKS = 1200;
	/** 1.8.6：命中后沿来向回退多少格再定格（与原版箭矢的贴面做法同量级） */
	private static final double STICK_BACKOFF = 0.30D;

	/** 渲染用的物品堆栈（同步到客户端） */
	private static final EntityDataAccessor<ItemStack> DATA_ITEM =
			SynchedEntityData.defineId(ThrownSpear.class, EntityDataSerializers.ITEM_STACK);

	/** 投掷瞬间锁定的"面板攻击力"（不含按目标类型计算的附魔，那部分命中时再补） */
	private float lockedAttackDamage;
	/** 飞行 / 存活计数 */
	private int flightTicks;
	/** 已经命中（实体或方块） */
	private boolean landed;
	/** 停留计数 */
	private int stuckTicks;
	/** 落点圣光爆发是否已经放过了（避免实体 / 方块双触发） */
	private boolean burstDone;
	/** 原版箭矢选中的实体碰撞点，限本刻使用。 */
	private Vec3 entityImpact;
	/**
	 * 1.8.6：命中时算好的"定格位置"（撞击点沿来向回退 {@value #STICK_BACKOFF} 格）。
	 *
	 * <p>为什么需要它：我们冻结速度、又不走原版的位置推进，于是幻影会停在"撞击前一个 tick"的位置，
	 * 看起来与目标隔一条缝（渲染又把模型居中画在实体坐标上，更明显）。
	 */
	private Vec3 landedPos;

	public ThrownSpear(EntityType<? extends ThrownSpear> type, Level level) {
		super(type, level);
	}

	public ThrownSpear(Level level, LivingEntity shooter, ItemStack stack, float attackDamage) {
		super(SummyReliquary.THROWN_SPEAR.get(), shooter, level, stack.copy(), stack.copy());
		this.lockedAttackDamage = attackDamage;
		setDisplayStack(stack.copy());
		// 本体没被拿走 → 幻影一律不可拾取（避免任何"复制一把"的分支）
		this.pickup = Pickup.DISALLOWED;
	}

	// ==================== 同步数据 ====================

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_ITEM, ItemStack.EMPTY);
	}

	/** 渲染与附魔计算用的物品堆栈 */
	public ItemStack getDisplayStack() {
		return this.entityData.get(DATA_ITEM);
	}

	/** 仅在本玩家的投掷直击结算中提供出手时的长矛。 */
	public static ItemStack resolvingWeapon(Entity attacker, ItemStack fallback) {
		ThrownSpear spear = RESOLVING_SPEAR.get();
		return spear != null && spear.getOwner() == attacker ? spear.getDisplayStack() : fallback;
	}

	private void setDisplayStack(ItemStack stack) {
		this.entityData.set(DATA_ITEM, stack);
	}

	/** 调整过的面板攻击力（投掷时锁定） */
	public float getLockedAttackDamage() {
		return lockedAttackDamage;
	}

	@Override
	protected ItemStack getPickupItem() {
		// 不可拾取（本体还在玩家身上）
		return ItemStack.EMPTY;
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(SummyReliquary.HOLY_SPEAR.get());
	}

	/** 幻影是否可被拾取 —— 恒为 false（自检与外部判断用） */
	public boolean isPickupAllowed() {
		return this.pickup != Pickup.DISALLOWED && !getPickupItem().isEmpty();
	}

	// ==================== 命中 ====================

	public static boolean isResolvingImpact(Entity attacker) {
		ThrownSpear spear = RESOLVING_SPEAR.get();
		return spear != null && spear.getOwner() == attacker;
	}

	@Override
	protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
		EntityHitResult hit = super.findHitEntity(from, to);
		entityImpact = null;
		if (hit != null) {
			// 与原版 ProjectileUtil 的碰撞余量一致，保留原版对目标的选择。
			AABB collider = hit.getEntity().getBoundingBox().inflate(0.3F);
			entityImpact = collider.clip(from, to).orElse(collider.contains(from) ? from : hit.getLocation());
		}
		return hit;
	}

	@Override
	protected float getWaterInertia() {
		return 0.99F; // 与原版三叉戟相同的水下阻力
	}

	@Override
	protected SoundEvent getDefaultHitGroundSoundEvent() {
		return ReliquarySounds.SPEAR_IMPACT.get();
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		Entity target = result.getEntity();
		Vec3 impact = entityImpact != null ? entityImpact : result.getLocation();
		Vec3 facing = getDeltaMovement().normalize().scale(-1);
		Entity recipient = target instanceof EnderDragonPart part ? part.getParent() : target;
		LivingEntity primary = recipient instanceof LivingEntity living ? living : null;
		// 直击可能杀死或移动实体。概率圣光使用撞击当时的脚底快照。
		Vec3 lightCenter = primary == null ? impact : HolyLightVisuals.feet(primary);
		double lightHeight = primary == null ? 1.8 : primary.getBoundingBox().getYsize();
		Entity owner = getOwner();
		DamageSource source = null;
		if (owner instanceof Player player) {
			// 与左键近战**同一个伤害源**：本模组判定近战的唯一条件（directEntity == attacker）成立
			source = player.damageSources().playerAttack(player);
		} else if (owner instanceof LivingEntity living) {
			// 理论上不会走到这里（幻影只由玩家投出），保险起见退回普通投掷物源
			source = living.damageSources().thrown(this, living);
		}
		if (source != null) {
			float damage = lockedAttackDamage;
			if (level() instanceof ServerLevel serverLevel) {
				damage = EnchantmentHelper.modifyDamage(
						serverLevel, getDisplayStack(), target, source, damage);
			}
			damage += SpearCombat.impalingAdjustment(getDisplayStack(), target);
			if (damage > 0.0F) {
				// 1.8.2：投掷走的是与左键近战同一个 playerAttack 源，这里打个「投掷结算中」标记，
				// 让献祭的近战增伤明确跳过投掷（严格左键近战）
				ThrownSpear previous = RESOLVING_SPEAR.get();
				RESOLVING_SPEAR.set(this);
				com.summy.reliquary.effect.Sacrifice.beginRangedResolve();
				try {
					target.hurt(source, damage);
				} finally {
					com.summy.reliquary.effect.Sacrifice.endRangedResolve();
					if (previous == null) {
						RESOLVING_SPEAR.remove();
					} else {
						RESOLVING_SPEAR.set(previous);
					}
				}
			}
		}
		recordImpact(result.getLocation());
		markLanded();
		if (level() instanceof ServerLevel serverLevel && !burstDone) {
			ReliquarySounds.play(serverLevel, impact, ReliquarySounds.SPEAR_IMPACT.get(), 1.0F);
		}
		holyBurst(impact, primary, Kind.SPEAR_ENTITY, facing, lightCenter, lightHeight);
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		super.onHitBlock(result);
		recordImpact(result.getLocation());
		markLanded();
		holyBurst(result.getLocation(), null, Kind.SPEAR_SURFACE,
				Vec3.atLowerCornerOf(result.getDirection().getNormal()));
	}

	/**
	 * 1.8.6：记下"定格位置"—— 撞击点沿来向（当前坐标 → 撞击点）回退 {@value #STICK_BACKOFF} 格，
	 * 与原版箭矢命中方块时的贴面回退同款做法。
	 */
	private void recordImpact(Vec3 hitLocation) {
		if (hitLocation == null) {
			return;
		}
		Vec3 delta = hitLocation.subtract(position());
		double length = delta.length();
		this.landedPos = length > 1.0E-6D
				? hitLocation.subtract(delta.scale(STICK_BACKOFF / length))
				: hitLocation;
	}

	private void markLanded() {
		this.landed = true;
		this.setDeltaMovement(Vec3.ZERO);
		this.setNoGravity(true);
		if (landedPos != null) {
			setPos(landedPos.x, landedPos.y, landedPos.z);
		}
	}

	// ==================== 每 tick ====================

	@Override
	public void tick() {
		if (landed) {
			// 命中 / 落地后原地停留 1 秒：位置已经冻住，不再走原版的箭矢逻辑
			setDeltaMovement(Vec3.ZERO);
			// 1.8.6：每 tick 钉住定格位置（防被任何外部写入拉回"撞击前"的位置）
			if (landedPos != null) {
				setPos(landedPos.x, landedPos.y, landedPos.z);
			}
			if (++stuckTicks >= STUCK_TICKS) {
				discard();
			}
			return;
		}
		super.tick();
		if (++flightTicks > MAX_LIFE_TICKS) {
			discard();
		}
	}

	/**
	 * 在首次接触点播放撞闪，并结算爆发和独立的概率圣光。
	 */
	private void holyBurst(Vec3 center, LivingEntity primary, Kind kind, Vec3 normal) {
		holyBurst(center, primary, kind, normal, center, 1.8);
	}

	private void holyBurst(Vec3 center, LivingEntity primary, Kind kind, Vec3 normal,
			Vec3 lightCenter, double lightHeight) {
		if (burstDone || center == null) {
			return;
		}
		burstDone = true;
		if (!(level() instanceof ServerLevel serverLevel) || !(getOwner() instanceof ServerPlayer caster)) {
			return;
		}
		double radius = com.summy.reliquary.effect.Synergies.holyBurstRadius(caster);
		WeaponBurstMessage.broadcast(caster, kind, center, radius, normal);
		// 1.7.10 联动：佩戴神性时 伤害 +2、半径 +1（取值统一走 Synergies）
		float damage = (float) com.summy.reliquary.effect.Synergies.holyBurstDamage(caster);
		if (damage <= 0.0F) {
			return;
		}
		float bonus = HolyLightEffect.rollSpearImpact(caster) ? damage * 0.5F : 0.0F;
		if (bonus > 0.0F) HolyLightVisuals.spearImpact(serverLevel, lightCenter, lightHeight);
		// 同时落在两个范围的目标仍合并成一次真伤，避免重复过盾和触发命中。
		var amounts = new LinkedHashMap<LivingEntity, Float>();
		if (primary != null && Godhead.isAuraTarget(caster, primary)) {
			amounts.put(primary, damage + bonus);
		}
		addSplash(serverLevel, caster, primary, center, radius, damage, amounts);
		float secondaryBonus = bonus * ReliquaryConfig.holyLightSecondaryPercent() / 100.0F;
		addSplash(serverLevel, caster, primary, lightCenter, ReliquaryConfig.holyLightRadius(),
				secondaryBonus, amounts);
		amounts.forEach((target, amount) ->
				RevelationBeam.applyTrueDamage(serverLevel, caster, target, amount, "holy_light_burst", true));
	}

	private static void addSplash(ServerLevel level, ServerPlayer caster, LivingEntity primary, Vec3 center,
			double radius, float damage, Map<LivingEntity, Float> amounts) {
		if (damage <= 0.0F) return;
		AABB area = new AABB(center, center).inflate(radius);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
				entity -> entity != primary && Godhead.isAuraTarget(caster, entity))) {
			if (target.getBoundingBox().distanceToSqr(center) <= radius * radius) {
				amounts.merge(target, damage, Float::sum);
			}
		}
	}

	// ==================== 自检接口 ====================

	/** 自检用：把幻影标记成"已落地"（此后每 tick 计数，满 20 tick 自动删除） */
	public void markLandedForTest() {
		markLanded();
	}

	/** 1.8.6 自检用：按指定的撞击点走"记位置 + 定格"两步，用于断言定格位置与撞击点的偏差 */
	public void markLandedAtForTest(Vec3 hitLocation) {
		recordImpact(hitLocation);
		markLanded();
	}

	/** 1.8.6 自检用：当前的定格位置（没记录过则为 null） */
	public Vec3 landedPositionForTest() {
		return landedPos;
	}

	/** 自检用：直接触发一次落点圣光爆发 */
	public void burstForTest(Vec3 center) {
		holyBurst(center, null, Kind.SPEAR_SURFACE, new Vec3(0, 1, 0));
	}

	/** 自检用：是否已经落地 */
	public boolean isLanded() {
		return landed;
	}

	/** 自检用：落点爆发是否已经放过 */
	public boolean isBurstDone() {
		return burstDone;
	}

	/** 自检用：落地后的停留计数 */
	public int stuckTicks() {
		return stuckTicks;
	}

	/**
	 * 幻影消失时，如果主人身边已经没有任何在飞的矛，就把投掷冷却撤掉 ——
	 * 于是"快捷栏冷却圈"的持续时间正好等于"矛在飞的时间"（SE 同款做法）。
	 * 万一幻影因为区块不加载一直不 tick，冷却本身也有 {@link #THROW_BLOCK_TICKS} 的到期兜底。
	 */
	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide && getOwner() instanceof ServerPlayer owner && !getDisplayStack().isEmpty()) {
			boolean others = !level().getEntitiesOfClass(ThrownSpear.class,
					owner.getBoundingBox().inflate(64.0D),
					other -> other != this && !other.isRemoved() && owner.equals(other.getOwner())).isEmpty();
			if (!others && !HardcoreRevivalCompat.isKnockedOut(owner)) {
				owner.getCooldowns().removeCooldown(getDisplayStack().getItem());
			}
		}
		super.remove(reason);
	}

	// ==================== 存档 ====================

	@Override
	public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.put("SpearItem", ItemStack.CODEC
				.encodeStart(NbtOps.INSTANCE, getDisplayStack())
				.getOrThrow());
		tag.putFloat("LockedDamage", lockedAttackDamage);
		tag.putInt("FlightTicks", flightTicks);
		tag.putBoolean("Landed", landed);
		tag.putBoolean("BurstDone", burstDone);
	}

	@Override
	public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("SpearItem")) {
			ItemStack.CODEC.parse(NbtOps.INSTANCE, tag.get("SpearItem"))
					.result()
					.ifPresent(this::setDisplayStack);
		}
		lockedAttackDamage = tag.getFloat("LockedDamage");
		flightTicks = tag.getInt("FlightTicks");
		landed = tag.getBoolean("Landed");
		burstDone = tag.getBoolean("BurstDone");
		// 重新加载后同样不可拾取，避免掉落复制品
		this.pickup = Pickup.DISALLOWED;
	}

	/** 是否由该玩家投出（自检与冷却回收用） */
	public boolean isOwnedBy(Player player) {
		return player != null && player.equals(getOwner());
	}
}
