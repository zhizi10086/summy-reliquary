package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.HolyLightTimeline;
import com.summy.reliquary.effect.VengefulSpirit;
import com.summy.reliquary.effect.RevelationBeam.BeamKind;
import com.summy.reliquary.net.RevelationBeamMessage;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryConfig;
import net.minecraft.util.Mth;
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

import static com.summy.reliquary.client.VerdictEnvironmentLight.smooth;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 按服务端快照绘制程序化光束，使用世界深度裁切。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RevelationBeamRenderer {
	private static final double MOUTH_OFFSET = 0.80D;
	private static final Map<Long, Beam> BEAMS = new HashMap<>();
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }

	static ShaderInstance previewSpiritShader() { return spiritShader; }
	private static ShaderInstance spiritShader;
	private static ClientLevel currentLevel;
	private static Frame deferred;

	private RevelationBeamRenderer() {
	}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("revelation_beam"),
				DefaultVertexFormat.POSITION), loaded -> shader = loaded);
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("vengeful_spirit"),
				DefaultVertexFormat.POSITION), loaded -> spiritShader = loaded);
	}

	public static void receive(RevelationBeamMessage message) {
		ClientLevel level = Minecraft.getInstance().level;
		changeLevel(level);
		if (level != null) BeamSounds.accept(level, message);
		if (level == null || message.remainingTicks() <= 0) {
			BEAMS.remove(message.id());
			return;
		}
		long now = level.getGameTime();
		Beam beam = BEAMS.computeIfAbsent(message.id(), id -> new Beam(message, now));
		beam.update(message, now);
	}

	private static void changeLevel(ClientLevel level) {
		HolyLightClient.changeLevel(level);
		if (currentLevel != level) {
			BEAMS.clear();
			BeamSounds.clear();
			deferred = null;
			currentLevel = level;
		}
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
			if (frame != null && currentLevel == client.level) {
				SalvationWhiteLayer.draw(client.getMainRenderTarget(), frame.entityProjection(), frame.depth());
				if (!frame.draws().isEmpty() || !frame.flames().isEmpty()) render(client.getMainRenderTarget(), frame);
			}
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		changeLevel(client.level);
		if (currentLevel == null || shader == null || SalvationWhiteLayer.inShadowPass()) return;
		long tick = currentLevel.getGameTime();
		BEAMS.values().removeIf(beam -> beam.endTick <= tick);
		var columns = HolyLightClient.active(tick);

		float framePartial = event.getPartialTick();
		double now = tick + framePartial;
		Vec3 camera = event.getCamera().getPosition();
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
		var lightMode = ReliquaryClientConfig.nearLightMode();
		List<Draw> draws = new ArrayList<>(BEAMS.size());
		List<VerdictEnvironmentLight.Source> lights = new ArrayList<>();
		for (Beam beam : BEAMS.values()) {
			float age = (float) (now - beam.startTick);
			float remaining = (float) (beam.endTick - now);
			var caster = currentLevel.getEntity(beam.caster);
			boolean self = client.player != null && beam.caster == client.player.getId();
			boolean first = caster != null && caster == event.getCamera().getEntity()
					&& client.options.getCameraType().isFirstPerson();
			boolean charging = beam.chargeTicks > 0;
			double partial = Mth.clamp(now - beam.poseTick, 0.0D, 1.0D);
			Vec3 eye = beam.previousOrigin.lerp(beam.origin, partial);
			Vec3 axis = beam.previousDirection.lerp(beam.direction, partial).normalize();
			if (charging && caster != null) {
				eye = caster.getEyePosition(framePartial);
				axis = caster.getViewVector(framePartial);
			}
			Vec3 origin = eye.add(axis.scale(MOUTH_OFFSET)).subtract(camera);
			float length = Math.max(0.01F, beam.length - (float) MOUTH_OFFSET);
			float radius = Math.max(0.035F, beam.radius);
			float ageOrProgress = charging ? Mth.clamp(age / beam.chargeTicks, 0, 1) : age;
			if (shader != null) beamLight(lights, beam.kind, origin.add(camera), axis, length, radius,
					ageOrProgress, remaining, charging);
			Vec3 end = charging ? origin : origin.add(axis.scale(length));
			float extent = charging ? 5.4F : Math.max(radius * 1.3F, age < 2.35F ? 2.6F : 0.1F);
			Vector4f area = bounds(clip, origin, end, extent);
			if (area == null) continue;
			int view = first ? 0 : self ? 2 : 1;
			float flash = first ? (lightMode.firstPersonFlash() ? 1 : 0)
					: lightMode.dimmed() ? flashGain(origin.length()) : 1;
			Vec3 feet = self && !first ? client.player.getPosition(framePartial).subtract(camera) : Vec3.ZERO;
			float height = self && !first ? client.player.getBbHeight() : 0;
			draws.add(new Draw(origin, axis, length, radius, ageOrProgress, remaining, beam.kind, view,
					charging, flash, feet, height, area, 0));
		}
		for (var light : columns) {
			var column = light.column(now, framePartial);
			if (column == null) {
				float remainingWindup = light.cancelledWindup(now);
				if (remainingWindup > 0 && shader != null) lights.add(VerdictEnvironmentLight.point(Effect.SALVATION,
						light.cancelledTop(), 1.8F, 2, .24F * remainingWindup, 0, null, 0xAAE3FF, .53F, true));
				continue;
			}
			if (shader != null) columnLight(lights, column);
			Vec3 top = column.top().subtract(camera);
			Vec3 bottom = column.bottom().subtract(camera);
			Vector4f area = bounds(clip, top, column.mode() == 1 ? top : bottom, 2.35F);
			if (area == null) continue;
			float gain = lightMode.dimmed()
					? HolyLightTimeline.nearGain(column.mode() == 1 ? top.length() : bottom.length()) : 1;
			draws.add(new Draw(top, new Vec3(0, -1, 0), (float) top.distanceTo(bottom), 0.41F,
					column.age(), 0, BeamKind.HOLY, 1, false, gain, Vec3.ZERO, 0, area, column.mode()));
		}
		List<Flame> flames = spiritShader == null ? List.of() : collectFlames(clip, camera, framePartial, lights);
		VerdictEnvironmentLight.submit(event, lights);
		if (draws.isEmpty() && flames.isEmpty() && !SalvationWhiteLayer.queued()) return;
		RenderTarget depth = WorldEffectDepth.capture(event);
		deferred = new Frame(depth, new Matrix4f(RenderSystem.getProjectionMatrix()), new Matrix4f(clip).invert(), draws, flames);
	}

	private static void beamLight(List<VerdictEnvironmentLight.Source> lights, BeamKind kind, Vec3 start, Vec3 axis,
			float length, float radius, float age, float remaining, boolean charging) {
		boolean demon = kind == BeamKind.DEMON_FLAME;
		Effect effect = demon ? Effect.DEMON_FLAME : Effect.REVELATION;
		int color = demon ? 0xF44F34 : 0xFFE7AD;
		if (charging) {
			float formed = smooth(.21F, .995F, age);
			lights.add(VerdictEnvironmentLight.point(effect, start, .8F + 1.65F * formed, 2.5F,
					.42F * formed, 0, null, color, .61F, true));
			return;
		}
		float nearWidth = Mth.clamp(1.45F + 1.8F * radius, 2F, 4F);
		float reach = length * smooth(-.2F, demon ? 3F : 1.65F, age);
		float tail = smooth(0, demon ? 8F : 7F, remaining);
		float launch = smooth(0, .48F, age) * (1 - smooth(.54F, 1.82F, age));
		float energy = (.66F + .34F * smooth(0, 2, age)) * tail * (demon ? .86F : .96F) + .18F * launch;
		if (remaining <= 0 || age < 0 || reach <= .01F) return;
		lights.add(VerdictEnvironmentLight.line(effect, start, axis, reach, nearWidth, length, energy, color, .64F));
	}

	private static void columnLight(List<VerdictEnvironmentLight.Source> lights, HolyLightClient.Column column) {
		float age = column.age();
		if (column.mode() == 1) {
			float formed = smooth(.05F, 1, age);
			lights.add(VerdictEnvironmentLight.point(Effect.SALVATION, column.top(), .65F + 1.15F * formed,
					2, .24F * formed, 0, null, 0xAAE3FF, .53F, true));
			return;
		}
		boolean salvation = column.mode() == 3;
		float strike = smooth(.24F, 1.05F, age) * (1 - smooth(1.5F, (float) HolyLightTimeline.STRIKE_TICKS, age));
		float radius = Mth.clamp(1.8F + (float) ReliquaryConfig.holyLightRadius() * 1.25F, 2.5F, 12F);
		// 光柱锚点保持不变。略抬起用于场景采样的光源，避免地表截断。
		lights.add(VerdictEnvironmentLight.point(salvation ? Effect.SALVATION : Effect.HOLY_LIGHT,
				column.bottom().add(0, .25, 0), radius, radius + 1, (salvation ? 1.05F : .99F) * strike,
				0, null, salvation ? 0xCCEDFF : 0xDBF2FF, .72F, true));
	}

	private static List<Flame> collectFlames(Matrix4f clip, Vec3 camera, float partial,
			List<VerdictEnvironmentLight.Source> lights) {
		List<Flame> flames = new ArrayList<>();
		long tick = currentLevel.getGameTime();
		double rotation = VengefulSpirit.ringPhase(tick % 240L + partial);
		for (var player : currentLevel.players()) {
			float radius = ((VengefulSpirit.RangeState) player).summyReliquary$vengefulRadius();
			if (radius <= 0 || !player.isAlive() || player.isSpectator()) continue;
			Vec3 feet = player.getPosition(partial).subtract(camera);
			List<Vec3> points = new ArrayList<>(VengefulSpirit.RING_POINTS);
			// 六团火焰沿轨道移动，火舌以世界竖直方向燃烧。
			for (int index = 0; index < VengefulSpirit.RING_POINTS; index++) {
				double angle = rotation + Math.PI * 2 * index / VengefulSpirit.RING_POINTS;
				Vec3 origin = feet.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
				points.add(origin.add(camera).add(0, .38, 0));
				Vector4f area = bounds(clip, origin.add(0, 0.46, 0), origin.add(0, 0.46, 0), 0.49F);
				if (area == null) continue;
				float seed = index + (player.getId() & 31) * 0.29F;
				flames.add(new Flame(origin, (float) ((tick & 0xFFFFF) + (double) partial), index, seed, area));
			}
			lights.add(VerdictEnvironmentLight.anchors(Effect.VENGEFUL_SPIRIT, feet.add(camera), points,
					1.7F, radius + 2F, .26F, 0xE85456, .55F));
		}
		return flames;
	}

	private static double distanceToLight(Draw draw) {
		Vec3 origin = draw.origin();
		if (draw.charging() || draw.vertical() == 1) return origin.length();
		// 按镜头与所见束段最近处取距离，经过镜头附近的长束也能限亮。
		Vec3 axis = draw.axis();
		double along = Mth.clamp(-origin.dot(axis), 0.0, draw.length());
		return Math.max(0.0, origin.add(axis.scale(along)).length() - draw.radius());
	}

	private static float flashGain(double distance) {
		float t = (float) Mth.clamp((distance - 2.0D) / 12.0D, 0.0D, 1.0D);
		return 0.25F + 0.75F * t * t * (3.0F - 2.0F * t);
	}

	static Vector4f bounds(Matrix4f clip, Vec3 origin, Vec3 end, float extent) {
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
			WorldEffectDepth.bind(shader);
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
				shader.safeGetUniform("Remaining").set(draw.remaining());
				shader.safeGetUniform("View").set(draw.view());
				shader.safeGetUniform("Charging").set(draw.charging() ? 1 : 0);
				shader.safeGetUniform("Flash").set(draw.flash());
				shader.safeGetUniform("Feet").set((float) draw.feet().x, (float) draw.feet().y, (float) draw.feet().z);
				shader.safeGetUniform("BodyHeight").set(draw.height());
				shader.safeGetUniform("Vertical").set(draw.vertical());
				shader.safeGetUniform("Demon").set(draw.kind() == BeamKind.DEMON_FLAME ? 1 : 0);
				EffectPalette.bind(shader, switch (draw.vertical()) {
					case 1, 3 -> Effect.SALVATION;
					case 2 -> Effect.HOLY_LIGHT;
					default -> draw.kind() == BeamKind.DEMON_FLAME ? Effect.DEMON_FLAME : Effect.REVELATION;
				}, distanceToLight(draw));
				drawQuad(shader, draw.area());
			}
			if (!frame.flames().isEmpty()) {
				WorldEffectDepth.bind(spiritShader);
				spiritShader.safeGetUniform("InverseClip").set(frame.inverseClip());
				for (Flame flame : frame.flames()) {
					Vec3 origin = flame.origin();
					EffectPalette.bind(spiritShader, Effect.VENGEFUL_SPIRIT, origin.length());
					spiritShader.safeGetUniform("Origin").set((float) origin.x, (float) origin.y, (float) origin.z);
					spiritShader.safeGetUniform("Tick").set(flame.tick());
					spiritShader.safeGetUniform("Spirit").set((float) flame.index());
					spiritShader.safeGetUniform("Seed").set(flame.seed());
					drawQuad(spiritShader, flame.area());
				}
			}
		} finally {
			if (!frame.flames().isEmpty()) spiritShader.clear();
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

	// 在屏幕投影覆盖的矩形内绘制程序化特效。
	static void drawQuad(ShaderInstance material, Vector4f area) {
		material.apply();
		RenderSystem.enableBlend();
		RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
		RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
		var buffer = Tesselator.getInstance().getBuilder();
		buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		buffer.vertex(area.x, area.y, 0).endVertex();
		buffer.vertex(area.z, area.y, 0).endVertex();
		buffer.vertex(area.z, area.w, 0).endVertex();
		buffer.vertex(area.x, area.w, 0).endVertex();
		BufferUploader.draw(buffer.end());
	}

	private record Frame(RenderTarget depth, Matrix4f entityProjection, Matrix4f inverseClip, List<Draw> draws, List<Flame> flames) {}

	private record Flame(Vec3 origin, float tick, int index, float seed, Vector4f area) {}

	private record Draw(Vec3 origin, Vec3 axis, float length, float radius, float age, float remaining,
			BeamKind kind, int view, boolean charging, float flash, Vec3 feet, float height, Vector4f area, int vertical) {}

	private static final class Beam {
		private final BeamKind kind;
		private final float length;
		private final float radius;
		private final long startTick;
		private final int caster;
		private final int chargeTicks;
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
			this.startTick = now - message.ageTicks();
			this.caster = message.caster();
			this.chargeTicks = message.chargeTicks();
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
