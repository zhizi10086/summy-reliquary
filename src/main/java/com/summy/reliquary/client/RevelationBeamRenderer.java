package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.RevelationBeam.BeamKind;
import com.summy.reliquary.net.RevelationBeamMessage;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 按服务端快照绘制程序化光束，使用世界深度裁切。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RevelationBeamRenderer {
	private static final int FADE_IN_TICKS = 2;
	private static final int FADE_OUT_TICKS = 8;
	private static final Map<Long, Beam> BEAMS = new HashMap<>();
	private static ShaderInstance shader;
	private static RenderTarget depth;
	private static ClientLevel currentLevel;
	private static Frame deferred;

	private RevelationBeamRenderer() {
	}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("revelation_beam"),
				DefaultVertexFormat.POSITION), loaded -> shader = loaded);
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
			deferred = null;
			currentLevel = level;
		}
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		changeLevel(null);
		if (depth != null) {
			depth.destroyBuffers();
			depth = null;
		}
	}

	@SubscribeEvent
	public static void onRenderLevelStage(RenderLevelStageEvent event) {
		Minecraft client = Minecraft.getInstance();
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
			Frame frame = deferred;
			deferred = null;
			if (frame != null && currentLevel == client.level) render(client.getMainRenderTarget(), frame);
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		changeLevel(client.level);
		if (currentLevel == null || BEAMS.isEmpty()) return;
		long tick = currentLevel.getGameTime();
		BEAMS.values().removeIf(beam -> beam.endTick <= tick);
		if (shader == null || BEAMS.isEmpty()) return;

		double now = tick + event.getPartialTick();
		Vec3 camera = event.getCamera().getPosition();
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
		List<Draw> draws = new ArrayList<>(BEAMS.size());
		for (Beam beam : BEAMS.values()) {
			float age = (float) (now - beam.startTick);
			float fade = Math.max(0.0F, Math.min(1.0F, Math.min(age / FADE_IN_TICKS,
					(float) (beam.endTick - now) / FADE_OUT_TICKS)));
			if (fade == 0.0F) continue;
			double partial = Math.max(0.0D, Math.min(1.0D, now - beam.poseTick));
			Vec3 origin = beam.previousOrigin.lerp(beam.origin, partial).subtract(camera);
			Vec3 axis = beam.previousDirection.lerp(beam.direction, partial).normalize();
			float radius = Math.max(0.035F, beam.radius);
			Vec3 end = origin.add(axis.scale(beam.length));
			Vector4f area = bounds(clip, origin, end, radius * 1.19F);
			if (area != null) draws.add(new Draw(origin, axis, beam.length, radius, age, fade, beam.kind, beam.phase, area));
		}
		if (draws.isEmpty()) return;
		// 保存云层绘制前的深度。云层之后合成时，实心地形仍能挡住光束。
		copySceneDepth(client.getMainRenderTarget());
		deferred = new Frame(clip.invert(), draws);
	}

	private static Vector4f bounds(Matrix4f clip, Vec3 origin, Vec3 end, float extent) {
		Vector4f corner = new Vector4f();
		float left = 1, bottom = 1, right = -1, top = -1;
		int inFront = 0;
		for (int i = 0; i < 8; i++) {
			corner.set((float) ((i & 1) == 0 ? Math.min(origin.x, end.x) - extent : Math.max(origin.x, end.x) + extent),
					(float) ((i & 2) == 0 ? Math.min(origin.y, end.y) - extent : Math.max(origin.y, end.y) + extent),
					(float) ((i & 4) == 0 ? Math.min(origin.z, end.z) - extent : Math.max(origin.z, end.z) + extent),
					1).mul(clip);
			if (corner.w <= 0.05F) continue;
			inFront++;
			left = Math.min(left, corner.x / corner.w);
			right = Math.max(right, corner.x / corner.w);
			bottom = Math.min(bottom, corner.y / corner.w);
			top = Math.max(top, corner.y / corner.w);
		}
		if (inFront == 0) return null;
		if (inFront < 8) return new Vector4f(-1, -1, 1, 1);
		if (left >= 1 || bottom >= 1 || right <= -1 || top <= -1) return null;
		return new Vector4f(Math.max(-1, left), Math.max(-1, bottom), Math.min(1, right), Math.min(1, top));
	}

	private static void copySceneDepth(RenderTarget scene) {
		int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		try {
			if (depth == null || depth.width != scene.width || depth.height != scene.height
					|| depth.isStencilEnabled() != scene.isStencilEnabled()) {
				if (depth != null) depth.destroyBuffers();
				depth = new TextureTarget(scene.width, scene.height, true, Minecraft.ON_OSX);
				if (scene.isStencilEnabled()) depth.enableStencil();
			}
			depth.copyDepthFrom(scene);
		} finally {
			GlStateManager._bindTexture(texture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
		}
	}

	private static void render(RenderTarget scene, Frame frame) {
		int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int activeTexture = GlStateManager._getActiveTexture();
		GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		boolean testedDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean wroteDepth = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		boolean hadBlend = GL11.glIsEnabled(GL11.GL_BLEND);
		int equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
		int equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
		int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
		int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
		int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
		int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
		try {
			scene.bindWrite(false);
			shader.setSampler("SceneDepth", depth.getDepthTextureId());
			shader.safeGetUniform("InverseClip").set(frame.inverseClip());
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			for (Draw draw : frame.draws()) {
				Vec3 origin = draw.origin();
				Vec3 axis = draw.axis();
				shader.safeGetUniform("Origin").set((float) origin.x, (float) origin.y, (float) origin.z);
				shader.safeGetUniform("Axis").set((float) axis.x, (float) axis.y, (float) axis.z);
				shader.safeGetUniform("BeamLength").set(draw.length());
				shader.safeGetUniform("Radius").set(draw.radius());
				shader.safeGetUniform("Age").set(draw.age());
				shader.safeGetUniform("Fade").set(draw.fade());
				shader.safeGetUniform("Phase").set(draw.phase());
				shader.safeGetUniform("Demon").set(draw.kind() == BeamKind.DEMON_FLAME ? 1 : 0);
				shader.apply();
				RenderSystem.enableBlend();
				RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
				RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
				var buffer = Tesselator.getInstance().getBuilder();
				buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
				Vector4f a = draw.area();
				buffer.vertex(a.x, a.y, 0).endVertex();
				buffer.vertex(a.z, a.y, 0).endVertex();
				buffer.vertex(a.z, a.w, 0).endVertex();
				buffer.vertex(a.x, a.w, 0).endVertex();
				BufferUploader.draw(buffer.end());
			}
		} finally {
			shader.clear();
			GlStateManager._glUseProgram(program);
			GL20.glBlendEquationSeparate(equationRgb, equationAlpha);
			RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			if (hadBlend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
			if (testedDepth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
			RenderSystem.depthMask(wroteDepth);
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
			GlStateManager._bindTexture(texture);
			GlStateManager._activeTexture(activeTexture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
		}
	}

	private record Frame(Matrix4f inverseClip, List<Draw> draws) {}

	private record Draw(Vec3 origin, Vec3 axis, float length, float radius, float age, float fade, BeamKind kind,
			float phase, Vector4f area) {}

	private static final class Beam {
		private final BeamKind kind;
		private final float length;
		private final float radius;
		private final long startTick;
		private final float phase;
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
			this.phase = ((message.id() * 0x9E3779B9L) & 255) * (6.2831855F / 256);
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
