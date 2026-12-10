package com.summy.reliquary.client;

import com.summy.reliquary.effect.HolyLightTimeline;
import com.summy.reliquary.effect.HolyLightVisuals;
import com.summy.reliquary.net.HolyLightMessage;
import com.summy.reliquary.net.HolyLightMessage.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** 锁定、退白与落光分别保留各自的时间轴。 */
public final class HolyLightClient {
	private static final int LOCK_TIMEOUT = 8;
	private static ClientLevel level;
	private static final Map<Long, Light> LIGHTS = new HashMap<>();

	private HolyLightClient() {}

	static void receive(HolyLightMessage message) {
		ClientLevel current = Minecraft.getInstance().level;
		changeLevel(current);
		if (current == null || !current.dimension().location().equals(message.dimension())) return;
		long now = current.getGameTime();
		if (message.phase() == Phase.CANCEL && !LIGHTS.containsKey(message.id())) return;
		LIGHTS.put(message.id(), new Light(message, now));
	}

	static void changeLevel(ClientLevel current) {
		if (level == current) return;
		LIGHTS.clear();
		level = current;
	}

	static Collection<Light> active(long now) {
		LIGHTS.values().removeIf(light -> light.expired(now));
		return LIGHTS.values();
	}

	public static float whiteness(LivingEntity target, float partialTick) {
		if (target.level() != level || LIGHTS.isEmpty()) return 0;
		double now = level.getGameTime() + partialTick;
		float strongest = 0;
		for (Light light : LIGHTS.values()) {
			if (light.matches(target)) strongest = Math.max(strongest, light.whiteness(now));
		}
		return strongest;
	}

	static final class Light {
		private final HolyLightMessage message;
		private final long received;
		private Vec3 lastBottom;
		private double lastHeight;

		private Light(HolyLightMessage message, long received) {
			this.message = message;
			this.received = received;
			lastBottom = message.to();
			lastHeight = message.from().y - message.to().y;
		}

		private boolean matches(LivingEntity entity) {
			return message.entityId() == entity.getId() && entity.getUUID().equals(message.target());
		}

		private boolean expired(long now) {
			return now - received >= switch (message.phase()) {
				case LOCK -> LOCK_TIMEOUT + HolyLightTimeline.INTERRUPT_TICKS;
				case CANCEL -> HolyLightTimeline.INTERRUPT_TICKS;
				case SALVATION, HOLY -> HolyLightTimeline.STRIKE_TICKS;
			};
		}

		private double lockProgress(double age) {
			// 收到完成包前只预估仍处于锁定中的刻数。
			return Math.min(message.duration() - 1.0, message.progress() + age);
		}

		private float whiteness(double now) {
			double age = now - received;
			return switch (message.phase()) {
				case HOLY -> 0;
				case SALVATION -> HolyLightTimeline.strikeWhite(age);
				case CANCEL -> HolyLightTimeline.interruptedWhite(age,
						HolyLightTimeline.lockWhite(message.progress(), message.duration()));
				case LOCK -> HolyLightTimeline.interruptedWhite(Math.max(0, age - LOCK_TIMEOUT),
						HolyLightTimeline.lockWhite(lockProgress(Math.min(age, LOCK_TIMEOUT)), message.duration()));
			};
		}

		float cancelledWindup(double now) {
			if (message.phase() != Phase.CANCEL) return 0;
			float progress = 1F - (message.duration() - message.progress()) / (float) HolyLightTimeline.WINDUP_TICKS;
			return HolyLightTimeline.interruptedWhite(now - received, Math.max(0, progress));
		}

		Vec3 cancelledTop() {
			return message.from();
		}

		Column column(double now, float partialTick) {
			double age = now - received;
			if (message.phase() == Phase.CANCEL || age < 0) return null;
			boolean locking = message.phase() == Phase.LOCK;
			if (locking) {
				double remaining = message.duration() - lockProgress(age);
				if (age >= LOCK_TIMEOUT || remaining >= HolyLightTimeline.WINDUP_TICKS) return null;
				age = 1.0 - remaining / HolyLightTimeline.WINDUP_TICKS;
			}
			if (!locking && age >= HolyLightTimeline.STRIKE_TICKS) return null;
			var entity = level.getEntity(message.entityId());
			if (entity instanceof LivingEntity living && matches(living)) {
				lastBottom = living.getPosition(partialTick);
				lastHeight = living.getBoundingBox().getYsize() + HolyLightVisuals.TOP_LIFT;
			} else if (locking) {
				return null;
			}
			int mode = locking ? 1 : message.phase() == Phase.SALVATION ? 3 : 2;
			return new Column(lastBottom.add(0, lastHeight, 0), lastBottom, (float) age, mode);
		}

	}

	record Column(Vec3 top, Vec3 bottom, float age, int mode) {}
}
