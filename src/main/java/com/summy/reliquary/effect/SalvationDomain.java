package com.summy.reliquary.effect;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.net.HolyLightMessage;
import com.summy.reliquary.net.HolyLightMessage.Phase;
import com.summy.reliquary.net.ReliquaryNetworking;
import com.summy.reliquary.sin.SinManager;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 救恩独立累计目标的领域停留时间，并在完成当刻结算伤害。 */
public final class SalvationDomain {
	private static final String TARGETABLE = "salvation_targetable";
	private static final int SNAPSHOT_INTERVAL = 4;
	private static final Map<UUID, Map<UUID, Lock>> LOCKS = new HashMap<>();
	private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

	/** 同步实际领域半径，零表示当前未佩戴救恩。 */
	public interface RangeState {
		float summyReliquary$salvationRadius();
		void summyReliquary$salvationRadius(float radius);
	}

	private SalvationDomain() {}

	public static void tickServer(MinecraftServer server) {
		long now = server.getTickCount();
		COOLDOWN.values().removeIf(end -> end <= now);
		for (ServerPlayer caster : server.getPlayerList().getPlayers()) {
			if (!CurioHelper.wears(caster, SummyReliquary.SALVATION.get())) {
				forget(caster);
				continue;
			}
			ServerLevel level = caster.serverLevel();
			double radius = radiusFor(caster);
			((RangeState) caster).summyReliquary$salvationRadius((float) radius);
			int duration = Math.max(1, (int) Math.round(ReliquaryConfig.salvationLockSeconds() * 20.0D));
			Map<UUID, Lock> locks = LOCKS.computeIfAbsent(caster.getUUID(), id -> new HashMap<>());
			Set<UUID> seen = new HashSet<>();
			for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
					caster.getBoundingBox().inflate(radius + 1.0D), entity -> canJudge(caster, entity))) {
				if (target.distanceTo(caster) > radius) continue;
				UUID id = target.getUUID();
				seen.add(id);
				Lock lock = locks.get(id);
				if (lock != null && lock.target != target) {
					lock.cancel();
					locks.remove(id);
					lock = null;
				}
				if (COOLDOWN.containsKey(id)) {
					if (lock != null) lock.cancel();
					continue;
				}
				if (lock == null) {
					lock = new Lock(level, target);
					locks.put(id, lock);
					lock.duration = duration;
					lock.sync();
				}
				lock.progress++;
				lock.duration = duration;
				if (!lock.gathered && lock.progress >= Math.max(1, duration - 5) && lock.progress < duration) {
					lock.gathered = true;
					ReliquarySounds.play(level, HolyLightVisuals.feet(target).add(0, HolyLightVisuals.TOP_LIFT
							+ target.getBoundingBox().getYsize(), 0), ReliquarySounds.SALVATION_GATHER.get(), 0.65F);
				}
				if (lock.progress >= duration) {
					locks.remove(id);
					COOLDOWN.put(id, now + Math.max(1, (int) Math.round(ReliquaryConfig.salvationCooldownSeconds() * 20.0D)));
					ReliquarySounds.play(level, HolyLightVisuals.feet(target), ReliquarySounds.HOLY_STRIKE.get(), 1.0F);
					HolyLightVisuals.broadcast(level, lock.message(Phase.SALVATION));
					judge(caster, target);
				} else {
					lock.sync();
				}
			}
			locks.entrySet().removeIf(entry -> {
				if (seen.contains(entry.getKey())) return false;
				entry.getValue().cancel();
				return true;
			});
		}
	}

	private static boolean canJudge(ServerPlayer caster, LivingEntity target) {
		if (target == caster || !target.isAlive()) return false;
		if (target instanceof Player) return isTargetable(target);
		return DummySupport.isTargetDummy(target) || target instanceof Enemy;
	}

	/** 领域半径同时供服务端判定和物品提示使用。 */
	public static double radiusFor(LivingEntity player) {
		if (Godhead.active(player)) return Godhead.salvationRadius(player);
		if (CurioHelper.wears(player, SummyReliquary.FINAL_REVELATION.get())) {
			return ReliquaryConfig.salvationExtendedRadius();
		}
		return ReliquaryConfig.salvationRadius();
	}

	private static void judge(ServerPlayer caster, LivingEntity target) {
		float damage = ReliquaryConfig.salvationDamage();
		float pool = target.getAbsorptionAmount();
		float absorbed = Math.min(pool, damage);
		if (absorbed > 0.0F) target.setAbsorptionAmount(pool - absorbed);
		float remaining = damage - absorbed;
		if (remaining > 0.0F) {
			RevelationBeam.applyRevelationDamage(caster.serverLevel(), caster, target, remaining);
		}
	}

	/** 当刻取消该施法者的可见锁定。 */
	public static void forget(ServerPlayer player) {
		((RangeState) player).summyReliquary$salvationRadius(0.0F);
		var locks = LOCKS.remove(player.getUUID());
		if (locks != null) locks.values().forEach(Lock::cancel);
	}

	public static void clear() {
		LOCKS.clear();
		COOLDOWN.clear();
	}

	public static boolean isTargetable(LivingEntity entity) {
		return entity.getPersistentData().getCompound(SinManager.ROOT).getBoolean(TARGETABLE);
	}

	public static void setTargetable(ServerPlayer player, boolean value) {
		SinManager.mutableRoot(player).putBoolean(TARGETABLE, value);
	}

	private static final class Lock {
		private final ServerLevel level;
		private final LivingEntity target;
		private final Set<ServerPlayer> viewers = new HashSet<>();
		private long id = HolyLightVisuals.nextId();
		private int progress;
		private boolean gathered;
		private int duration;
		private int lastSnapshot = -1;

		private Lock(ServerLevel level, LivingEntity target) {
			this.level = level;
			this.target = target;
		}

		private HolyLightMessage message(Phase phase) {
			Vec3 bottom = target.position();
			Vec3 top = new Vec3(bottom.x, target.getBoundingBox().maxY + HolyLightVisuals.TOP_LIFT, bottom.z);
			return new HolyLightMessage(id, phase, level.dimension().location(), target.getId(), target.getUUID(),
					top, bottom, progress, duration);
		}

		private void sync() {
			boolean refresh = lastSnapshot < 0 || progress - lastSnapshot >= SNAPSHOT_INTERVAL;
			HolyLightMessage snapshot = message(Phase.LOCK);
			viewers.removeIf(viewer -> {
				if (HolyLightVisuals.canSee(viewer, level, snapshot.to())) return false;
				if (!viewer.isRemoved() && viewer.serverLevel() == level) {
					ReliquaryNetworking.sendHolyLight(viewer, message(Phase.CANCEL));
				}
				return true;
			});
			for (ServerPlayer viewer : level.players()) {
				if (HolyLightVisuals.canSee(viewer, level, snapshot.to()) && (viewers.add(viewer) || refresh)) {
					ReliquaryNetworking.sendHolyLight(viewer, snapshot);
				}
			}
			if (refresh) lastSnapshot = progress;
		}

		private void cancel() {
			if (lastSnapshot < 0) return;
			HolyLightMessage stopped = message(Phase.CANCEL);
			for (ServerPlayer viewer : viewers) {
				if (!viewer.isRemoved() && viewer.serverLevel() == level) {
					ReliquaryNetworking.sendHolyLight(viewer, stopped);
				}
			}
			viewers.clear();
			id = HolyLightVisuals.nextId();
			lastSnapshot = -1;
		}
	}
}
