package com.summy.reliquary.effect;

import com.summy.reliquary.compat.HardcoreRevivalCompat;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.net.ReliquaryNetworking;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 血债祭坛：承伤减半、另一半分 tick 静默偿还，主动用生命换取独立血债盾。
 *
 * <p>血债盾不写入原版吸收，避免 Summy Enchantment 等按吸收池差值记账的护盾
 * 把血债份额混入自己的消耗记录。标准承伤顺序为
 * 「原版吸收 → 血债盾 → 魂心 → 黑心 → 生命」。
 */
public final class BloodDebtAltar {
	private static final ResourceKey<DamageType> BLOOD_DEBT_TYPE =
			ResourceKey.create(Registries.DAMAGE_TYPE,
					net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
							SummyReliquary.NAMESPACE, "blood_debt"));
	private static final TagKey<EntityType<?>> FORGE_BOSSES =
			TagKey.create(Registries.ENTITY_TYPE,
					net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("forge", "bosses"));
	private static final TagKey<EntityType<?>> COMMON_BOSSES =
			TagKey.create(Registries.ENTITY_TYPE,
					net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "bosses"));
	private static final TagKey<EntityType<?>> SUMMY_BOSSES =
			TagKey.create(Registries.ENTITY_TYPE,
					net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SummyReliquary.NAMESPACE, "bosses"));
	private static final String FROZEN_DEBTS = "blood_debts";
	private static final Map<UUID, List<Debt>> DEBTS = new HashMap<>();
	/** 玩家最近一次真实 LivingIncomingDamageEvent 的 tick；同 tick 有真实攻击时不得吞掉受击镜头。 */
	private static final Map<UUID, Long> LAST_EXTERNAL_HURT_TICK = new HashMap<>();

	private BloodDebtAltar() {
	}

	public static boolean wears(LivingEntity entity) {
		return entity != null && ReliquaryConfig.enableBloodDebtAltar()
				&& CurioHelper.wears(entity, SummyReliquary.BLOOD_DEBT_ALTAR.get());
	}

	/** 独立血债盾剩余点数。 */
	public static double shield(LivingEntity entity) {
		return Math.max(0.0D, PlayerFlags.bloodDebtShield(entity));
	}

	/** 写入独立血债盾；盾值只受配置上限约束，不修改原版吸收值。 */
	public static void setShield(ServerPlayer player, double value) {
		writeShield(player, value);
		sync(player);
	}

	/** 登录或重新佩戴时把服务端独立盾值同步给客户端。 */
	public static void sync(ServerPlayer player) {
		// 未佩戴时冻结但不显示；重新佩戴后由 Curio 装备事件再次发送实际值。
		ReliquaryNetworking.sendBloodDebtShield(player, wears(player) ? shield(player) : 0.0D);
	}

	/** 护甲、保护、抗性等常规减伤完成后，把减免部分拆成独立延迟段。 */
	public static void onPostMitigationDamage(LivingDamageEvent.Pre event) {
		if (event.getEntity().level().isClientSide() || event.getNewDamage() <= 0.0F
				|| !(event.getEntity() instanceof ServerPlayer player) || !wears(player)
				|| HardcoreRevivalCompat.bypassesReliquary(player, event.getSource())) {
			return;
		}
		long now = player.serverLevel().getGameTime();
		LAST_EXTERNAL_HURT_TICK.put(player.getUUID(), now);
		if (HolyLightEffect.isCovenantEffect(event.getSource())) {
			return;
		}
		float amount = event.getNewDamage();
		double reduction = Math.max(0.0D,
				Math.min(100.0D, ReliquaryConfig.bloodDebtReductionPercent()));
		float deferred = (float) (amount * reduction / 100.0D);
		if (deferred <= 0.0F) {
			return;
		}
		event.setNewDamage(Math.max(0.0F, amount - deferred));
		double minimum = ReliquaryConfig.bloodDebtMinDeferredDamage();
		if (minimum > 0.0D && deferred <= minimum + 1.0E-6F) {
			return;
		}
		int ticks = ReliquaryConfig.bloodDebtDeferTicks();
		DamageSource debtSource = debtSource(player, event.getSource());
		DEBTS.computeIfAbsent(player.getUUID(), ignored -> new ArrayList<>())
				.add(new Debt(deferred, deferred / (double) ticks, ticks, debtSource));
	}

	/** 每 tick 静默扣血：原版吸收 → 血债盾 → 魂心 → 黑心 → 生命。 */
	public static void tickPlayer(ServerPlayer player) {
		if (HardcoreRevivalCompat.isKnockedOut(player)) {
			return;
		}
		List<Debt> debts = DEBTS.get(player.getUUID());
		if (debts == null) {
			return;
		}
		if (!wears(player) || player.isDeadOrDying()) {
			debts.clear();
			return;
		}
		double amount = 0.0D;
		DamageSource source = player.damageSources().magic();
		for (Debt debt : debts) {
			double payment = Math.min(debt.remainingAmount(), debt.perTick());
			debt.remainingAmount -= payment;
			debt.remainingTicks--;
			amount += payment;
			source = debt.source();
		}
		debts.removeIf(debt -> debt.remainingTicks() <= 0 || debt.remainingAmount() <= 1.0E-6D);
		if (debts.isEmpty()) {
			DEBTS.remove(player.getUUID());
		}
		if (amount > 0.0D) {
			silentDeduct(player, amount, source);
		}
	}

	/** R：消耗“当前生命 − 1”，按配置倍率换取独立血债盾。 */
	public static boolean activate(ServerPlayer player) {
		if (!wears(player) || HardcoreRevivalCompat.isKnockedOut(player)) {
			return false;
		}
		double availableHealth = player.getHealth() - 1.0D;
		if (availableHealth < 0.5D) {
			fail(player, "item.summy-reliquary.blood_debt_altar.fail.life");
			return false;
		}
		double cost = healthCostFor(availableHealth, shield(player), player.getMaxHealth(),
				ReliquaryConfig.bloodDebtCapMaxHealthPercent(),
				ReliquaryConfig.bloodDebtActiveAbsorbPercent());
		if (cost < 0.0D) {
			fail(player, "item.summy-reliquary.blood_debt_altar.fail.full");
			return false;
		}
		double conversion = ReliquaryConfig.bloodDebtActiveAbsorbPercent() / 100.0D;
		double gain = cost * conversion;
		player.setHealth((float) Math.max(1.0D, player.getHealth() - cost));
		setShield(player, shield(player) + gain);
		return true;
	}

	public static void onKill(ServerPlayer killer, LivingEntity killed) {
		if (!wears(killer) || killed == killer || HardcoreRevivalCompat.isKnockedOut(killer)) {
			return;
		}
		if (isBoss(killed)) {
			DEBTS.remove(killer.getUUID());
			return;
		}
		if (!isHostile(killed)) {
			return;
		}
		List<Debt> debts = DEBTS.get(killer.getUUID());
		if (debts == null) {
			return;
		}
		double reduce = Math.max(0.0D, ReliquaryConfig.bloodDebtKillReduceSeconds() * 20.0D);
		for (Debt debt : debts) {
			debt.remainingTicks = Math.max(0, debt.remainingTicks - (int) Math.round(reduce));
		}
		debts.removeIf(debt -> debt.remainingTicks() <= 0);
		if (debts.isEmpty()) {
			DEBTS.remove(killer.getUUID());
		}
	}

	/** 倒地期间保存未偿债务，重登后仍可在同一轮救起时继续偿还。 */
	static void freezeForKnockout(ServerPlayer player, CompoundTag frozen) {
		List<Debt> debts = DEBTS.remove(player.getUUID());
		if (debts == null || debts.isEmpty()) {
			return;
		}
		ListTag saved = new ListTag();
		for (Debt debt : debts) {
			CompoundTag entry = new CompoundTag();
			entry.putDouble("remaining", debt.remainingAmount());
			entry.putDouble("per_tick", debt.perTick());
			entry.putInt("ticks", debt.remainingTicks());
			if (debt.source().getDirectEntity() != null) {
				entry.putUUID("direct", debt.source().getDirectEntity().getUUID());
			}
			if (debt.source().getEntity() != null) {
				entry.putUUID("attacker", debt.source().getEntity().getUUID());
			}
			Vec3 position = debt.source().getSourcePosition();
			if (position != null) {
				entry.putDouble("x", position.x);
				entry.putDouble("y", position.y);
				entry.putDouble("z", position.z);
			}
			saved.add(entry);
		}
		frozen.put(FROZEN_DEBTS, saved);
	}

	static void resumeAfterKnockout(ServerPlayer player, CompoundTag frozen) {
		ListTag saved = frozen.getList(FROZEN_DEBTS, Tag.TAG_COMPOUND);
		if (saved.isEmpty() || !wears(player)) {
			return;
		}
		var level = player.serverLevel();
		var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLOOD_DEBT_TYPE);
		List<Debt> restored = new ArrayList<>(saved.size());
		for (int index = 0; index < saved.size(); index++) {
			CompoundTag entry = saved.getCompound(index);
			var direct = entry.hasUUID("direct") ? level.getEntity(entry.getUUID("direct")) : null;
			var attacker = entry.hasUUID("attacker") ? level.getEntity(entry.getUUID("attacker")) : null;
			Vec3 position = entry.contains("x")
					? new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z")) : null;
			restored.add(new Debt(entry.getDouble("remaining"), entry.getDouble("per_tick"), entry.getInt("ticks"),
					new DamageSource(holder, direct, attacker, position)));
		}
		DEBTS.put(player.getUUID(), restored);
	}

	public static void onDeathOrUnequip(ServerPlayer player) {
		CompoundTag frozen = PlayerFlags.frozenCooldowns(player);
		if (frozen != null) {
			frozen.remove(FROZEN_DEBTS);
		}
		DEBTS.remove(player.getUUID());
		LAST_EXTERNAL_HURT_TICK.remove(player.getUUID());
	}

	public static void forget(ServerPlayer player) {
		if (player != null) {
			DEBTS.remove(player.getUUID());
			LAST_EXTERNAL_HURT_TICK.remove(player.getUUID());
		}
	}

	public static void clear() {
		DEBTS.clear();
		LAST_EXTERNAL_HURT_TICK.clear();
	}

	public static int segmentCount(ServerPlayer player) {
		List<Debt> debts = DEBTS.get(player.getUUID());
		return debts == null ? 0 : debts.size();
	}

	public static double pending(ServerPlayer player) {
		CompoundTag frozen = PlayerFlags.frozenCooldowns(player);
		if (frozen != null) {
			ListTag saved = frozen.getList(FROZEN_DEBTS, Tag.TAG_COMPOUND);
			double pending = 0.0D;
			for (int index = 0; index < saved.size(); index++) {
				pending += saved.getCompound(index).getDouble("remaining");
			}
			return pending;
		}
		List<Debt> debts = DEBTS.get(player.getUUID());
		return debts == null ? 0.0D : debts.stream().mapToDouble(Debt::remainingAmount).sum();
	}

	/** 自检：本 tick 是否已经记录到真实受击事件。 */
	public static boolean hasExternalHurtThisTickForTest(ServerPlayer player) {
		return hasExternalHurtThisTick(player);
	}

	/** 自检：按血债盾自身上限计算实际需要消耗的生命。 */
	public static double activationHealthCostForTest(double availableHealth, double currentShield,
			double maxHealth, double capPercent, double activeAbsorbPercent) {
		return healthCostFor(availableHealth, currentShield, maxHealth, capPercent, activeAbsorbPercent);
	}

	private static void silentDeduct(ServerPlayer player, double amount, DamageSource source) {
		double remaining = amount;
		if (remaining > 0.0D && player.getAbsorptionAmount() > 0.0F) {
			float used = (float) Math.min(player.getAbsorptionAmount(), remaining);
			player.setAbsorptionAmount(Math.max(0.0F, player.getAbsorptionAmount() - used));
			remaining -= used;
		}
		boolean shieldChanged = false;
		if (remaining > 0.0D) {
			double blood = Math.min(shield(player), remaining);
			if (blood > 0.0D) {
				writeShield(player, shield(player) - blood);
				remaining -= blood;
				shieldChanged = true;
			}
		}
		if (remaining > 0.0D) {
			double soul = Math.min(remaining, SoulShield.points(player));
			if (soul > 0.0D) {
				SoulShield.deduct(player, soul);
				remaining -= soul;
			}
		}
		if (remaining > 0.0D) {
			double black = Math.min(remaining,
					Math.min(PlayerFlags.blackHeartPoints(player), DemonPact.blackHeartMaxPoints(player)));
			if (black > 0.0D) {
				DemonPact.deductBlackHearts(player, black);
				remaining -= black;
			}
		}
		if (remaining > 0.0D) {
			float expectedHealth = (float) Math.max(0.0D, player.getHealth() - remaining);
			if (hasExternalHurtThisTick(player)) {
				// 同一 tick 已经发生过真实攻击时保留其受击反馈，只同步变化后的血债值。
				if (shieldChanged) {
					sync(player);
				}
			} else {
				// 包必须排在 ServerPlayer 本 tick 自动发送的生命值同步包之前。
				ReliquaryNetworking.sendBloodDebtQuietHealth(player, shield(player), expectedHealth);
			}
			player.setHealth(expectedHealth);
			if (player.getHealth() <= 0.0F) {
				player.die(source);
			}
		} else if (shieldChanged) {
			sync(player);
		}
	}

	private static void writeShield(ServerPlayer player, double value) {
		double cap = Math.max(0.0D, player.getMaxHealth()
				* ReliquaryConfig.bloodDebtCapMaxHealthPercent() / 100.0D);
		PlayerFlags.setBloodDebtShield(player, Math.min(cap, Math.max(0.0D, value)));
	}

	private static DamageSource debtSource(ServerPlayer player, DamageSource original) {
		var holder = player.serverLevel().registryAccess()
				.registryOrThrow(Registries.DAMAGE_TYPE)
				.getHolderOrThrow(BLOOD_DEBT_TYPE);
		return new DamageSource(holder, original.getDirectEntity(), original.getEntity(),
				original.getSourcePosition());
	}

	private static double healthCostFor(double availableHealth, double currentShield, double maxHealth,
			double capPercent, double activeAbsorbPercent) {
		if (availableHealth < 0.5D) {
			return -1.0D;
		}
		double conversion = Math.max(0.0D, activeAbsorbPercent) / 100.0D;
		double cap = Math.max(0.0D, maxHealth) * Math.max(0.0D, capPercent) / 100.0D;
		double room = Math.max(0.0D, cap - Math.max(0.0D, currentShield));
		if (conversion <= 0.0D || room <= 1.0E-6D) {
			return -1.0D;
		}
		double gain = Math.min(room, availableHealth * conversion);
		return gain > 1.0E-6D ? gain / conversion : -1.0D;
	}

	private static boolean hasExternalHurtThisTick(ServerPlayer player) {
		long now = player.serverLevel().getGameTime();
		return LAST_EXTERNAL_HURT_TICK.getOrDefault(player.getUUID(), Long.MIN_VALUE) == now;
	}

	private static boolean isHostile(LivingEntity entity) {
		if (entity instanceof Enemy) {
			return true;
		}
		var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		return id != null && ReliquaryConfig.bloodDebtExtraHostileEntities().contains(id.toString());
	}

	private static boolean isBoss(LivingEntity entity) {
		EntityType<?> type = entity.getType();
		if (type.is(FORGE_BOSSES) || type.is(COMMON_BOSSES) || type.is(SUMMY_BOSSES)) {
			return true;
		}
		var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
		return id != null && ReliquaryConfig.bloodDebtExtraBossEntities().contains(id.toString());
	}

	private static void fail(ServerPlayer player, String key) {
		player.displayClientMessage(net.minecraft.network.chat.Component.translatable(key), true);
	}

	private static final class Debt {
		private final double perTick;
		private int remainingTicks;
		private double remainingAmount;
		private final DamageSource source;

		private Debt(double total, double perTick, int remainingTicks, DamageSource source) {
			this.perTick = perTick;
			this.remainingTicks = remainingTicks;
			this.remainingAmount = total;
			this.source = source;
		}

		private int remainingTicks() {
			return remainingTicks;
		}

		private double perTick() {
			return perTick;
		}

		private double remainingAmount() {
			return remainingAmount;
		}

		private DamageSource source() {
			return source;
		}
	}
}
