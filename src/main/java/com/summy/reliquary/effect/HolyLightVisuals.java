package com.summy.reliquary.effect;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.net.HolyLightMessage;
import com.summy.reliquary.net.ReliquaryNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** 发给同维度附近观察者的落光坐标。 */
public final class HolyLightVisuals {
	public static final double TOP_LIFT = 7.0;
	private static final double VIEW_DISTANCE_SQUARED = 96.0 * 96.0;
	private static long nextId;

	private HolyLightVisuals() {}

	static long nextId() {
		return ++nextId;
	}

	static boolean canSee(ServerPlayer viewer, ServerLevel level, Vec3 point) {
		return viewer.serverLevel() == level && !viewer.isRemoved()
				&& viewer.distanceToSqr(point) <= VIEW_DISTANCE_SQUARED;
	}

	static void broadcast(ServerLevel level, HolyLightMessage message) {
		for (ServerPlayer viewer : level.players()) {
			if (canSee(viewer, level, message.to())) ReliquaryNetworking.sendHolyLight(viewer, message);
		}
	}

	static void strike(ServerLevel level, LivingEntity target, Vec3 from, Vec3 to) {
		ReliquarySounds.play(level, to, ReliquarySounds.HOLY_STRIKE.get(), 1.0F);
		broadcast(level, new HolyLightMessage(nextId(), HolyLightMessage.Phase.HOLY, level.dimension().location(),
				target == null ? -1 : target.getId(), target == null ? null : target.getUUID(), from, to, 0, 0));
	}

	/** 投枪圣光使用撞击时的脚底快照，避免直击后追踪已经位移的实体。 */
	public static void spearImpact(ServerLevel level, Vec3 point, double height) {
		strike(level, null, point.add(0, TOP_LIFT + height, 0), point);
	}

	public static Vec3 feet(LivingEntity target) {
		return new Vec3(target.getX(), target.getBoundingBox().minY, target.getZ());
	}
}
