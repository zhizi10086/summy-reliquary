package com.summy.reliquary.effect;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryConfig;
import com.summy.reliquary.net.DivineBarrierMessage;
import com.summy.reliquary.net.ReliquaryNetworking;
import com.summy.reliquary.util.CurioHelper;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 神圣干预：减伤后、吸收前的反伤，以及固定在空间中的不可破坏屏障。
 */
public final class DivineIntervention {
	public static final String PROJECTILE_BOOST_TAG = "summy_reliquary_divine_intervention_boosts";
	private static final int PROJECTILE_RECONCILE_TICKS = 20;
	private static final int VISUAL_RANGE = 96;
	private static final List<Barrier> BARRIERS = new ArrayList<>();
	/** 只为有屏障的维度维护投射物 UUID，避免每 tick 扫描普通实体。 */
	private static final Map<ServerLevel, ProjectileIndex> PROJECTILE_INDEXES = new HashMap<>();
	private static long nextBarrierId;
	private static int projectileSeedScans;
	private static int projectileReconcileScans;

	private DivineIntervention() {
	}

	public static boolean wears(LivingEntity entity) {
		return entity != null && ReliquaryConfig.enableDivineIntervention()
				&& CurioHelper.wears(entity, SummyReliquary.DIVINE_INTERVENTION.get())
				&& !PlayerFlags.isDeathForm(entity);
	}

	/** R：沿完整视线方向展开固定屏障。 */
	public static boolean activate(ServerPlayer player) {
		if (!wears(player)) {
			return false;
		}
		Vec3[] basis = barrierBasis(player.getLookAngle(), player.getYRot());
		Vec3 normal = basis[0];
		Vec3 right = basis[1];
		Vec3 up = basis[2];
		double halfWidth = ReliquaryConfig.divineInterventionBarrierWidth() / 2.0D;
		double halfHeight = ReliquaryConfig.divineInterventionBarrierHeight() / 2.0D;
		double distance = ReliquaryConfig.divineInterventionBarrierDistance();
		Vec3 center = new Vec3(player.getX(), player.getY() + player.getBbHeight() / 2.0D, player.getZ())
				.add(normal.scale(distance));
		ServerLevel level = player.serverLevel();
		long start = level.getGameTime();
		DivineBarrierShape shape = new DivineBarrierShape(center, normal, right, up,
				halfWidth, halfHeight, DivineBarrierShape.curvature(halfWidth, distance));
		Barrier barrier = new Barrier(++nextBarrierId, level, player.getUUID(), shape, start,
				start + ReliquaryConfig.divineInterventionBarrierTicks());
		ReliquarySounds.play(level, center, ReliquarySounds.BARRIER_OPEN.get(), 1.0F);
		BARRIERS.add(barrier);
		updateViewers(barrier, start);
		ensureProjectileIndex(player.serverLevel());
		releaseUnusedProjectileIndexes();
		return true;
	}

	/** 受击反伤：基数取护甲 / 抗性 / 保护之后、吸收与魂心黑心之前。 */
	public static void onIncomingHurt(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || event.getAmount() <= 0.0F
				|| !(event.getEntity() instanceof ServerPlayer player) || !wears(player)) {
			return;
		}
		if (HolyLightEffect.isCovenantEffect(event.getSource())) {
			return;
		}
		Entity attackerEntity = event.getSource().getEntity();
		if (!(attackerEntity instanceof LivingEntity attacker) || attacker == player) {
			return;
		}
		float base = DamageEstimate.beforeAbsorption(player, event.getSource(), event.getAmount());
		float reflected = (float) (base * ReliquaryConfig.divineInterventionReflectPercent() / 100.0D);
		if (reflected <= 0.0F) {
			return;
		}
		TrueDamageLimits.hurt(attacker, reflectSource(player.serverLevel(), player), reflected);
	}

	/** 玩家投射物穿过屏障后只提升本次命中的原版伤害，不进入任何增伤名单。 */
	public static void onProjectileHurt(LivingIncomingDamageEvent event) {
		if (event.isCanceled() || event.getAmount() <= 0.0F || event.getSource().getDirectEntity() == null) {
			return;
		}
		var data = event.getSource().getDirectEntity().getPersistentData();
		int boosts = data.getInt(PROJECTILE_BOOST_TAG);
		if (boosts <= 0) {
			return;
		}
		double percent = ReliquaryConfig.divineInterventionProjectileDamagePercent();
		event.setAmount((float) (event.getAmount()
				* Math.pow(1.0D + percent / 100.0D, boosts)));
	}

	public static void tickServer(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		BARRIERS.removeIf(barrier -> barrier.endTick() <= now);
		releaseUnusedProjectileIndexes();
		if (BARRIERS.isEmpty()) {
			return;
		}
		Map<ServerLevel, List<Barrier>> barriersByLevel = new HashMap<>();
		for (Barrier barrier : BARRIERS) {
			barriersByLevel.computeIfAbsent(barrier.level(), ignored -> new ArrayList<>()).add(barrier);
			updateViewers(barrier, now);
		}
		for (Map.Entry<ServerLevel, List<Barrier>> entry : barriersByLevel.entrySet()) {
			ServerLevel level = entry.getKey();
			List<Barrier> barriers = entry.getValue();
			ProjectileIndex index = ensureProjectileIndex(level);
			if (now - index.lastReconcileTick >= PROJECTILE_RECONCILE_TICKS) {
				reconcileProjectiles(level, index);
			}
			for (UUID projectileId : List.copyOf(index.projectileIds)) {
				Entity entity = level.getEntity(projectileId);
				if (!(entity instanceof Projectile projectile) || !projectile.isAlive()) {
					index.projectileIds.remove(projectileId);
					continue;
				}
				Vec3 previous = new Vec3(projectile.xo, projectile.yo, projectile.zo);
				if (processProjectile(projectile, barriers, previous, projectile.position())) {
					index.projectileIds.remove(projectileId);
				}
			}
		}
	}

	/** 同一刻内已经命中实体或方块的投射物，在原版处理碰撞前检查这一段。 */
	public static boolean blockProjectileImpact(Projectile projectile, Vec3 hit) {
		if (!(projectile.level() instanceof ServerLevel level) || !PROJECTILE_INDEXES.containsKey(level)) {
			return false;
		}
		return processProjectile(projectile, BARRIERS, projectile.position(), hit);
	}

	private static boolean processProjectile(Projectile projectile, List<Barrier> barriers, Vec3 from, Vec3 to) {
		boolean friendly = projectile.getOwner() instanceof Player;
		Barrier firstBarrier = null;
		DivineBarrierShape.Hit firstHit = null;
		UUID projectileId = projectile.getUUID();
		for (Barrier barrier : barriers) {
			if (barrier.level() != projectile.level() || barrier.endTick() <= barrier.level().getGameTime()
					|| (friendly && barrier.boosted().contains(projectileId))) {
				continue;
			}
			DivineBarrierShape.Hit hit = barrier.shape().intersection(from, to);
			if (hit == null) {
				continue;
			}
			if (friendly) {
				barrier.boosted().add(projectileId);
				var data = projectile.getPersistentData();
				data.putInt(PROJECTILE_BOOST_TAG, data.getInt(PROJECTILE_BOOST_TAG) + 1);
				feedback(barrier, hit, DivineBarrierMessage.Kind.BOOST);
			} else if (firstHit == null || hit.along() < firstHit.along()) {
				firstBarrier = barrier;
				firstHit = hit;
			}
		}
		if (firstBarrier == null) {
			return false;
		}
		projectile.discard();
		feedback(firstBarrier, firstHit, DivineBarrierMessage.Kind.BLOCK);
		return true;
	}

	/** 投射物加入世界：只有该维度已有屏障索引时才登记。 */
	public static void onProjectileJoin(EntityJoinLevelEvent event) {
		if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)
				|| !(event.getEntity() instanceof Projectile projectile)) {
			return;
		}
		ProjectileIndex index = PROJECTILE_INDEXES.get(level);
		if (index != null) {
			index.projectileIds.add(projectile.getUUID());
		}
	}

	/** 投射物离开世界：立即从索引删除，避免等待低频对账。 */
	public static void onProjectileLeave(EntityLeaveLevelEvent event) {
		if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)
				|| !(event.getEntity() instanceof Projectile projectile)) {
			return;
		}
		ProjectileIndex index = PROJECTILE_INDEXES.get(level);
		if (index != null) {
			index.projectileIds.remove(projectile.getUUID());
		}
	}

	/** 爆炸中心到方块 / 实体中心的射线被任一屏障截断时，该目标不再受影响。 */
	public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
		Explosion explosion = event.getExplosion();
		ServerLevel level = (ServerLevel) event.getLevel();
		Vec3 origin = explosion.center();
		if (!PROJECTILE_INDEXES.containsKey(level)) {
			return;
		}
		Map<Long, BlockedRay> impacts = new HashMap<>();
		event.getAffectedBlocks().removeIf(block -> blocked(level, origin, Vec3.atCenterOf(block), impacts));
		event.getAffectedEntities().removeIf(entity -> blocked(level, origin,
				entity.getBoundingBox().getCenter(), impacts));
		impacts.values().forEach(ray -> feedback(ray.barrier(), ray.hit(), DivineBarrierMessage.Kind.BLOCK));
	}

	public static void forget(ServerPlayer player) {
		if (player != null) {
			removeOwnerBarrier(player.getUUID());
			releaseUnusedProjectileIndexes();
		}
	}

	private static void removeOwnerBarrier(UUID owner) {
		BARRIERS.removeIf(barrier -> {
			if (!barrier.owner().equals(owner)) return false;
			broadcast(barrier, DivineBarrierMessage.stop(barrier.id()));
			return true;
		});
	}

	public static void clear() {
		BARRIERS.clear();
		PROJECTILE_INDEXES.clear();
		projectileSeedScans = 0;
		projectileReconcileScans = 0;
	}

	private static ProjectileIndex ensureProjectileIndex(ServerLevel level) {
		ProjectileIndex existing = PROJECTILE_INDEXES.get(level);
		if (existing != null) {
			return existing;
		}
		ProjectileIndex index = new ProjectileIndex(level.getGameTime());
		PROJECTILE_INDEXES.put(level, index);
		projectileSeedScans++;
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof Projectile projectile && projectile.isAlive()) {
				index.projectileIds.add(projectile.getUUID());
			}
		}
		return index;
	}

	private static void reconcileProjectiles(ServerLevel level, ProjectileIndex index) {
		projectileReconcileScans++;
		index.lastReconcileTick = level.getGameTime();
		Set<UUID> found = new HashSet<>();
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof Projectile projectile && projectile.isAlive()) {
				found.add(projectile.getUUID());
			}
		}
		index.projectileIds.retainAll(found);
		index.projectileIds.addAll(found);
	}

	private static void releaseUnusedProjectileIndexes() {
		PROJECTILE_INDEXES.keySet().removeIf(level -> BARRIERS.stream()
				.noneMatch(barrier -> barrier.level() == level));
	}

	public static int indexedProjectileCountForTest(ServerLevel level) {
		ProjectileIndex index = PROJECTILE_INDEXES.get(level);
		return index == null ? 0 : index.projectileIds.size();
	}

	public static int projectileSeedScanCountForTest() {
		return projectileSeedScans;
	}

	public static int projectileReconcileScanCountForTest() {
		return projectileReconcileScans;
	}

	public static void reconcileProjectileIndexForTest(ServerLevel level) {
		ProjectileIndex index = PROJECTILE_INDEXES.get(level);
		if (index != null) {
			reconcileProjectiles(level, index);
		}
	}

	public static int barrierCount() {
		return BARRIERS.size();
	}

	/** 自检：完整视线方向下的屏障正交基。 */
	public static Vec3[] barrierBasisForTest(Vec3 look, float yRot) {
		return barrierBasis(look, yRot);
	}

	/** 自检：当前玩家屏障的法线。 */
	public static Vec3 barrierNormalForTest(ServerPlayer player) {
		for (Barrier barrier : BARRIERS) {
			if (barrier.owner().equals(player.getUUID())) {
				return barrier.shape().normal();
			}
		}
		return Vec3.ZERO;
	}

	/** 自检：当前玩家屏障的中心。 */
	public static Vec3 barrierCenterForTest(ServerPlayer player) {
		for (Barrier barrier : BARRIERS) {
			if (barrier.owner().equals(player.getUUID())) {
				return barrier.shape().center();
			}
		}
		return Vec3.ZERO;
	}

	/** 自检：用指定三维正交基验证线段与圆角曲面的相交。 */
	public static boolean barrierSegmentHitsForTest(Vec3 center, Vec3 normal, Vec3 right, Vec3 up,
			double halfWidth, double halfHeight, Vec3 from, Vec3 to) {
		return new DivineBarrierShape(center, normal, right, up, halfWidth, halfHeight,
				DivineBarrierShape.curvature(halfWidth, 1.0D)).intersection(from, to) != null;
	}

	private static boolean blocked(ServerLevel level, Vec3 from, Vec3 to, Map<Long, BlockedRay> impacts) {
		Barrier firstBarrier = null;
		DivineBarrierShape.Hit firstHit = null;
		for (Barrier barrier : BARRIERS) {
			if (barrier.level() != level || barrier.endTick() <= level.getGameTime()) {
				continue;
			}
			DivineBarrierShape.Hit hit = barrier.shape().intersection(from, to);
			if (hit != null && (firstHit == null || hit.along() < firstHit.along())) {
				firstBarrier = barrier;
				firstHit = hit;
			}
		}
		if (firstBarrier == null) {
			return false;
		}
		// 每次爆炸在每道屏障上只留一个反馈点，取最靠近爆心的实际交点。
		BlockedRay ray = new BlockedRay(firstBarrier, firstHit, firstHit.point().distanceToSqr(from));
		impacts.merge(firstBarrier.id(), ray, (previous, next) ->
				previous.distanceSquared() <= next.distanceSquared() ? previous : next);
		return true;
	}

	private static Vec3[] barrierBasis(Vec3 look, float yRot) {
		Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
		if (horizontal.lengthSqr() < 1.0E-8D) {
			double yaw = Math.toRadians(yRot);
			horizontal = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
		}
		horizontal = horizontal.normalize();
		Vec3 normal = look.lengthSqr() < 1.0E-8D ? horizontal : look.normalize();
		Vec3 right = normal.cross(new Vec3(0.0D, 1.0D, 0.0D));
		if (right.lengthSqr() < 1.0E-8D) {
			right = normal.cross(horizontal);
		}
		if (right.lengthSqr() < 1.0E-8D) {
			right = new Vec3(1.0D, 0.0D, 0.0D);
		}
		right = right.normalize();
		Vec3 up = right.cross(normal).normalize();
		return new Vec3[]{normal, right, up};
	}

	private static void updateViewers(Barrier barrier, long now) {
		barrier.viewers().removeIf(id -> {
			ServerPlayer player = barrier.level().getServer().getPlayerList().getPlayer(id);
			return player == null || player.serverLevel() != barrier.level()
					|| player.distanceToSqr(barrier.shape().center()) > VISUAL_RANGE * VISUAL_RANGE;
		});
		for (ServerPlayer player : barrier.level().players()) {
			if (player.connection != null && player.distanceToSqr(barrier.shape().center()) <= VISUAL_RANGE * VISUAL_RANGE
					&& barrier.viewers().add(player.getUUID())) {
				ReliquaryNetworking.sendDivineBarrier(player, DivineBarrierMessage.show(barrier.id(),
						barrier.owner(), barrier.shape(), (int) (now - barrier.startTick()),
						(int) (barrier.endTick() - now)));
			}
		}
	}

	private static void feedback(Barrier barrier, DivineBarrierShape.Hit hit, DivineBarrierMessage.Kind kind) {
		broadcast(barrier, DivineBarrierMessage.hit(barrier.id(), kind, hit.horizontal(), hit.vertical()));
	}

	private static void broadcast(Barrier barrier, DivineBarrierMessage message) {
		for (ServerPlayer player : barrier.level().players()) {
			if (barrier.viewers().contains(player.getUUID())) {
				ReliquaryNetworking.sendDivineBarrier(player, message);
			}
		}
	}

	private static DamageSource reflectSource(ServerLevel level, ServerPlayer player) {
		var registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
		ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE,
				SummyReliquary.id("divine_intervention_reflect"));
		var holder = registry.getHolder(key).orElse(null);
		return holder == null ? level.damageSources().magic()
				: new DamageSource(holder, player, player);
	}

	private record Barrier(long id, ServerLevel level, UUID owner, DivineBarrierShape shape,
			long startTick, long endTick, Set<UUID> boosted, Set<UUID> viewers) {
		private Barrier(long id, ServerLevel level, UUID owner, DivineBarrierShape shape,
				long startTick, long endTick) {
			this(id, level, owner, shape, startTick, endTick, new HashSet<>(), new HashSet<>());
		}
	}

	private record BlockedRay(Barrier barrier, DivineBarrierShape.Hit hit, double distanceSquared) {
	}

	private static final class ProjectileIndex {
		private final Set<UUID> projectileIds = new HashSet<>();
		private long lastReconcileTick;

		private ProjectileIndex(long lastReconcileTick) {
			this.lastReconcileTick = lastReconcileTick;
		}
	}
}
