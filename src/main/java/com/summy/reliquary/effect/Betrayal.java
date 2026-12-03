package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 背叛（Betrayal）：每隔一段时间点名一个敌人作为靶子，让周围敌人转而攻击它。 */
public final class Betrayal {
	private static final String TARGET_TAG = "summy_reliquary:betrayal_target";
	private static final String EXIMUS_SHIELD_TAG = "summy_threat:eximus_shield";
	private static final Map<UUID, Taunt> ACTIVE = new HashMap<>();
	// 每个攻击者同时只归一轮背叛控制，避免把别轮靶子记作原目标。
	private static final Map<UUID, Taunt> CONTROLLED = new HashMap<>();
	private static Double chanceOverrideForTest;
	private static int triggerCount;

	private record Taunt(Mob target, long until, Map<UUID, UUID> previousTargets) {
		private Taunt(Mob target, long until) {
			this(target, until, new HashMap<>());
		}
	}

	private Betrayal() {
	}

	/** 是否佩戴并启用背叛。 */
	public static boolean wears(LivingEntity entity) {
		return entity != null && ReliquaryConfig.enableBetrayal()
				&& PlayerFlags.isDemon(entity)
				&& CurioHelper.wears(entity, SummyReliquary.BETRAYAL.get());
	}

	/** 服务端每 tick。 */
	public static void tickPlayer(ServerPlayer player) {
		UUID id = player.getUUID();
		ServerLevel level = player.serverLevel();
		long now = level.getGameTime();
		Taunt current = ACTIVE.get(id);
		if (current != null) {
			if (!wears(player)) {
				finish(player, current);
				return;
			}
			if (!validActiveTarget(player, current, now)) {
				finish(player, current);
				return;
			}
			if (BetrayalImmunity.isImmune(current.target())) {
				finish(player, current, true);
				return;
			}
			if (eximusShielded(current.target())) {
				finish(player, current);
				return;
			}
			forceTargets(player, current);
			if (now % 5L == 0L) {
				level.sendParticles(ParticleTypes.ANGRY_VILLAGER,
						current.target().getX(),
						current.target().getY() + current.target().getBbHeight() + 0.35D,
						current.target().getZ(), 1, 0.08D, 0.05D, 0.08D, 0.0D);
			}
			return;
		}
		if (!wears(player) || now < PlayerFlags.betrayalCooldownUntil(player)) {
			return;
		}
		double radius = ReliquaryConfig.betrayalRadius();
		var candidates = level.getEntitiesOfClass(Mob.class,
				player.getBoundingBox().inflate(radius),
				mob -> mob instanceof Enemy
						&& Godhead.isAuraTarget(player, mob)
						&& mob.distanceToSqr(player) <= radius * radius
						&& !eximusShielded(mob)
						&& !BetrayalImmunity.isImmune(mob));
		if (candidates.size() < ReliquaryConfig.betrayalMinEnemies()) {
			return;
		}
		double chance = chanceOverrideForTest != null
				? chanceOverrideForTest : ReliquaryConfig.betrayalChancePerTick();
		if (chance <= 0.0D) {
			return;
		}
		Mob chosen = null;
		double bestDistance = Double.MAX_VALUE;
		for (Mob candidate : candidates) {
			if (level.random.nextDouble() * 100.0D >= Math.min(100.0D, chance)) {
				continue;
			}
			double distance = candidate.distanceToSqr(player);
			if (distance < bestDistance) {
				bestDistance = distance;
				chosen = candidate;
			}
		}
		if (chosen == null) {
			return;
		}
		long until = now + ReliquaryConfig.betrayalTauntSeconds() * 20L;
		Taunt taunt = new Taunt(chosen, until);
		ACTIVE.put(id, taunt);
		updateTargetMarker(chosen);
		triggerCount++;
		forceTargets(player, taunt);
	}

	private static boolean validActiveTarget(ServerPlayer player, Taunt current, long now) {
		Mob target = current.target();
		return target != null
				&& now < current.until()
				&& target.isAlive()
				&& !target.isRemoved()
				&& target.level() == player.level()
				&& target instanceof Enemy
				&& Godhead.isAuraTarget(player, target);
	}

	private static void forceTargets(ServerPlayer player, Taunt taunt) {
		Mob target = taunt.target();
		restoreImmuneAttackers(player, taunt);
		double radius = ReliquaryConfig.betrayalRadius();
		ServerLevel level = player.serverLevel();
		for (Mob attacker : level.getEntitiesOfClass(Mob.class,
				player.getBoundingBox().inflate(radius),
				mob -> mob instanceof Enemy
						&& Godhead.isAuraTarget(player, mob)
						&& mob.distanceToSqr(player) <= radius * radius
						&& !eximusShielded(mob)
						&& !BetrayalImmunity.isImmune(mob))) {
			if (attacker == target) {
				continue;
			}
			UUID attackerId = attacker.getUUID();
			Taunt owner = CONTROLLED.putIfAbsent(attackerId, taunt);
			if (owner != null && owner != taunt) {
				continue;
			}
			if (owner == null) {
				LivingEntity previous = attacker.getTarget();
				taunt.previousTargets().put(attackerId, previous == null ? null : previous.getUUID());
			}
			attacker.setTarget(target);
			if (owner == null && attacker.getTarget() != target) {
				// 其他模组拦截了改目标，此轮没有取得实际控制。
				CONTROLLED.remove(attackerId, taunt);
				taunt.previousTargets().remove(attackerId);
			}
		}
	}

	private static void restoreImmuneAttackers(ServerPlayer player, Taunt taunt) {
		ServerLevel level = player.serverLevel();
		var controlled = taunt.previousTargets().keySet().iterator();
		while (controlled.hasNext()) {
			UUID attackerId = controlled.next();
			Entity entity = level.getEntity(attackerId);
			if (entity instanceof Mob attacker && BetrayalImmunity.isImmune(attacker)) {
				restoreForcedTarget(attacker, taunt);
				CONTROLLED.remove(attackerId, taunt);
				controlled.remove();
			}
		}
	}

	private static void restoreForcedTarget(Mob attacker, Taunt taunt) {
		if (attacker.getTarget() != taunt.target()) {
			return;
		}
		UUID previousId = taunt.previousTargets().get(attacker.getUUID());
		attacker.setTarget(resolvePreviousTarget(attacker, previousId));
	}

	private static LivingEntity resolvePreviousTarget(Mob attacker, UUID previousId) {
		if (previousId == null) {
			return null;
		}
		MinecraftServer server = attacker.getServer();
		if (server != null) {
			ServerPlayer player = server.getPlayerList().getPlayer(previousId);
			if (player != null && player.isAlive() && !player.isRemoved() && player.level() == attacker.level()) {
				return player;
			}
		}
		if (attacker.level() instanceof ServerLevel level) {
			Entity entity = level.getEntity(previousId);
			if (entity instanceof LivingEntity living
					&& living.isAlive()
					&& !living.isRemoved()
					&& living.level() == attacker.level()) {
				return living;
			}
		}
		return null;
	}

	private static boolean eximusShielded(Mob mob) {
		return mob.getPersistentData().getDouble(EXIMUS_SHIELD_TAG) > 0.0D;
	}

	/** 主动结束当前嘲讽并开始冷却。 */
	public static void endFor(ServerPlayer player) {
		if (player == null) {
			return;
		}
		Taunt current = ACTIVE.get(player.getUUID());
		if (current != null) {
			finish(player, current);
		}
	}

	private static void finish(ServerPlayer player, Taunt taunt) {
		finish(player, taunt, false);
	}

	private static void finish(ServerPlayer player, Taunt taunt, boolean restoreTargets) {
		if (restoreTargets) {
			restoreAllForcedTargets(player, taunt);
		}
		ACTIVE.remove(player.getUUID());
		Taunt next = updateTargetMarker(taunt.target());
		ServerLevel level = player.serverLevel();
		long now = level.getGameTime();
		for (var entry : taunt.previousTargets().entrySet()) {
			UUID attackerId = entry.getKey();
			if (!restoreTargets && next != null && now < next.until()
					&& taunt.target().level() == level && level.getEntity(attackerId) instanceof Mob attacker
					&& attacker.getTarget() == taunt.target()) {
				// 同靶的一轮仍在生效，交接时保留最初的目标记录。
				CONTROLLED.put(attackerId, next);
				next.previousTargets().put(attackerId, entry.getValue());
			} else {
				CONTROLLED.remove(attackerId, taunt);
			}
		}
		PlayerFlags.setBetrayalCooldownUntil(player,
				now + ReliquaryConfig.betrayalCooldownSeconds() * 20L);
	}

	private static void restoreAllForcedTargets(ServerPlayer player, Taunt taunt) {
		ServerLevel level = player.serverLevel();
		for (UUID attackerId : taunt.previousTargets().keySet()) {
			Entity entity = level.getEntity(attackerId);
			if (entity instanceof Mob attacker) {
				restoreForcedTarget(attacker, taunt);
			}
		}
	}

	private static Taunt updateTargetMarker(Mob target) {
		Taunt latest = null;
		for (Taunt active : ACTIVE.values()) {
			if (active.target() == target && (latest == null || active.until() > latest.until())) {
				latest = active;
			}
		}
		if (latest != null) {
			target.getPersistentData().putLong(TARGET_TAG, latest.until());
		} else {
			target.getPersistentData().remove(TARGET_TAG);
		}
		return latest;
	}

	public static void forget(ServerPlayer player) {
		endFor(player);
	}

	public static void clear() {
		for (Taunt taunt : ACTIVE.values()) {
			if (taunt.target() != null) {
				taunt.target().getPersistentData().remove(TARGET_TAG);
			}
		}
		ACTIVE.clear();
		CONTROLLED.clear();
		chanceOverrideForTest = null;
		triggerCount = 0;
	}

	public static void setChanceForTest(Double chancePercent) {
		chanceOverrideForTest = chancePercent;
	}

	public static Mob targetForTest(ServerPlayer player) {
		Taunt taunt = ACTIVE.get(player.getUUID());
		return taunt == null ? null : taunt.target();
	}

	public static long tauntUntilForTest(ServerPlayer player) {
		Taunt taunt = ACTIVE.get(player.getUUID());
		return taunt == null ? 0L : taunt.until();
	}

	public static int triggerCount() {
		return triggerCount;
	}
}
