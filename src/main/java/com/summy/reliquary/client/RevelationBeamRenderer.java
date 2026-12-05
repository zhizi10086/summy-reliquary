package com.summy.reliquary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.RevelationBeam.BeamKind;
import com.summy.reliquary.net.RevelationBeamMessage;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** 使用暂存的两张平铺贴图绘制服务端光束，以游戏刻管理姿态与寿命。 */
@EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class RevelationBeamRenderer {
	private static final RenderType HOLY_RENDER = RenderType.beaconBeam(
			SummyReliquary.id("textures/effect/holy_beam.png"), true);
	private static final RenderType DEMON_RENDER = RenderType.beaconBeam(
			SummyReliquary.id("textures/effect/demon_flame_beam.png"), true);
	private static final float BASE_ALPHA = 0.75F;
	private static final int FADE_IN_TICKS = 2;
	private static final int FADE_OUT_TICKS = 8;
	private static final Map<Long, Beam> BEAMS = new HashMap<>();
	private static ClientLevel currentLevel;

	private RevelationBeamRenderer() {
	}

	public static void receive(RevelationBeamMessage message) {
		ClientLevel level = Minecraft.getInstance().level;
		changeLevel(level);
		if (level == null || message.remainingTicks() <= 0) {
			BEAMS.remove(message.id());
			return;
		}
		long now = level.getGameTime();
		Beam beam = BEAMS.computeIfAbsent(message.id(), id -> new Beam(message, now));
		beam.update(message, now);
	}

	private static void changeLevel(ClientLevel level) {
		if (currentLevel != level) {
			BEAMS.clear();
			currentLevel = level;
		}
	}

	@SubscribeEvent
	public static void onRenderLevelStage(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		changeLevel(client.level);
		if (currentLevel == null || BEAMS.isEmpty()) {
			return;
		}
		long tick = currentLevel.getGameTime();
		BEAMS.values().removeIf(beam -> beam.endTick <= tick);
		if (BEAMS.isEmpty()) {
			return;
		}
		double now = tick + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera().getPosition();
		MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
		renderKind(event.getPoseStack(), buffers, HOLY_RENDER, BeamKind.HOLY, camera, now);
		renderKind(event.getPoseStack(), buffers, DEMON_RENDER, BeamKind.DEMON_FLAME, camera, now);
	}

	private static void renderKind(PoseStack poseStack, MultiBufferSource.BufferSource buffers, RenderType renderType,
			BeamKind kind, Vec3 camera, double now) {
		for (Beam beam : BEAMS.values()) {
			if (beam.kind != kind) {
				continue;
			}
			float fade = (float) Math.min(1.0D, Math.min((now - beam.startTick) / FADE_IN_TICKS,
					(beam.endTick - now) / FADE_OUT_TICKS));
			if (fade > 0.0F) {
				renderBeam(poseStack, buffers.getBuffer(renderType), beam, camera, now, BASE_ALPHA * fade);
			}
		}
		buffers.endBatch(renderType);
	}

	private static void renderBeam(PoseStack poseStack, VertexConsumer consumer, Beam beam, Vec3 camera,
			double now, float alpha) {
		double partial = Math.max(0.0D, Math.min(1.0D, now - beam.poseTick));
		Vec3 origin = beam.previousOrigin.lerp(beam.origin, partial).subtract(camera);
		Vec3 direction = beam.previousDirection.lerp(beam.direction, partial).normalize();
		poseStack.pushPose();
		poseStack.translate(origin.x, origin.y, origin.z);
		Vector3f from = new Vector3f(1.0F, 0.0F, 0.0F);
		Vector3f to = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
		poseStack.mulPose(new Quaternionf().rotationTo(from, to));
		Matrix4f matrix = poseStack.last().pose();

		boolean demon = beam.kind == BeamKind.DEMON_FLAME;
		float nearRed = demon ? 0.55F : 1.0F;
		float nearGreen = demon ? 0.06F : 1.0F;
		float nearBlue = demon ? 0.04F : 0.9F;
		float farGreen = demon ? 0.45F : 0.84F;
		float farBlue = demon ? 0.05F : 0.36F;
		float radius = beam.radius;
		float length = beam.length;
		// 旧稿主纹位于贴图中央。裁掉多余透明边，保留一像素过渡，纵向重复铺设。
		float left = (demon ? 10.0F : 9.0F) / 32.0F;
		float right = 1.0F - left;
		float repeat = length / 8.0F;
		vertex(consumer, matrix, 0.0F, -radius, 0.0F, left, 0.0F, alpha, nearRed, nearGreen, nearBlue);
		vertex(consumer, matrix, length, -radius, 0.0F, left, repeat, alpha, 1.0F, farGreen, farBlue);
		vertex(consumer, matrix, length, radius, 0.0F, right, repeat, alpha, 1.0F, farGreen, farBlue);
		vertex(consumer, matrix, 0.0F, radius, 0.0F, right, 0.0F, alpha, nearRed, nearGreen, nearBlue);
		vertex(consumer, matrix, 0.0F, 0.0F, -radius, left, 0.0F, alpha, nearRed, nearGreen, nearBlue);
		vertex(consumer, matrix, length, 0.0F, -radius, left, repeat, alpha, 1.0F, farGreen, farBlue);
		vertex(consumer, matrix, length, 0.0F, radius, right, repeat, alpha, 1.0F, farGreen, farBlue);
		vertex(consumer, matrix, 0.0F, 0.0F, radius, right, 0.0F, alpha, nearRed, nearGreen, nearBlue);
		poseStack.popPose();
	}

	/** 顶点顺序必须与 BLOCK 顶点格式一致：位置 → 颜色 → uv → 光照 → 法线 */
	private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
			float u, float v, float alpha, float red, float green, float blue) {
		consumer.addVertex(matrix, x, y, z)
				.setColor(red, green, blue, alpha)
				.setUv(u, v)
				.setLight(LightTexture.FULL_BRIGHT)
				.setNormal(0.0F, 1.0F, 0.0F);
	}

	private static final class Beam {
		private final BeamKind kind;
		private final float length;
		private final float radius;
		private final long startTick;
		private long endTick;
		private long poseTick;
		private Vec3 previousOrigin;
		private Vec3 previousDirection;
		private Vec3 origin;
		private Vec3 direction;

		private Beam(RevelationBeamMessage message, long now) {
			this.kind = BeamKind.byOrdinal(message.kind());
			this.length = message.length();
			this.radius = message.radius();
			this.startTick = now;
			this.origin = message.origin();
			this.direction = message.direction().normalize();
		}

		private void update(RevelationBeamMessage message, long now) {
			previousOrigin = origin;
			previousDirection = direction;
			origin = message.origin();
			direction = message.direction().normalize();
			poseTick = now;
			endTick = now + message.remainingTicks();
		}
	}
}
