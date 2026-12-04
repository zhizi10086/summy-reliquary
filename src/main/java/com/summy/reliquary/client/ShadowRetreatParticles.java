package com.summy.reliquary.client;

import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** 撤离圈随目标移动，在回隐或目标消失时移除整圈。 */
final class ShadowRetreatParticles {
	private static final int POINTS = 48;
	private static final List<Particle> particles = new ArrayList<>(POINTS);
	private static LivingEntity center;

	private ShadowRetreatParticles() {
	}

	static void tick() {
		Minecraft client = Minecraft.getInstance();
		var entity = client.player == null || client.level == null ? null
				: client.level.getEntity(((DemonShadow.State) client.player).summyReliquary$retreatTarget());
		LivingEntity next = entity instanceof LivingEntity living && living.isAlive() ? living : null;
		if (center != next) {
			clear();
			center = next;
		}
		if (center == null) {
			return;
		}
		if (particles.size() != POINTS || particles.stream().anyMatch(particle -> !particle.isAlive())) {
			clear();
			for (int point = 0; point < POINTS; point++) {
				Particle particle = client.particleEngine.createParticle(ParticleTypes.SOUL_FIRE_FLAME,
						center.getX(), center.getY(), center.getZ(), 0.0D, 0.0D, 0.0D);
				if (particle != null) {
					particles.add(particle);
				}
			}
		}
		for (int point = 0; point < particles.size(); point++) {
			double angle = 2.0D * Math.PI * point / POINTS;
			particles.get(point).setPos(center.getX() + Math.cos(angle) * DemonShadow.RETREAT_RADIUS,
					center.getY() + 0.2D, center.getZ() + Math.sin(angle) * DemonShadow.RETREAT_RADIUS);
		}
	}

	private static void clear() {
		particles.forEach(Particle::remove);
		particles.clear();
	}
}
