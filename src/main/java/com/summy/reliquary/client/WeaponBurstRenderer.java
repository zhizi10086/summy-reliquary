package com.summy.reliquary.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.net.WeaponBurstMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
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
import java.util.ArrayList;
import java.util.List;

/** 在半透明场景之后合成两种短时武器特效，共用世界深度。 */
@EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class WeaponBurstRenderer {
	private static final List<Burst> BURSTS = new ArrayList<>();
	private static ClientLevel level;
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }
	private static Frame deferred;

	private WeaponBurstRenderer() {}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("weapon_burst"),
				DefaultVertexFormat.POSITION), loaded -> shader = loaded);
	}

	static void receive(WeaponBurstMessage effect) {
		changeLevel(Minecraft.getInstance().level);
		if (level != null) BURSTS.add(new Burst(effect, level.getGameTime()));
	}

	private static void changeLevel(ClientLevel next) {
		if (level == next) return;
		level = next;
		deferred = null;
		BURSTS.clear();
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
		BURSTS.removeIf(burst -> tick - burst.startTick() >= burst.effect().kind().durationTicks());
		if (BURSTS.isEmpty()) return;
		Vec3 camera = event.getCamera().getPosition();
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
		double now = tick + event.getPartialTick().getGameTimeDeltaPartialTick(false);
		List<Draw> draws = new ArrayList<>();
		List<VerdictEnvironmentLight.Source> lights = new ArrayList<>();
		for (Burst burst : BURSTS) {
			var effect = burst.effect();
			float age = (float) (now - burst.startTick());
			float radius = (float) effect.radius();
			if (effect.kind() == WeaponBurstMessage.Kind.SHADOW_FINISHER) {
				float reach = radius * (.18F + .819F * (1 - (float) Math.pow(1 - Math.max(0, Math.min(1, age / 3.25F)), 2.1)));
				lights.add(VerdictEnvironmentLight.blade(effect.center(), radius, reach, age,
						.50F * (1 - smooth(2.65F, 7.8F, age))));
			} else {
				Vec3 normal = effect.normal();
				Direction face = effect.kind() == WeaponBurstMessage.Kind.SPEAR_SURFACE
						? Direction.getNearest(normal.x, normal.y, normal.z) : null;
				float pulse = smooth(0, .48F, age) * (1 - smooth(1.3F, 6.05F, age));
				float reach = radius * (.58F + .85F * smooth(0, 2.8F, age));
				lights.add(VerdictEnvironmentLight.point(Effect.SPEAR_IMPACT, effect.center(), reach, radius * 1.6F,
						1.25F * pulse, (int) effect.seed(), face, 0xFFE2A8, .68F, false));
			}
			Vec3 center = effect.center().subtract(camera);
			float extent = (float) effect.radius() + 2.1F;
			Vector4f area = RevelationBeamRenderer.bounds(clip, center, center, extent);
			if (area == null) continue;
			boolean self = event.getCamera().getEntity() != null
					&& event.getCamera().getEntity().getId() == effect.casterId()
					&& client.options.getCameraType().isFirstPerson();
			draws.add(new Draw(effect, center, area, age, self));
		}
		VerdictEnvironmentLight.submit(event, lights);
		if (draws.isEmpty()) return;
		WorldEffectDepth.capture(event);
		deferred = new Frame(new Matrix4f(clip).invert(), draws);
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
			for (Draw drawEffect : frame.draws()) {
				WeaponBurstMessage effect = drawEffect.effect();
				vector("Center", drawEffect.center());
				vector("Normal", effect.normal());
				shader.safeGetUniform("Timing").set(drawEffect.age(), (float) effect.radius(),
						drawEffect.self() ? 1F : 0F, effect.seed());
				shader.safeGetUniform("Effect").set(effect.kind().ordinal());
				EffectPalette.bind(shader, effect.kind() == WeaponBurstMessage.Kind.SHADOW_FINISHER
						? Effect.SHADOW_FINISHER : Effect.SPEAR_IMPACT, drawEffect.self() ? 0
								: Math.max(0.0, drawEffect.center().length() - effect.radius()));
				RevelationBeamRenderer.drawQuad(shader, drawEffect.area());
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

	private record Burst(WeaponBurstMessage effect, long startTick) {}
	private record Frame(Matrix4f inverseClip, List<Draw> draws) {}
	private record Draw(WeaponBurstMessage effect, Vec3 center, Vector4f area, float age, boolean self) {}
}
