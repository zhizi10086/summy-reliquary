package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 厄咒之印：所有诅咒共用标记池。每个接收者在同一刻只承受范围内最高的一笔转移。
 */
public final class HexSeal {
	private static final double[] CAST_RING_FRACTIONS = {0.35D, 0.7D, 1.0D};
	private static final int[] CAST_RING_PARTICLES = {12, 20, 32};
	private static final int CAST_RAY_COUNT = 8;
	private static final int CAST_RAY_SAMPLES = 7;
	private static final ResourceKey<DamageType> TRANSFER_TYPE =
			ResourceKey.create(Registries.DAMAGE_TYPE, SummyReliquary.id("hex_transfer"));
	private static final Map<UUID, Long> MARKS = new HashMap<>();
	private static final Map<TransferOrigin, PendingTransfer> TRANSFERS = new HashMap<>();
	private static final Map<DamageContainer, TransferSample> SAMPLES = new IdentityHashMap<>();
	private static long nextTransferOrder;
	private static Boolean forcedProc;

	private HexSeal() {
	}

	public static boolean wears(LivingEntity entity) {
		return entity != null && ReliquaryConfig.enableHexSeal()
				&& CurioHelper.wears(entity, SummyReliquary.HEX_SEAL.get())
				&& !PlayerFlags.isDeathForm(entity);
	}

	/**
	 * 受诅咒目标受伤 +50%，并登记本 tick 的转移候选；不处理转移伤害自身。
	 */
	public static void onIncomingHurt(LivingIncomingDamageEvent event) {
		LivingEntity target = event.getEntity();
		if (event.isCanceled() || event.getAmount() <= 0.0F
				|| !(target.level() instanceof ServerLevel level) || !marked(target)) {
			return;
		}
		DamageSource source = event.getSource();
		// 2.3：裁决附伤不吃诅咒增伤，也不触发转移；转移伤害自身绝不递归。
		if (isSacredVerdict(source) || isHexTransfer(source)) {
			return;
		}
		double percent = ReliquaryConfig.hexSealDamageTakenPercent();
		event.setAmount((float) (event.getAmount() * (1.0D + percent / 100.0D)));
		double transfer = event.getAmount() * ReliquaryConfig.hexSealTransferPercent() / 100.0D;
		TransferOrigin origin = new TransferOrigin(level, target.getUUID(), target.position());
		// 先保留减伤前采样，等同一伤害流程通过盾挡和受击冷却后再登记。
		if (transfer > 0.0D) {
			SAMPLES.put(event.getContainer(), new TransferSample(origin, transfer, source));
		}
	}

	public static void confirmIncomingHurt(LivingDamageEvent.Pre event) {
		TransferSample sample = SAMPLES.remove(event.getContainer());
		if (sample != null && event.getNewDamage() > 0.0F) {
			registerTransfer(sample);
		}
	}

	private static void registerTransfer(TransferSample sample) {
		TRANSFERS.merge(sample.origin(), new PendingTransfer(sample.origin(), sample.amount(),
				sample.source(), nextTransferOrder++), HexSeal::strongerTransfer);
	}

	/** 普通玩家伤害可独立掷骰施加诅咒。 */
	public static void onOutgoingHurt(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || event.getAmount() <= 0.0F
				|| (HolyLightEffect.isDivine(event.getSource())
						&& !HolyLightEffect.isGoldenRazor(event.getSource()))) {
			return;
		}
		Entity entity = event.getSource().getEntity();
		if (!(entity instanceof ServerPlayer attacker) || attacker == event.getEntity() || !wears(attacker)) {
			return;
		}
		boolean proc = forcedProc != null ? forcedProc
				: attacker.getRandom().nextFloat() * 100.0F < ReliquaryConfig.hexSealProcChancePercent();
		if (proc) {
			applyMark(event.getEntity(), ReliquaryConfig.hexSealProcTicks());
		}
	}

	/** R：前方扇形内所有敌人施加 30 秒诅咒。 */
	public static boolean activate(ServerPlayer player) {
		if (!wears(player)) {
			return false;
		}
		Vec3 look = player.getLookAngle().normalize();
		double range = ReliquaryConfig.hexSealCastRange();
		double halfAngle = Math.toRadians(
				Math.max(1.0D, Math.min(360.0D, ReliquaryConfig.hexSealCastAngleDegrees())) / 2.0D);
		double cosine = Math.cos(halfAngle);
		List<LivingEntity> targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
				player.getBoundingBox().inflate(range),
				entity -> Godhead.isAuraTarget(player, entity) && entity.distanceTo(player) <= range
						&& normalizedOffset(player, entity).dot(look) >= cosine);
		for (LivingEntity target : targets) {
			applyMark(target, ReliquaryConfig.hexSealCastTicks());
		}
		drawCastCone(player, look, halfAngle, range);
		return true;
	}

	private static void drawCastCone(ServerPlayer player, Vec3 look, double halfAngle, double range) {
		Vec3 fallback = new Vec3(player.getDirection().getStepX(), 0.0D,
				player.getDirection().getStepZ());
		Vec3[] basis = castBasis(look, fallback);
		Vec3 forward = basis[0];
		Vec3 right = basis[1];
		Vec3 up = basis[2];
		Vec3 origin = player.getEyePosition();
		ServerLevel level = player.serverLevel();

		for (int ring = 0; ring < CAST_RING_FRACTIONS.length; ring++) {
			int count = CAST_RING_PARTICLES[ring];
			double distance = range * CAST_RING_FRACTIONS[ring];
			for (int index = 0; index < count; index++) {
				double phi = Math.PI * 2.0D * index / count;
				Vec3 point = coneBoundaryPointForTest(origin, forward, right, up,
						halfAngle, distance, phi);
				level.sendParticles(ring == CAST_RING_FRACTIONS.length - 1
								? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL,
						point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
			}
		}

		for (int ray = 0; ray < CAST_RAY_COUNT; ray++) {
			double phi = Math.PI * 2.0D * ray / CAST_RAY_COUNT;
			Vec3 direction = coneDirection(forward, right, up, halfAngle, phi);
			for (int sample = 1; sample <= CAST_RAY_SAMPLES; sample++) {
				double distance = 1.0D + (range - 1.0D) * sample / CAST_RAY_SAMPLES;
				Vec3 point = origin.add(direction.scale(distance));
				level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
						point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
			}
		}
	}

	public static Vec3[] castBasisForTest(Vec3 look, Vec3 fallbackHorizontal) {
		return castBasis(look, fallbackHorizontal);
	}

	public static Vec3 coneBoundaryPointForTest(Vec3 origin, Vec3 forward, Vec3 right, Vec3 up,
			double halfAngle, double distance, double phi) {
		return origin.add(coneDirection(forward, right, up, halfAngle, phi).scale(distance));
	}

	private static Vec3[] castBasis(Vec3 look, Vec3 fallbackHorizontal) {
		Vec3 forward = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, -1.0D) : look.normalize();
		Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
		if (right.lengthSqr() < 1.0E-8D) {
			Vec3 fallback = fallbackHorizontal.lengthSqr() < 1.0E-8D
					? new Vec3(1.0D, 0.0D, 0.0D) : fallbackHorizontal.normalize();
			right = forward.cross(fallback);
		}
		if (right.lengthSqr() < 1.0E-8D) {
			right = new Vec3(1.0D, 0.0D, 0.0D);
		}
		right = right.normalize();
		Vec3 up = right.cross(forward).normalize();
		return new Vec3[]{forward, right, up};
	}

	private static Vec3 coneDirection(Vec3 forward, Vec3 right, Vec3 up,
			double halfAngle, double phi) {
		Vec3 radial = right.scale(Math.cos(phi)).add(up.scale(Math.sin(phi))).normalize();
		double sin = Math.sin(halfAngle);
		if (sin < 1.0E-5D) {
			// 配置为 360° 时锥体边界退化；用完整正交基上的方向代替，仍能显示球形范围。
			return radial;
		}
		return forward.scale(Math.cos(halfAngle)).add(radial.scale(sin)).normalize();
	}

	/** 服务端 tick 末尾复用同一受击位置的查询，给每个接收者选出可达的最高一笔。 */
	public static void tickServer(MinecraftServer server) {
		synchronizeMarkers(server);
		// 没进入伤害确认阶段的样本已失效（例如被盾挡或受击冷却拒绝）。
		SAMPLES.clear();
		if (TRANSFERS.isEmpty()) {
			return;
		}
		Map<TransferOrigin, PendingTransfer> batch = new HashMap<>(TRANSFERS);
		TRANSFERS.clear();
		nextTransferOrder = 0;
		var damageType = server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
				.getHolder(TRANSFER_TYPE).orElse(null);
		if (damageType == null) {
			return;
		}
		double radius = ReliquaryConfig.hexSealTransferRadius();
		double radiusSquared = radius * radius;
		boolean includePlayers = ReliquaryConfig.hexSealPlayersReceiveTransferDamage();
		Map<LivingEntity, PendingTransfer> winners = new IdentityHashMap<>();
		for (Map.Entry<TransferOrigin, PendingTransfer> entry : batch.entrySet()) {
			TransferOrigin origin = entry.getKey();
			PendingTransfer transfer = entry.getValue();
			Vec3 center = origin.center();
			for (LivingEntity target : origin.level().getEntitiesOfClass(LivingEntity.class,
					new AABB(center, center).inflate(radius + 1.0E-6D),
					candidate -> candidate.isAlive() && !origin.target().equals(candidate.getUUID())
							&& (includePlayers || !(candidate instanceof Player))
							&& candidate.distanceToSqr(center) <= radiusSquared && marked(candidate))) {
				winners.merge(target, transfer, HexSeal::strongerTransfer);
			}
		}
		// 全部接收者先选定，避免本批转移引发的死亡传咒改变其余候选。
		for (Map.Entry<LivingEntity, PendingTransfer> entry : winners.entrySet()) {
			LivingEntity target = entry.getKey();
			PendingTransfer transfer = entry.getValue();
			if (!target.isAlive() || target.level() != transfer.origin().level()) {
				continue;
			}
			DamageSource original = transfer.source();
			DamageSource source = new DamageSource(damageType, original.getDirectEntity(), original.getEntity());
			target.invulnerableTime = 0;
			TrueDamageLimits.hurtWithoutKnockback(target, source, (float) transfer.amount());
		}
	}

	private static PendingTransfer strongerTransfer(PendingTransfer previous, PendingTransfer candidate) {
		if (candidate.amount() > previous.amount()
				|| (candidate.amount() == previous.amount() && candidate.order() < previous.order())) {
			return candidate;
		}
		return previous;
	}

	public static void onDeath(LivingEntity entity) {
		CovenantMarkerEffects.remove(entity, SummyReliquary.HEX_SEAL_EFFECT);
		Long until = MARKS.remove(entity.getUUID());
		if (until == null) {
			return;
		}
		long now = entity.level().getGameTime();
		int half = (int) ((until - now) / 2L);
		if (half < 20) {
			return;
		}
		double radius = ReliquaryConfig.hexSealSpreadRadius();
		for (LivingEntity nearby : entity.level().getEntitiesOfClass(LivingEntity.class,
				entity.getBoundingBox().inflate(radius),
				candidate -> candidate != entity && !(candidate instanceof Player)
						&& candidate.distanceTo(entity) <= radius)) {
			applyMark(nearby, half);
		}
	}

	public static boolean marked(LivingEntity entity) {
		return remainingTicks(entity) > 0;
	}

	public static int remainingTicks(LivingEntity entity) {
		if (entity == null) {
			return 0;
		}
		Long until = MARKS.get(entity.getUUID());
		return until == null ? 0 : (int) Math.max(0L, until - entity.level().getGameTime());
	}

	/** 实体加入世界时清掉重启遗留、但服务端已不存在的图标。 */
	public static void reconcileMarker(LivingEntity entity) {
		Long until = MARKS.get(entity.getUUID());
		if (until == null || until <= entity.level().getGameTime()) {
			CovenantMarkerEffects.remove(entity, SummyReliquary.HEX_SEAL_EFFECT);
			return;
		}
		CovenantMarkerEffects.mirror(entity, SummyReliquary.HEX_SEAL_EFFECT, until);
	}

	public static void clear() {
		MARKS.clear();
		TRANSFERS.clear();
		SAMPLES.clear();
		nextTransferOrder = 0;
		forcedProc = null;
	}

	public static void setForcedProcForTest(Boolean value) {
		forcedProc = value;
	}

	public static void applyMarkForTest(LivingEntity target, int ticks) {
		applyMark(target, ticks);
	}

	public static int pendingTransferCountForTest() {
		return TRANSFERS.size();
	}

	private static void applyMark(LivingEntity target, int ticks) {
		if (target == null || !target.isAlive() || ticks <= 0) {
			return;
		}
		long until = target.level().getGameTime() + ticks;
		long merged = MARKS.merge(target.getUUID(), until, Math::max);
		CovenantMarkerEffects.mirror(target, SummyReliquary.HEX_SEAL_EFFECT, merged);
	}

	private static void synchronizeMarkers(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		MARKS.entrySet().removeIf(entry -> {
			LivingEntity target = CovenantMarkerEffects.findEntity(server, entry.getKey());
			if (entry.getValue() <= now) {
				CovenantMarkerEffects.remove(target, SummyReliquary.HEX_SEAL_EFFECT);
				return true;
			}
			if (target != null && target.isAlive()) {
				CovenantMarkerEffects.mirror(target, SummyReliquary.HEX_SEAL_EFFECT, entry.getValue());
			}
			return false;
		});
	}

	private static Vec3 normalizedOffset(ServerPlayer player, LivingEntity target) {
		Vec3 offset = target.getEyePosition().subtract(player.getEyePosition());
		return offset.lengthSqr() < 1.0E-6D ? Vec3.ZERO : offset.normalize();
	}

	private static boolean isSacredVerdict(DamageSource source) {
		return HolyLightEffect.isSacredVerdictDamage(source);
	}

	private static boolean isHexTransfer(DamageSource source) {
		return source != null && source.is(TRANSFER_TYPE);
	}

	private record TransferOrigin(ServerLevel level, UUID target, Vec3 center) {
	}

	private record TransferSample(TransferOrigin origin, double amount, DamageSource source) {
	}

	private record PendingTransfer(TransferOrigin origin, double amount, DamageSource source,
			long order) {
	}
}
