package com.summy.reliquary.effect;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.util.CurioHelper;
import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.net.HexSealCastMessage;
import com.summy.reliquary.net.HexSealCastMessage.Phase;
import com.summy.reliquary.net.ReliquaryNetworking;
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
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 厄咒之印：所有诅咒共用标记池。每个接收者在同一刻只承受范围内最高的一笔转移。
 */
public final class HexSeal {
	// 预览的 5 个动画刻按通过的 0.6 倍节奏换算为 8 个游戏刻。
	public static final int CAST_WINDUP_TICKS = 8;
	private static final Map<UUID, PendingCast> CASTS = new HashMap<>();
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

	/** R 键开始前摇，爆发时取当前眼位与朝向。 */
	public static boolean activate(ServerPlayer player) {
		if (!player.isAlive() || HardcoreRevivalCompat.isKnockedOut(player) || !wears(player)
				|| CASTS.containsKey(player.getUUID())) {
			return false;
		}
		ServerLevel level = player.serverLevel();
		var cast = new PendingCast(player, level, level.getGameTime(),
				Math.toRadians(ReliquaryConfig.hexSealCastAngleDegrees() / 2.0D), ReliquaryConfig.hexSealCastRange());
		CASTS.put(player.getUUID(), cast);
		ReliquarySounds.play(level, player.getEyePosition(), ReliquarySounds.HEX_CHARGE.get(), 1.0F);
		broadcastCast(cast, Phase.WINDUP, Set.of());
		return true;
	}

	private static void tickCasts(MinecraftServer server) {
		var iterator = CASTS.values().iterator();
		while (iterator.hasNext()) {
			PendingCast cast = iterator.next();
			ServerPlayer player = cast.player();
			if (server.getPlayerList().getPlayer(player.getUUID()) != player || player.level() != cast.level()
					|| !player.isAlive() || HardcoreRevivalCompat.isKnockedOut(player) || !wears(player)) {
				iterator.remove();
				broadcastCast(cast, Phase.CANCEL, Set.of());
				continue;
			}
			if (cast.level().getGameTime() - cast.start() < CAST_WINDUP_TICKS) {
				continue;
			}
			iterator.remove();
			Vec3 look = player.getLookAngle().normalize();
			double cosine = Math.cos(cast.halfAngle());
			List<LivingEntity> targets = cast.level().getEntitiesOfClass(LivingEntity.class,
					player.getBoundingBox().inflate(cast.range()),
					target -> Godhead.isAuraTarget(player, target) && target.distanceTo(player) <= cast.range()
							&& normalizedOffset(player, target).dot(look) >= cosine);
			Set<UUID> hits = new HashSet<>();
			for (LivingEntity target : targets) {
				applyMark(target, ReliquaryConfig.hexSealCastTicks());
				if (target instanceof ServerPlayer victim) {
					hits.add(victim.getUUID());
				}
			}
			ReliquarySounds.play(cast.level(), player.getEyePosition(), ReliquarySounds.HEX_BURST.get(), 1.2F);
			broadcastCast(cast, Phase.BURST, hits);
		}
	}

	private static void broadcastCast(PendingCast cast, Phase phase, Set<UUID> hits) {
		ServerPlayer player = cast.player();
		Vec3 origin = player.getEyePosition();
		Vec3 axis = player.getLookAngle().normalize();
		double visible = cast.range() + 64.0D;
		for (ServerPlayer observer : cast.level().players()) {
			if (phase == Phase.CANCEL || observer == player || observer.distanceToSqr(origin) <= visible * visible) {
				ReliquaryNetworking.sendHexSealCast(observer, new HexSealCastMessage(player.getId(), cast.start(),
						phase, origin, axis, (float) cast.halfAngle(), (float) cast.range(), hits.contains(observer.getUUID())));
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
		tickCasts(server);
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
		CASTS.clear();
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

	private record PendingCast(ServerPlayer player, ServerLevel level, long start, double halfAngle, double range) {
	}

	private record TransferOrigin(ServerLevel level, UUID target, Vec3 center) {
	}

	private record TransferSample(TransferOrigin origin, double amount, DamageSource source) {
	}

	private record PendingTransfer(TransferOrigin origin, double amount, DamageSource source,
			long order) {
	}
}
