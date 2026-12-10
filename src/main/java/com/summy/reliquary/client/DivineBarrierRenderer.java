package com.summy.reliquary.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.effect.DivineBarrierShape;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.net.DivineBarrierMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static com.summy.reliquary.client.VerdictEnvironmentLight.smooth;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 以服务端确定的曲面和触点渲染神圣干预。 */
@EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class DivineBarrierRenderer {
	private static final int CLOSE_TICKS = 12;
	private static final int IMPACT_TICKS = 10;
	private static final String[] IMPACT_UNIFORMS = {"Impact0", "Impact1", "Impact2", "Impact3"};
	private static final Map<Long, Barrier> BARRIERS = new HashMap<>();
	private static ClientLevel level;
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }
	private static Frame deferred;

	private DivineBarrierRenderer() {}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("divine_barrier"),
				DefaultVertexFormat.POSITION), loaded -> shader = loaded);
	}

	public static void receive(DivineBarrierMessage message) {
		changeLevel(Minecraft.getInstance().level);
		if (level == null) return;
		long now = level.getGameTime();
		if (message.kind() == DivineBarrierMessage.Kind.SHOW) {
			BARRIERS.put(message.id(), new Barrier(message.snapshot(), now));
			return;
		}
		Barrier barrier = BARRIERS.get(message.id());
		if (barrier == null) return;
		if (message.kind() == DivineBarrierMessage.Kind.STOP) {
			// 提前撤除时从当前展开程度开始逆放，避免新展开的轮廓突然跳为完整。
			long visibleTicks = Math.min(now - barrier.startTick, CLOSE_TICKS);
			barrier.endTick = Math.min(barrier.endTick, now + visibleTicks);
		} else {
			if (barrier.impacts.size() >= IMPACT_UNIFORMS.length) barrier.impacts.removeFirst();
			barrier.impacts.addLast(new Impact(message.horizontal(), message.vertical(), now,
					message.kind() == DivineBarrierMessage.Kind.BOOST));
		}
	}

	private static void changeLevel(ClientLevel next) {
		if (level == next) return;
		level = next;
		deferred = null;
		BARRIERS.clear();
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		changeLevel(null);
	}

	@SubscribeEvent
	public static void onRenderLevelStage(RenderLevelStageEvent event) {
		Minecraft client = Minecraft.getInstance();
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
			Frame frame = deferred;
			deferred = null;
			if (frame != null && level == client.level) render(client, frame);
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		changeLevel(client.level);
		if (level == null || shader == null || SalvationWhiteLayer.inShadowPass()) return;
		long tick = level.getGameTime();
		BARRIERS.values().removeIf(barrier -> barrier.endTick <= tick);
		if (BARRIERS.isEmpty()) return;
		Vec3 camera = event.getCamera().getPosition();
		// 与同阶段的射线渲染共用 NeoForge 提供的相机朝向矩阵。
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
		double now = tick + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		List<Draw> draws = new ArrayList<>();
		List<VerdictEnvironmentLight.Source> lights = new ArrayList<>();
		for (Barrier barrier : BARRIERS.values()) {
			var shape = barrier.snapshot.shape();
			Vec3 center = shape.center().subtract(camera);
			float extent = (float) Math.hypot(shape.halfWidth(), shape.halfHeight()) + 0.75F;
			barrier.impacts.removeIf(impact -> now - impact.tick() >= IMPACT_TICKS);
			float age = (float) (now - barrier.startTick);
			float remaining = (float) (barrier.endTick - now);
			float phase = Math.min(age, remaining);
			if (phase < CLOSE_TICKS) {
				float opening = smooth(0, 7, phase);
				float energy = (remaining < age ? .16F : .46F)
						* smooth(0, 2.1F, phase) * (1 - smooth(7, CLOSE_TICKS, phase));
				List<Vec3> rim = new ArrayList<>(6);
				for (int i = 0; i < 6; i++) {
					double angle = i * Math.PI / 3;
					double x = shape.halfWidth() * Math.cos(angle);
					double y = shape.halfHeight() * Math.sin(angle);
					double horizontal = Math.max(-shape.halfWidth(), Math.min(shape.halfWidth(), x * opening * (3.1 / 3)));
					double vertical = Math.max(-shape.halfHeight(), Math.min(shape.halfHeight(), y * opening * (2.4 / 2.125)));
					rim.add(surfacePoint(shape, horizontal, vertical));
				}
				lights.add(VerdictEnvironmentLight.anchors(Effect.DIVINE_BARRIER, shape.center(), rim,
						2.35F, extent + 2.4F, energy, 0xFFE7B4, .59F));
			}
			for (Impact impact : barrier.impacts) {
				float impactAge = (float) (now - impact.tick());
				float pulse = smooth(0, .8F, impactAge) * (1 - smooth(2, 7, impactAge));
				lights.add(VerdictEnvironmentLight.point(Effect.DIVINE_BARRIER,
						surfacePoint(shape, impact.horizontal(), impact.vertical()), 2.6F, 3,
						(impact.boost() ? .54F : .69F) * pulse, 0, null, 0xFFF1C3, .75F, true));
			}
			Vector4f area = RevelationBeamRenderer.bounds(clip, center, center, extent);
			if (area == null) continue;
			boolean self = event.getCamera().getEntity() != null
					&& event.getCamera().getEntity().getUUID().equals(barrier.snapshot.owner())
					&& client.options.getCameraType().isFirstPerson();
			draws.add(new Draw(barrier, center, area, self));
		}
		VerdictEnvironmentLight.submit(event, lights);
		if (draws.isEmpty()) return;
		WorldEffectDepth.capture(event);
		deferred = new Frame(new Matrix4f(clip).invert(), draws, now);
	}

	private static Vec3 surfacePoint(DivineBarrierShape shape, double horizontal, double vertical) {
		// 用碰撞曲面的近根还原局部坐标。公式在曲率趋零时仍连续。
		double xk = horizontal * shape.curvature();
		double sag = horizontal * xk / (1 + Math.sqrt(Math.max(0, 1 - xk * xk)));
		return shape.center().add(shape.right().scale(horizontal)).add(shape.up().scale(vertical))
				.subtract(shape.normal().scale(sag));
	}

	private static void render(Minecraft client, Frame frame) {
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int activeTexture = GlStateManager._getActiveTexture();
		GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		int equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
		int equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
		int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
		int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
		int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
		int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
		try {
			client.getMainRenderTarget().bindWrite(false);
			WorldEffectDepth.bind(shader);
			shader.safeGetUniform("InverseClip").set(frame.inverseClip());
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			for (Draw drawBarrier : frame.draws()) {
				Barrier barrier = drawBarrier.barrier();
				var shape = barrier.snapshot.shape();
				float age = (float) (frame.now() - barrier.startTick);
				float phase = Math.min(age, (float) (barrier.endTick - frame.now()));
				EffectPalette.bind(shader, Effect.DIVINE_BARRIER, Math.max(0.0, drawBarrier.center().length() - shape.halfWidth()));
				vector("Center", drawBarrier.center());
				vector("Normal", shape.normal());
				vector("RightAxis", shape.right());
				vector("UpAxis", shape.up());
				shader.safeGetUniform("Shape").set((float) shape.halfWidth(), (float) shape.halfHeight(),
						(float) shape.cornerRadius(), (float) shape.curvature());
				shader.safeGetUniform("Timing").set(age, phase, drawBarrier.self() && ReliquaryClientConfig.nearLightMode().dimmed() ? 0.57F : 1.0F);
				int index = 0;
				for (Impact impact : barrier.impacts) {
					shader.safeGetUniform(IMPACT_UNIFORMS[index++]).set(impact.horizontal(), impact.vertical(),
							(float) (frame.now() - impact.tick()), impact.boost() ? 1.0F : -1.0F);
				}
				while (index < IMPACT_UNIFORMS.length) {
					shader.safeGetUniform(IMPACT_UNIFORMS[index++]).set(0.0F, 0.0F, 0.0F, 0.0F);
				}
				RevelationBeamRenderer.drawQuad(shader, drawBarrier.area());
			}
		} finally {
			shader.clear();
			GlStateManager._glUseProgram(program);
			GL20.glBlendEquationSeparate(equationRgb, equationAlpha);
			RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
			if (depthTest) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
			RenderSystem.depthMask(depthMask);
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
			GlStateManager._bindTexture(texture);
			GlStateManager._activeTexture(activeTexture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
	}

	private static void vector(String uniform, Vec3 value) {
		shader.safeGetUniform(uniform).set((float) value.x, (float) value.y, (float) value.z);
	}

	private record Frame(Matrix4f inverseClip, List<Draw> draws, double now) {}
	private record Draw(Barrier barrier, Vec3 center, Vector4f area, boolean self) {}
	private record Impact(float horizontal, float vertical, long tick, boolean boost) {}

	private static final class Barrier {
		private final DivineBarrierMessage.Snapshot snapshot;
		private final long startTick;
		private final Deque<Impact> impacts = new ArrayDeque<>();
		private long endTick;

		private Barrier(DivineBarrierMessage.Snapshot snapshot, long now) {
			this.snapshot = snapshot;
			this.startTick = now - snapshot.ageTicks();
			this.endTick = now + snapshot.remainingTicks();
		}
	}
}
