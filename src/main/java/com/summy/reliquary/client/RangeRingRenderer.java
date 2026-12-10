package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.DemonShadow;
import com.summy.reliquary.effect.SalvationDomain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;

import java.io.IOException;

@EventBusSubscriber(modid = SummyReliquary.MOD_ID, value = Dist.CLIENT)
final class RangeRingRenderer extends RenderType {
	private static final int THORNS = 10;
	private static final int SEGMENTS = THORNS * 16;
	private static final double TURN = Math.PI * 2.0;
	private static final double HEIGHT = 0.075;
	private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(65536));
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }
	private static Frame deferred;
	private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
	private static final RenderType RINGS = create("summy_reliquary_range_rings", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
					.setShaderState(SHADER)
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setDepthTestState(LEQUAL_DEPTH_TEST)
					.setCullState(NO_CULL)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	private static final RenderType RETREAT = create("summy_reliquary_retreat_mist", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
					.setShaderState(SHADER)
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setDepthTestState(LEQUAL_DEPTH_TEST)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	private RangeRingRenderer() {
		super("summy_reliquary_range_rings", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
				65536, false, false, () -> {}, () -> {});
	}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("range_ring"),
				DefaultVertexFormat.POSITION_COLOR), loaded -> shader = loaded);
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (SalvationWhiteLayer.inShadowPass()) return;
		Minecraft client = Minecraft.getInstance();
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
			Frame frame = deferred;
			deferred = null;
			if (frame != null && client.level == frame.level()) {
				shader.setSampler("TranslucentDepth", 0);
				shader.safeGetUniform("BehindTerrain").set(0);
				shader.safeGetUniform("SceneClip").set(frame.clip());
				WorldEffectDepth.draw(client.getMainRenderTarget(), frame.depth(), () -> draw(client, frame));
			}
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		if (client.level == null || client.player == null || shader == null) return;
		boolean mist = ShadowRetreatMist.visible(client);
		boolean ring = client.level.players().stream().anyMatch(player ->
				player.isAlive() && ((SalvationDomain.RangeState) player).summyReliquary$salvationRadius() > 0);
		if (!mist && !ring) return;

		float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
		deferred = new Frame(client.level, WorldEffectDepth.capture(event), clip, event.getCamera().getPosition(),
				partial, mist);

		var translucent = WorldEffectDepth.translucentTerrain(event);
		if (translucent != null) {
			// 位于水面或玻璃后的片段交回粒子合成，保留原版透明地形染色。
			shader.setSampler("TranslucentDepth", translucent.getDepthTextureId());
			shader.safeGetUniform("BehindTerrain").set(1);
			shader.safeGetUniform("SceneClip").set(clip);
			draw(client, deferred);
		}
	}

	private static void draw(Minecraft client, Frame frame) {
		float partial = frame.partial();
		double time = client.level.getGameTime() % 28800L + partial;
		Vec3 camera = frame.camera();
		Matrix4f matrix = new Matrix4f();
		VertexConsumer buffer = BUFFERS.getBuffer(RINGS);
		for (var player : client.level.players()) {
			float radius = ((SalvationDomain.RangeState) player).summyReliquary$salvationRadius();
			if (radius > 0 && player.isAlive()) {
				Vec3 center = player.getPosition(partial).subtract(camera).add(0, HEIGHT, 0);
				salvation(buffer, matrix, center, radius, time);
			}
		}

		EffectPalette.bind(shader, Effect.SALVATION, 0);
		BUFFERS.endBatch(RINGS);

		if (frame.mist()) {
			ShadowRetreatMist.render(BUFFERS.getBuffer(RETREAT), matrix, camera, partial);
			EffectPalette.bind(shader, Effect.RETREAT_MIST, 0);
			BUFFERS.endBatch(RETREAT);
		}
	}

	private record Frame(ClientLevel level, RenderTarget depth, Matrix4f clip, Vec3 camera, float partial,
			boolean mist) {}

	static void salvation(VertexConsumer buffer, Matrix4f matrix, Vec3 center, double radius, double time) {
		// 旋转只改变荆棘的朝向，呼吸只改变亮度，中心与判定半径始终一致。
		double rotation = time * TURN / 480.0;
		double breath = 0.9 + 0.1 * Math.sin(time * TURN / 80.0);
		double scale = Math.min(radius, 4.5);
		for (int strand = 0; strand < 2; strand++) {
			double phase = strand * Math.PI;
			int color = strand == 0 ? 0x79CBEA : 0xE3F3FF;
			for (int segment = 0; segment < SEGMENTS; segment++) {
				double a = segment * TURN / SEGMENTS;
				double b = (segment + 1) * TURN / SEGMENTS;
				double waveA = Math.sin(a * THORNS + phase);
				double waveB = Math.sin(b * THORNS + phase);
				double r1 = radius + scale * 0.075 * waveA;
				double r2 = radius + scale * 0.075 * waveB;
				int alpha = (int) (breath * (150 + 75 * Math.cos(a * THORNS + phase)));
				band(buffer, matrix, center, a + rotation, b + rotation, r1, r2, scale * 0.053, color, 30);
				band(buffer, matrix, center, a + rotation, b + rotation, r1, r2, scale * 0.033, color, alpha);
			}
			for (int thorn = 0; thorn < THORNS * 2; thorn++) {
				double angle = (Math.PI * (thorn + 0.5) - phase) / THORNS;
				int side = thorn % 2 == 0 ? 1 : -1;
				double root = radius + side * scale * 0.075;
				double direction = angle + rotation;
				int alpha = (int) (breath * 199);
				vertex(buffer, matrix, center, direction - 0.051, root, color, alpha);
				vertex(buffer, matrix, center, direction + 0.055, root - side * scale * 0.015, color, alpha);
				vertex(buffer, matrix, center, direction + 0.101, root + side * scale * 0.115, color, alpha);
				vertex(buffer, matrix, center, direction + 0.038, root + side * scale * 0.080, color, alpha);
			}
		}
	}

	static LivingEntity retreatTarget(Minecraft client) {
		if (client.player == null || client.level == null) return null;
		int id = ((DemonShadow.State) client.player).summyReliquary$retreatTarget();
		return client.level.getEntity(id) instanceof LivingEntity target && target.isAlive() && !target.isRemoved()
				? target : null;
	}

	private static void band(VertexConsumer buffer, Matrix4f matrix, Vec3 center, double a, double b,
			double r1, double r2, double halfWidth, int color, int alpha) {
		vertex(buffer, matrix, center, a, r1 - halfWidth, color, alpha);
		vertex(buffer, matrix, center, a, r1 + halfWidth, color, alpha);
		vertex(buffer, matrix, center, b, r2 + halfWidth, color, alpha);
		vertex(buffer, matrix, center, b, r2 - halfWidth, color, alpha);
	}

	private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 center,
			double angle, double radius, int color, int alpha) {
		float x = (float) (center.x + Math.cos(angle) * radius);
		float y = (float) center.y;
		float z = (float) (center.z + Math.sin(angle) * radius);
		buffer.addVertex(matrix, x, y, z).setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
	}
}
