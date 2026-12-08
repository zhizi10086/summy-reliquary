package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/** 维护独立于原版隐身的暗影状态，以及需要落盘的回隐限制。 */
public final class DemonShadow {
	public static final double RETREAT_RADIUS = 12.0D;
	private static final int RETREAT_TICKS = 40;
	private static final String RETREAT = "summy_reliquary_shadow_retreat";
	private static final String COOLDOWN = "cooldown";
	private static final String TARGET = "target";
	private static final String DIMENSION = "dimension";
	private static final String MIST_STOPPED = "mist_stopped";

	private DemonShadow() {
	}

	public enum Appearance {
		VISIBLE, ROBE, DASH
	}

	public interface State {
		Appearance summyReliquary$appearance();
		void summyReliquary$appearance(Appearance appearance);
		boolean summyReliquary$robeHidden();
		void summyReliquary$robeHidden(boolean hidden);
		int summyReliquary$retreatTarget();
		void summyReliquary$retreatTarget(int id);
		int summyReliquary$finishedRetreatTarget();
		void summyReliquary$finishRetreat(int id);
		boolean summyReliquary$retreatRestricted();
		void summyReliquary$retreatRestricted(boolean restricted);
	}

	public static boolean hidden(LivingEntity entity) {
		return appearance(entity) != Appearance.VISIBLE;
	}

	public static Appearance appearance(LivingEntity entity) {
		return entity instanceof State state ? state.summyReliquary$appearance() : Appearance.VISIBLE;
	}

	static boolean robeHidden(ServerPlayer player) {
		return ((State) player).summyReliquary$robeHidden() && eligible(player, able(player));
	}

	private static boolean able(ServerPlayer player) {
		return player.isAlive() && !HardcoreRevivalCompat.isKnockedOut(player);
	}

	private static boolean eligible(ServerPlayer player, boolean able) {
		return able && ReliquaryConfig.enableRobe() && PlayerFlags.isDemon(player)
				&& player.serverLevel().getMaxLocalRawBrightness(player.blockPosition()) <= ReliquaryConfig.robeShadowLight()
				&& CurioHelper.wears(player, SummyReliquary.CEREMONIAL_ROBES.get());
	}

	public static void tick(ServerPlayer player) {
		update(player, true);
	}

	public static void refresh(ServerPlayer player) {
		update(player, false);
	}

	private static void update(ServerPlayer player, boolean advanceCooldown) {
		State state = (State) player;
		boolean able = able(player);
		CompoundTag data = player.getPersistentData();
		CompoundTag retreat = data.getCompound(RETREAT);
		int remaining = retreat.getInt(COOLDOWN);
		if (able && advanceCooldown && remaining > 0) {
			retreat.putInt(COOLDOWN, --remaining);
		}
		LivingEntity target = null;
		if (retreat.hasUUID(TARGET)) {
			if (retreat.getString(DIMENSION).equals(player.level().dimension().location().toString())
					&& player.serverLevel().getEntity(retreat.getUUID(TARGET)) instanceof LivingEntity living
					&& living.isAlive() && !living.isRemoved()) {
				target = living;
			} else {
				retreat.remove(TARGET);
				retreat.remove(DIMENSION);
			}
		}
		boolean inCircle = false;
		if (target != null) {
			double dx = player.getX() - target.getX();
			double dz = player.getZ() - target.getZ();
			inCircle = dx * dx + dz * dz <= RETREAT_RADIUS * RETREAT_RADIUS;
		}
		// 第一次出圈就结束本次喷雾。折返仍受距离和冷却限制。
		if (able && target != null && !inCircle) {
			retreat.putBoolean(MIST_STOPPED, true);
		}
		boolean robe = eligible(player, able) && remaining == 0 && !inCircle;
		if (robe || (remaining == 0 && target == null)) {
			data.remove(RETREAT);
		}
		state.summyReliquary$retreatRestricted(able && target != null && !robe);
		if (target != null && retreat.getBoolean(MIST_STOPPED)) {
			state.summyReliquary$finishRetreat(target.getId());
		} else if (able && target != null) {
			state.summyReliquary$retreatTarget(target.getId());
		} else if (state.summyReliquary$retreatTarget() >= 0) {
			state.summyReliquary$retreatTarget(-1);
		}
		state.summyReliquary$robeHidden(robe);
		boolean wasHidden = hidden(player);
		Appearance appearance = Appearance.VISIBLE;
		if (able && ShadowDash.isActive(player)) {
			appearance = Appearance.DASH;
		} else if (robe) {
			appearance = Appearance.ROBE;
		}
		state.summyReliquary$appearance(appearance);
		if (appearance != Appearance.VISIBLE && !wasHidden) {
			for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0D))) {
				clearAggro(mob);
			}
		}
	}

	static void breakRobe(ServerPlayer player, LivingEntity target) {
		CompoundTag retreat = new CompoundTag();
		retreat.putInt(COOLDOWN, RETREAT_TICKS);
		((State) player).summyReliquary$retreatTarget(-1);
		if (target.isAlive() && !target.isRemoved() && target.level() == player.level()) {
			retreat.putUUID(TARGET, target.getUUID());
			retreat.putString(DIMENSION, target.level().dimension().location().toString());
		}
		player.getPersistentData().put(RETREAT, retreat);
		refresh(player);
	}

	public static void removeTarget(LivingEntity target) {
		if (!(target.level() instanceof ServerLevel level)) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			CompoundTag retreat = player.getPersistentData().getCompound(RETREAT);
			if (retreat.hasUUID(TARGET) && retreat.getUUID(TARGET).equals(target.getUUID())) {
				retreat.remove(TARGET);
				retreat.remove(DIMENSION);
				refresh(player);
			}
		}
	}

	/** 清理仇恨与战斗记忆，保留击杀和掉落使用的伤害归属。 */
	public static void clearAggro(Mob mob) {
		var brain = mob.getBrain();
		LivingEntity target = mob.getTarget();
		if (hidden(target)) {
			mob.setTarget(null);
			mob.getNavigation().stop();
			if (mob instanceof Warden warden) {
				warden.clearAnger(target);
			}
		}
		if (hidden(mob.getLastHurtByMob())) {
			mob.setLastHurtByMob(null);
		}
		if (mob instanceof NeutralMob neutral && neutral.getPersistentAngerTarget() != null
				&& mob.level() instanceof ServerLevel level
				&& level.getEntity(neutral.getPersistentAngerTarget()) instanceof Player angryAt && hidden(angryAt)) {
			neutral.setPersistentAngerTarget(null);
			neutral.setRemainingPersistentAngerTime(0);
		}
		if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)
				&& brain.getMemory(MemoryModuleType.ATTACK_TARGET).filter(DemonShadow::hidden).isPresent()) {
			brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
		}
		if (brain.checkMemory(MemoryModuleType.HURT_BY_ENTITY, MemoryStatus.VALUE_PRESENT)
				&& brain.getMemory(MemoryModuleType.HURT_BY_ENTITY).filter(DemonShadow::hidden).isPresent()) {
			brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
			brain.eraseMemory(MemoryModuleType.HURT_BY);
		}
		if (brain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.VALUE_PRESENT)
				&& mob.level() instanceof ServerLevel level
				&& brain.getMemory(MemoryModuleType.ANGRY_AT).map(level::getEntity)
						.filter(entity -> entity instanceof Player player && hidden(player)).isPresent()) {
			brain.eraseMemory(MemoryModuleType.ANGRY_AT);
		}
	}
}
