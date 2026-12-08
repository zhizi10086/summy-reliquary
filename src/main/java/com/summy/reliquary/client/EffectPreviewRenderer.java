package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.config.ReliquaryClientConfig.NearLightMode;
import com.summy.reliquary.config.ReliquaryClientConfig.Palette;
import com.summy.reliquary.effect.DivineBarrierShape;
import com.summy.reliquary.effect.HolyLightTimeline;
import com.summy.reliquary.effect.VengefulSpirit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

/** 配置页的示例场景。复用实机材料和特效几何，独立持有颜色和深度。 */
public final class EffectPreviewRenderer implements AutoCloseable {
	private static final Vector4f SCREEN = new Vector4f(-1, -1, 1, 1);
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final Vec3 FORWARD = new Vec3(0, 0, -1);
	private static final Vec3 RIGHT = new Vec3(1, 0, 0);
	private static final ResourceLocation SOLID = new ResourceLocation("textures/block/white_concrete.png");
	private static final HexSealCastGeometry HEX = new HexSealCastGeometry(76, 0.47F, 9F);
	private static final HexSealCastGeometry.Mesh HEX_SCREEN = HexSealCastGeometry.Mesh.screen();
	private static final float VERDICT_RADIUS = 4.2F;
	private static final float[][] MODEL = {
			{-.25F, 1.36F, -.25F, .25F, 1.86F, .25F},
			{-.26F, .73F, -.16F, .26F, 1.37F, .16F},
			{-.49F, .69F, -.14F, -.26F, 1.36F, .14F},
			{.26F, .69F, -.14F, .49F, 1.36F, .14F},
			{-.25F, 0, -.14F, -.02F, .74F, .16F},
			{.02F, 0, -.14F, .25F, .74F, .16F}
	};

	private RenderTarget scene;
	private RenderTarget output;

	public static float duration(Effect effect) {
		return switch (effect) {
			case SACRED_VERDICT -> 51;
			case DIVINE_BARRIER -> 77;
			case REVELATION, DEMON_FLAME -> 51;
			case HOLY_LIGHT -> 17;
			case SALVATION -> 36;
			case HEX_SEAL -> 46;
			case RETREAT_MIST -> 69;
			case VENGEFUL_SPIRIT -> 96;
			case SPEAR_IMPACT, SHADOW_FINISHER -> 17;
		};
	}

	public boolean render(GuiGraphics graphics, int x, int y, int w, int h, Effect effect, float tick,
			Palette palette, boolean light, NearLightMode mode) {
		ShaderInstance terrain = RangeRingRenderer.previewShader();
		ShaderInstance material = switch (effect) {
			case SACRED_VERDICT -> SacredVerdictBlastRenderer.previewShader();
			case DIVINE_BARRIER -> DivineBarrierRenderer.previewShader();
			case REVELATION, DEMON_FLAME, HOLY_LIGHT, SALVATION -> RevelationBeamRenderer.previewShader();
			case HEX_SEAL -> HexSealCastRenderer.previewShader();
			case RETREAT_MIST -> terrain;
			case VENGEFUL_SPIRIT -> RevelationBeamRenderer.previewSpiritShader();
			case SPEAR_IMPACT, SHADOW_FINISHER -> WeaponBurstRenderer.previewShader();
		};
		if (terrain == null || material == null || w < 1 || h < 1) return false;

		graphics.flush();
		var window = Minecraft.getInstance().getWindow();
		double guiScale = window.getGuiScale();
		int pixelWidth = Math.min(462, (int) Math.ceil(w * guiScale));
		int pixelHeight = Math.max(1, (int) Math.round(pixelWidth * h / (double) w));
		try (var state = new RenderState()) {
			ensureTargets(pixelWidth, pixelHeight);
			RenderSystem.disableScissor();
			RenderSystem.disableCull();
			float pitch = switch (effect) {
				case RETREAT_MIST -> -0.59F;
				case VENGEFUL_SPIRIT, SHADOW_FINISHER -> -0.42F;
				default -> -0.18F;
			};
			float distance = switch (effect) {
				case RETREAT_MIST -> 31;
				case VENGEFUL_SPIRIT -> 8;
				case SALVATION -> 9.8F;
				default -> 12;
			};
			var projection = new Matrix4f().perspective(0.79F, pixelWidth / (float) pixelHeight, 0.05F, 80);
			var clip = new Matrix4f(projection).rotateX(-pitch);
			Vec3 feet = new Vec3(0, Math.tan(pitch) * distance - 1.15, -distance);
			drawScene(terrain, clip, feet, effect, light);

			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			material.setSampler("SceneDepth", scene.getDepthTextureId());
			material.safeGetUniform("InverseClip").set(new Matrix4f(clip).invert());
			float protection = switch (effect) {
				case SACRED_VERDICT, HEX_SEAL, RETREAT_MIST, SALVATION -> mode.dimmed() ? 1F : 0F;
				default -> EffectPalette.nearProtection(mode, distance);
			};
			EffectPalette.bind(material, palette, protection);
			switch (effect) {
				case SACRED_VERDICT -> verdict(material, tick, feet.add(0, 1.1, 0), clip, projection, palette, mode);
				case DIVINE_BARRIER -> barrier(material, tick, feet);
				case REVELATION, DEMON_FLAME -> beam(material, tick, feet, effect == Effect.DEMON_FLAME, mode);
				case HOLY_LIGHT -> column(material, tick, feet, false, mode);
				case SALVATION -> salvation(material, terrain, clip, tick, feet, palette, mode, protection);
				case HEX_SEAL -> hex(material, clip, tick, feet, palette);
				case RETREAT_MIST -> retreat(terrain, clip, feet, tick);
				case VENGEFUL_SPIRIT -> spirits(material, feet, tick);
				case SPEAR_IMPACT, SHADOW_FINISHER -> weaponBurst(material, feet, tick, effect == Effect.SHADOW_FINISHER);
			}
			material.clear();
			terrain.clear();
			state.restoreScissor();
			// 用 GUI 逻辑坐标计算屏幕位置，交给已有裁剪框处理窄窗口。
			GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, output.frameBufferId);
			GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, state.draw);
			int fbHeight = window.getHeight();
			GL30.glBlitFramebuffer(0, 0, pixelWidth, pixelHeight,
					(int) Math.round(x * guiScale), fbHeight - (int) Math.round((y + h) * guiScale),
					(int) Math.round((x + w) * guiScale), fbHeight - (int) Math.round(y * guiScale),
					GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
		}
		return true;
	}

	private void ensureTargets(int w, int h) {
		if (scene != null && scene.width == w && scene.height == h) return;
		destroyTargets();
		scene = new TextureTarget(w, h, true, Minecraft.ON_OSX);
		output = new TextureTarget(w, h, false, Minecraft.ON_OSX);
	}

	private void drawScene(ShaderInstance shader, Matrix4f clip, Vec3 feet, Effect effect, boolean light) {
		scene.bindWrite(true);
		RenderSystem.depthMask(true);
		RenderSystem.clearColor(light ? .54F : .075F, light ? .60F : .101F, light ? .65F : .14F, 1);
		RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		shader.safeGetUniform("SceneClip").set(clip);
		shader.safeGetUniform("BehindTerrain").set(0);
		shader.safeGetUniform("UsePalette").set(0);
		shader.apply();
		RenderSystem.disableBlend();
		BufferBuilder mesh = begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		int step = effect == Effect.RETREAT_MIST ? 4 : 2;
		for (int a = -6; a < 6; a++) {
			for (int b = -7; b < 5; b++) {
				double near = feet.z + b * step;
				double far = near + step;
				if (far >= -.2) continue;
				int color = ((a + b) & 1) == 0 ? (light ? 0x889898 : 0x263540) : (light ? 0x7d8f91 : 0x2d3c47);
				double left = a * step;
				double right = left + step;
				face(mesh, color, new Vec3(left, feet.y, near), new Vec3(right, feet.y, near),
						new Vec3(right, feet.y, far), new Vec3(left, feet.y, far));
			}
		}
		box(mesh, feet.add(-4.6, 0, -3.8), 1.65, 1.8, 1.55, light ? 0x697c80 : 0x46525e);
		box(mesh, feet.add(4.1, 0, -4.7), 1.45, 2.8, 1.15, light ? 0x697c80 : 0x425360);
		if (hasTarget(effect)) model(mesh, feet, false, 255);
		finish(mesh);
		shader.clear();
		output.bindWrite(true);
		GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, scene.frameBufferId);
		GL30.glBlitFramebuffer(0, 0, scene.width, scene.height, 0, 0, scene.width, scene.height,
				GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
	}

	private static boolean hasTarget(Effect effect) {
		return switch (effect) {
			case HOLY_LIGHT, SALVATION, RETREAT_MIST, VENGEFUL_SPIRIT, SPEAR_IMPACT -> true;
			default -> false;
		};
	}

	private void verdict(ShaderInstance shader, float tick, Vec3 center, Matrix4f clip, Matrix4f projection,
			Palette palette, NearLightMode mode) {
		float age = tick < 5 ? tick - 5 : 1.19F + (tick - 5) * .6F;
		float gain = mode == NearLightMode.DIMMED ? .65F : 1F;
		vector(shader, "Center", center);
		vector(shader, "Right", RIGHT);
		vector(shader, "Up", new Vec3(0, Math.cos(.18), -Math.sin(.18)));
		shader.safeGetUniform("Radius").set(VERDICT_RADIUS);
		shader.safeGetUniform("Age").set(age);
		shader.safeGetUniform("Seed").set(23);
		shader.safeGetUniform("HotGain").set(age < 0 ? 0F : gain);
		shader.safeGetUniform("ShellGain").set(age < 0 ? 0F : .24F + .76F * gain);
		shader.apply();
		blend(GL11.GL_ONE, palette.enabled() ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE_MINUS_SRC_COLOR);
		if (age < 9.75F) {
			BufferBuilder mesh = begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			SacredVerdictBlastRenderer.quad(mesh, SCREEN, -2, 255, 255, 255);
			finish(mesh);
		}
		if (age > 4.3F) SacredVerdictBlastRenderer.previewSparks(age, center, VERDICT_RADIUS, clip, projection, scene);
	}

	private static void barrier(ShaderInstance shader, float tick, Vec3 feet) {
		var axis = new Vec3(.85, 0, .52).normalize();
		var normal = new Vec3(-axis.z, 0, axis.x);
		var shape = new DivineBarrierShape(feet.add(0, 2.12, 0), normal, axis, UP,
				3, 2.125, DivineBarrierShape.curvature(3, 9));
		vector(shader, "Center", shape.center());
		vector(shader, "Normal", shape.normal());
		vector(shader, "RightAxis", shape.right());
		vector(shader, "UpAxis", shape.up());
		shader.safeGetUniform("Shape").set(3F, 2.125F, (float) shape.cornerRadius(), (float) shape.curvature());
		shader.safeGetUniform("Timing").set(tick, Math.max(0, Math.min(tick, 74 - tick)), 1F);
		for (int i = 0; i < 4; i++) {
			shader.safeGetUniform("Impact" + i).set(0F, 0F, 0F, 0F);
		}
		RevelationBeamRenderer.drawQuad(shader, SCREEN);
	}

	private static void beam(ShaderInstance shader, float tick, Vec3 feet, boolean demon, NearLightMode mode) {
		float launch = tick - 15;
		float flash = mode == NearLightMode.DIMMED ? .70F : 1F;
		beamUniforms(shader, feet.add(-4.8, 1.5, 1.6), new Vec3(.96, .017, -.28).normalize(),
				9.5F, demon ? .52F : .44F, launch < 0 ? tick / 15 : launch, Math.max(0, 33 - launch),
				launch < 0, flash, 0, demon);
		RevelationBeamRenderer.drawQuad(shader, SCREEN);
	}

	private static void column(ShaderInstance shader, float tick, Vec3 feet, boolean salvation, NearLightMode mode) {
		if (tick >= 14 || (!salvation && tick < 2)) return;
		float gain = mode == NearLightMode.DIMMED ? HolyLightTimeline.nearGain(4.5) : 1F;
		beamUniforms(shader, feet.add(0, 5.3, 0), UP.scale(-1), 5.3F, .41F, tick - (salvation ? 5 : 2),
				0, false, gain, salvation ? (tick < 5 ? 1 : 3) : 2, false);
		RevelationBeamRenderer.drawQuad(shader, SCREEN);
	}

	private static void beamUniforms(ShaderInstance shader, Vec3 origin, Vec3 axis, float length, float radius,
			float age, float remaining, boolean charging, float flash, int vertical, boolean demon) {
		vector(shader, "Origin", origin);
		vector(shader, "Axis", axis);
		shader.safeGetUniform("BeamLength").set(length);
		shader.safeGetUniform("Radius").set(radius);
		shader.safeGetUniform("Age").set(age);
		shader.safeGetUniform("Remaining").set(remaining);
		shader.safeGetUniform("View").set(1);
		shader.safeGetUniform("Charging").set(charging ? 1 : 0);
		shader.safeGetUniform("Flash").set(flash);
		shader.safeGetUniform("Feet").set(0F, 0F, 0F);
		shader.safeGetUniform("BodyHeight").set(0F);
		shader.safeGetUniform("Vertical").set(vertical);
		shader.safeGetUniform("Demon").set(demon ? 1 : 0);
	}

	private static void salvation(ShaderInstance beam, ShaderInstance terrain, Matrix4f clip, float tick, Vec3 feet,
			Palette palette, NearLightMode mode, float protection) {
		terrain.safeGetUniform("SceneClip").set(clip);
		EffectPalette.bind(terrain, palette, protection);
		terrain.apply();
		blend(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		BufferBuilder ring = begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		RangeRingRenderer.salvation(ring, new Matrix4f(), feet.add(0, .06, 0), 2.6, tick);
		finish(ring);
		terrain.clear();
		ShaderInstance white = SalvationWhiteLayer.previewShader();
		if (white != null) {
			float opacity = tick < 20 ? HolyLightTimeline.lockWhite(tick, 20) : HolyLightTimeline.strikeWhite(tick - 20);
			white.safeGetUniform("SceneClip").set(clip);
			white.safeGetUniform("ColorModulator").set(1F, 1F, 1F, 1F);
			white.setSampler("Skin", Minecraft.getInstance().getTextureManager().getTexture(SOLID).getId());
			EffectPalette.bind(white, palette, protection);
			white.apply();
			blend(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			var silhouette = begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
			model(silhouette, feet, true, Math.round(opacity * 255));
			finish(silhouette);
			white.clear();
		}
		if (tick >= 15) column(beam, tick - 15, feet, true, mode);
	}

	private void hex(ShaderInstance shader, Matrix4f clip, float tick, Vec3 feet, Palette palette) {
		float age = tick < 5 ? tick - 5 : (tick - 5) * .6F;
		float tint = age < 0
				? .27F * HexSealCastGeometry.smooth(-5, -3.95F, age) * (1 - HexSealCastGeometry.smooth(-2.05F, -.55F, age))
				: .80F * HexSealCastGeometry.smooth(0, .24F, age) * (1 - HexSealCastGeometry.smooth(3, 12, age));
		float wave = HexSealCastGeometry.smooth(0, .25F, age) * (1 - HexSealCastGeometry.smooth(.6F, 3.2F, age));
		shader.setSampler("SceneColor", scene.getColorTextureId());
		shader.safeGetUniform("Size").set((float) scene.width, (float) scene.height);
		shader.safeGetUniform("Tint").set(tint);
		shader.safeGetUniform("Distortion").set(wave);
		shader.safeGetUniform("Time").set(age);
		shader.safeGetUniform("Pass").set(1);
		shader.apply();
		RenderSystem.disableBlend();
		HexSealCastRenderer.submit(HEX_SCREEN);
		var mesh = new HexSealCastGeometry.Mesh(clip, Vec3.ZERO, scene.width, scene.height);
		HEX.draw(mesh, feet.add(-4.75, 1.35, 1.9), new Vec3(.94, .035, -.33).normalize(), age, false);
		if (mesh.isEmpty()) return;
		shader.safeGetUniform("Pass").set(0);
		shader.apply();
		blend(GL11.GL_ONE, palette.enabled() ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE_MINUS_SRC_COLOR);
		HexSealCastRenderer.submit(mesh);
	}

	private static void retreat(ShaderInstance shader, Matrix4f clip, Vec3 feet, float tick) {
		shader.safeGetUniform("SceneClip").set(clip);
		shader.safeGetUniform("BehindTerrain").set(0);
		shader.apply();
		blend(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		var mist = begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		ShadowRetreatMist.preview(mist, feet, tick);
		finishIfPresent(mist);
	}

	private static void spirits(ShaderInstance shader, Vec3 feet, float tick) {
		double phase = VengefulSpirit.ringPhase(tick);
		for (int i = 0; i < 6; i++) {
			double angle = phase + i * Math.PI / 3;
			vector(shader, "Origin", feet.add(Math.cos(angle) * 2.3, .1, Math.sin(angle) * 2.3));
			shader.safeGetUniform("Tick").set(tick);
			shader.safeGetUniform("Spirit").set((float) i);
			shader.safeGetUniform("Seed").set(3.1F + i);
			RevelationBeamRenderer.drawQuad(shader, SCREEN);
		}
	}

	private static void weaponBurst(ShaderInstance shader, Vec3 feet, float tick, boolean slash) {
		float age = tick - 2;
		if (age < 0 || age >= (slash ? 10 : 12)) return;
		vector(shader, "Center", slash ? feet : feet.add(0, .20, .28));
		vector(shader, "Normal", slash ? FORWARD : UP);
		shader.safeGetUniform("Timing").set(age, slash ? 3.8F : 2.8F, 0F, 19F);
		shader.safeGetUniform("Effect").set(slash ? 0 : 2);
		RevelationBeamRenderer.drawQuad(shader, SCREEN);
	}

	private static void vector(ShaderInstance shader, String name, Vec3 v) {
		shader.safeGetUniform(name).set((float) v.x, (float) v.y, (float) v.z);
	}

	private static void blend(int source, int destination) {
		RenderSystem.enableBlend();
		RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
		RenderSystem.blendFuncSeparate(source, destination, GL11.GL_ZERO, GL11.GL_ONE);
	}

	private static void model(BufferBuilder mesh, Vec3 feet, boolean white, int alpha) {
		for (int i = 0; i < MODEL.length; i++) {
			float[] part = MODEL[i];
			Vec3 start = feet.add(part[0], part[1], part[2]);
			int color = i == 0 ? 0xbd956f : i < 4 ? 0x496e7b : 0x3b536a;
			box(mesh, start, part[3] - part[0], part[4] - part[1], part[5] - part[2], color, white, alpha);
		}
	}

	private static void box(BufferBuilder mesh, Vec3 start, double w, double h, double d, int color) {
		box(mesh, start, w, h, d, color, false, 255);
	}

	private static void box(BufferBuilder mesh, Vec3 start, double w, double h, double d, int color,
			boolean white, int alpha) {
		Vec3 a = start, b = a.add(w, 0, 0), c = b.add(0, h, 0), top = a.add(0, h, 0);
		Vec3 back = a.add(0, 0, -d), backRight = b.add(0, 0, -d);
		Vec3 high = top.add(0, 0, -d), highRight = c.add(0, 0, -d);
		face(mesh, color, white, alpha, a, b, c, top);
		face(mesh, shade(color, .82F), white, alpha, a, top, high, back);
		face(mesh, shade(color, .74F), white, alpha, b, backRight, highRight, c);
		face(mesh, shade(color, 1.19F), white, alpha, top, c, highRight, high);
	}

	private static int shade(int color, float gain) {
		int r = Mth.clamp(Math.round((color >> 16 & 255) * gain), 0, 255);
		int g = Mth.clamp(Math.round((color >> 8 & 255) * gain), 0, 255);
		int b = Mth.clamp(Math.round((color & 255) * gain), 0, 255);
		return r << 16 | g << 8 | b;
	}

	private static void face(BufferBuilder mesh, int color, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
		face(mesh, color, false, 255, a, b, c, d);
	}

	private static void face(BufferBuilder mesh, int color, boolean textured, int alpha, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
		vertex(mesh, a, color, textured, alpha, 0, 0);
		vertex(mesh, b, color, textured, alpha, 1, 0);
		vertex(mesh, c, color, textured, alpha, 1, 1);
		vertex(mesh, d, color, textured, alpha, 0, 1);
	}

	private static void vertex(BufferBuilder mesh, Vec3 point, int color, boolean textured, int alpha, float u, float v) {
		mesh.vertex(point.x, point.y, point.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
		if (textured) mesh.uv(u, v).overlayCoords(0, 0).uv2(0, 0).normal(0, 0, 1);
		mesh.endVertex();
	}

	private static BufferBuilder begin(VertexFormat.Mode mode, VertexFormat format) {
		BufferBuilder mesh = Tesselator.getInstance().getBuilder();
		mesh.begin(mode, format);
		return mesh;
	}

	private static void finish(BufferBuilder mesh) {
		BufferUploader.draw(mesh.end());
	}

	private static void finishIfPresent(BufferBuilder mesh) {
		var data = mesh.endOrDiscardIfEmpty();
		if (data != null) BufferUploader.draw(data);
	}

	@Override
	public void close() {
		if (scene == null) return;
		try (var state = new RenderState()) {
			destroyTargets();
		}
	}

	private void destroyTargets() {
		if (scene != null) scene.destroyBuffers();
		if (output != null) output.destroyBuffers();
		scene = output = null;
	}

	/** 暂时切换到预览目标，退出时恢复 GUI 和光影使用的状态。 */
	private static final class RenderState implements AutoCloseable {
		private final int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		private final int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		private final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		private final int activeTexture = GlStateManager._getActiveTexture();
		private final int[] textures = new int[2];
		private final int[] viewport = new int[4];
		private final int[] scissor = new int[4];
		private final float[] clear = new float[4];
		private final boolean scissorEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
		private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		private final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		private final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
		private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		private final int eqRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
		private final int eqAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
		private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
		private final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
		private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
		private final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

		private RenderState() {
			try (var stack = MemoryStack.stackPush()) {
				var ints = stack.mallocInt(4);
				GL11.glGetIntegerv(GL11.GL_VIEWPORT, ints);
				ints.get(0, viewport);
				GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, ints);
				ints.get(0, scissor);
				var floats = stack.mallocFloat(4);
				GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, floats);
				floats.get(0, clear);
			}
			for (int unit = 0; unit < textures.length; unit++) {
				GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
				textures[unit] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
			}
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		}

		private void restoreScissor() {
			if (scissorEnabled) RenderSystem.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
			else RenderSystem.disableScissor();
		}

		@Override
		public void close() {
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
			GlStateManager._glUseProgram(program);
			for (int unit = 0; unit < textures.length; unit++) {
				GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
				GlStateManager._bindTexture(textures[unit]);
			}
			GlStateManager._activeTexture(activeTexture);
			RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
			RenderSystem.clearColor(clear[0], clear[1], clear[2], clear[3]);
			restoreScissor();
			RenderSystem.depthMask(depthMask);
			RenderSystem.depthFunc(depthFunc);
			if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
			if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
			GL20.glBlendEquationSeparate(eqRgb, eqAlpha);
			RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
		}
	}
}
