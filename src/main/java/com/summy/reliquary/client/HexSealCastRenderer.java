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
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.effect.HexSeal;
import com.summy.reliquary.net.HexSealCastMessage;
import com.summy.reliquary.net.HexSealCastMessage.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 先保存世界深度，在云和后处理完成后染屏及叠加光效。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HexSealCastRenderer {
	private static final Map<CastKey, Cast> CASTS = new LinkedHashMap<>();
	private static ClientLevel level;
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }
	private static RenderTarget snapshot;
	private static Frame deferred;
	private static final HexSealCastGeometry.Mesh SCREEN = HexSealCastGeometry.Mesh.screen();

	private static float screenTint;

	static float screenTint() {
		return screenTint;
	}

	private HexSealCastRenderer() {}

	static void registerShaders(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("hex_seal_cast"),
				DefaultVertexFormat.POSITION_TEX_COLOR), result -> shader = result);
	}

	static LiteralArgumentBuilder<CommandSourceStack> speedCommand() {
		return Commands.literal("hex-speed").executes(context -> showSpeed(ReliquaryClientConfig.hexSealSpeed()))
				.then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(
						ReliquaryClientConfig.MIN_SPEED, ReliquaryClientConfig.MAX_SPEED)).executes(context -> {
					double speed = DoubleArgumentType.getDouble(context, "multiplier");
					ReliquaryClientConfig.setHexSealSpeed(speed);
					return showSpeed(speed);
				}));
	}

	private static int showSpeed(double speed) {
		Minecraft.getInstance().gui.getChat().addMessage(Component.translatable(
				"commands.summy_reliquary.hex_speed", Double.toString(speed)));
		return 1;
	}

	static void receive(HexSealCastMessage packet) {
		changeLevel(Minecraft.getInstance().level);
		if (level == null) return;
		var key = new CastKey(packet.caster(), packet.castTick());
		if (packet.phase() == Phase.CANCEL) {
			CASTS.remove(key);
			return;
		}
		Cast before = CASTS.get(key);
		double speed = before == null ? ReliquaryClientConfig.hexSealSpeed() : before.speed();
		var shape = new HexSealCastGeometry(key.hashCode(), packet.halfAngle(), packet.range());
		CASTS.put(key, new Cast(packet, level.getGameTime(), speed, shape));
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		changeLevel(null);
		if (snapshot != null) {
			snapshot.destroyBuffers();
			snapshot = null;
		}
	}

	private static void changeLevel(ClientLevel current) {
		if (current != level) {
			level = current;
			CASTS.clear();
			deferred = null;
		}
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (SalvationWhiteLayer.inShadowPass()) return;
		Minecraft client = Minecraft.getInstance();
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
			Frame frame = deferred;
			deferred = null;
			if (frame != null && level == client.level) render(client.getMainRenderTarget(), frame);
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		screenTint = 0;
		changeLevel(client.level);
		if (level == null || client.player == null || shader == null || CASTS.isEmpty()) return;
		float partial = event.getPartialTick();
		double now = level.getGameTime() + partial;
		CASTS.values().removeIf(cast -> cast.expired(now));
		if (CASTS.isEmpty()) return;
		var scene = client.getMainRenderTarget();
		var camera = event.getCamera().getPosition();
		var clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
		var vertices = new HexSealCastGeometry.Mesh(clip, camera, scene.viewWidth, scene.viewHeight);
		float tint = 0, distortion = 0;
		List<VerdictEnvironmentLight.Source> lights = new ArrayList<>();
		boolean maskBody = false;
		boolean first = client.options.getCameraType().isFirstPerson();
		for (Cast cast : CASTS.values()) {
			var packet = cast.packet();
			var caster = level.getEntity(packet.caster());
			boolean self = caster == client.player;
			Vec3 origin = packet.origin();
			Vec3 axis = packet.axis();
			if (packet.phase() == Phase.WINDUP && caster != null) {
				origin = caster.getEyePosition(partial);
				axis = caster.getViewVector(partial);
			}
			float age = cast.age(now);
			if (packet.phase() == Phase.WINDUP) {
				float ready = HexSealCastGeometry.smooth(-5, -3.9F, age)
						* (1 - HexSealCastGeometry.smooth(-.24F, 0, age));
				lights.add(VerdictEnvironmentLight.point(Effect.HEX_SEAL, origin.add(axis.scale(.72)), 2.3F, 2.6F,
						.28F * ready, 0, null, 0x9E78DE, .46F, true));
			} else {
				float reach = (float) packet.range() * (.66F + .34F * HexSealCastGeometry.smooth(0, .38F, age));
				float film = HexSealCastGeometry.smooth(0, .25F, age)
						* (1 - HexSealCastGeometry.smooth(1.46F, 5.3F, age));
				float sweep = .24F + .76F * HexSealCastGeometry.smooth(0, 2.7F, age);
				float distanceAlong = reach * sweep;
				float spread = (float) (distanceAlong * Math.sin(packet.halfAngle()));
				Vec3 center = origin.add(axis.scale(distanceAlong * Math.cos(packet.halfAngle())));
				float spill = Mth.clamp((float) packet.range() * .11F, 1.4F, 3.2F);
				lights.add(VerdictEnvironmentLight.disc(Effect.HEX_SEAL, center, axis.normalize(), spread, spill,
						(float) Math.ceil(packet.range() * Math.sin(packet.halfAngle()) + spill), .76F * film, 0xA278E6, .57F));
			}
			float distance = self ? 0 : (float) client.player.getEyePosition(partial).distanceTo(origin);
			float close = 1 - HexSealCastGeometry.smooth(11, 20, distance);
			float personal = self && first ? 0.72F : 1;
			tint = Math.max(tint, cast.tint(age) * close * personal);
			float shake = HexSealCastGeometry.smooth(0, 0.25F, age)
					* (1 - HexSealCastGeometry.smooth(0.6F, 3.2F, age));
			distortion = Math.max(distortion, shake * (1 - HexSealCastGeometry.smooth(1, 14, distance)) * personal);
			cast.shape().draw(vertices, origin, axis, age, self && first);
			maskBody |= self && !first;
		}
		VerdictEnvironmentLight.submit(event, lights);
		screenTint = tint;
		if (vertices.isEmpty() && tint < 0.002F && distortion < 0.002F) return;
		var body = new HexSealCastGeometry.Mesh(clip, camera, scene.viewWidth, scene.viewHeight);
		if (maskBody) {
			var player = client.player;
			float yaw = net.minecraft.util.Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
			HexSealCastGeometry.body(body, player.getPosition(partial), yaw, player.getBbHeight(), player.isCrouching());
		}
		copyDepth(WorldEffectDepth.capture(event));
		deferred = new Frame(vertices, body, tint, distortion, (float) (now % 256), new Matrix4f(clip).invert());
	}

	private static void copyDepth(RenderTarget scene) {
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		try {
			if (snapshot == null || snapshot.width != scene.width || snapshot.height != scene.height
					|| snapshot.isStencilEnabled() != scene.isStencilEnabled()) {
				if (snapshot != null) snapshot.destroyBuffers();
				snapshot = new TextureTarget(scene.width, scene.height, true, Minecraft.ON_OSX);
				if (scene.isStencilEnabled()) snapshot.enableStencil();
			}
			snapshot.copyDepthFrom(scene);
		} finally {
			GlStateManager._bindTexture(texture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
	}

	private static void render(RenderTarget scene, Frame frame) {
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int active = GlStateManager._getActiveTexture();
		GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		int texture0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		GlStateManager._activeTexture(GL13.GL_TEXTURE1);
		int texture1 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		int eqRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
		int eqAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
		int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
		int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
		int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
		int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
		try (var colorMask = org.lwjgl.system.MemoryStack.stackPush()) {
			var color = colorMask.malloc(4);
			GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, color);
			try {
				RenderSystem.disableCull();
				if (!frame.body().isEmpty()) {
					// 遮罩只写入特效自己的深度。法袍与刺刀本体继续按原透明度绘制。
					snapshot.bindWrite(false);
					RenderSystem.enableDepthTest();
					RenderSystem.depthFunc(GL11.GL_LEQUAL);
					RenderSystem.depthMask(true);
					RenderSystem.colorMask(false, false, false, false);
					RenderSystem.disableBlend();
					shader.setSampler("SceneDepth", 0);
					shader.setSampler("SceneColor", 0);
					shader.safeGetUniform("Pass").set(2);
					drawMesh(frame.body());
					RenderSystem.colorMask(true, true, true, true);
				}
				RenderSystem.disableDepthTest();
				RenderSystem.depthMask(false);
				shader.safeGetUniform("Size").set((float) scene.width, (float) scene.height);
				shader.safeGetUniform("InverseClip").set(frame.inverseClip());
				if (frame.tint() >= 0.002F || frame.distortion() >= 0.002F) {
					GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, scene.frameBufferId);
					GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, snapshot.frameBufferId);
					GL30.glBlitFramebuffer(0, 0, scene.width, scene.height, 0, 0, snapshot.width, snapshot.height,
							GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
					scene.bindWrite(false);
					shader.setSampler("SceneColor", snapshot.getColorTextureId());
					EffectPalette.bind(shader, Effect.HEX_SEAL, 0);
					shader.safeGetUniform("Pass").set(1);
					shader.safeGetUniform("Tint").set(frame.tint());
					shader.safeGetUniform("Distortion").set(frame.distortion());
					shader.safeGetUniform("Time").set(frame.time());
					RenderSystem.disableBlend();
					drawMesh(SCREEN);
				}
				if (!frame.light().isEmpty()) {
					scene.bindWrite(false);
					shader.setSampler("SceneDepth", snapshot.getDepthTextureId());
					boolean colored = EffectPalette.bind(shader, Effect.HEX_SEAL, 0);
					shader.safeGetUniform("Pass").set(0);
					EffectPalette.drawScreenLight(shader, colored, () -> submit(frame.light()));
				}
			} finally {
				RenderSystem.colorMask(color.get(0) != 0, color.get(1) != 0, color.get(2) != 0, color.get(3) != 0);
				shader.clear();
				GlStateManager._glUseProgram(program);
				RenderSystem.depthFunc(depthFunc);
				RenderSystem.depthMask(depthMask);
				if (depthTest) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
				if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
				GL20.glBlendEquationSeparate(eqRgb, eqAlpha);
				RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
				if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
				GlStateManager._activeTexture(GL13.GL_TEXTURE0);
				GlStateManager._bindTexture(texture0);
				GlStateManager._activeTexture(GL13.GL_TEXTURE1);
				GlStateManager._bindTexture(texture1);
				GlStateManager._activeTexture(active);
				GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
				GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
			}
		}
	}

	private static void drawMesh(HexSealCastGeometry.Mesh mesh) {
		shader.apply();
		submit(mesh);
	}

	static void submit(HexSealCastGeometry.Mesh mesh) {
		BufferBuilder buffer = Tesselator.getInstance().getBuilder();
		buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
		mesh.emit((x, y, z, u, v, red, green, blue, alpha) ->
				buffer.vertex(x, y, z).uv(u, v).color(red, green, blue, alpha).endVertex());
		BufferUploader.draw(buffer.end());
	}

	private record CastKey(int caster, long tick) {}

	private record Cast(HexSealCastMessage packet, long start, double speed, HexSealCastGeometry shape) {
		float age(double now) {
			float elapsed = (float) Math.max(0, now - start);
			if (packet.phase() == Phase.WINDUP) {
				return -5 * (1 - Math.min(0.99F, elapsed / HexSeal.CAST_WINDUP_TICKS));
			}
			return (float) (elapsed * speed * ReliquaryClientConfig.ACCEPTED_SPEED);
		}

		boolean expired(double now) {
			return packet.phase() == Phase.WINDUP ? now - start > 30 : age(now) >= shape.end();
		}

		float tint(float age) {
			if (age < 0) {
				return 0.30F * HexSealCastGeometry.smooth(-5, -3.95F, age)
						* (1 - HexSealCastGeometry.smooth(-2.05F, -0.55F, age));
			}
			float end = packet.hit() ? shape.end() : 16;
			float peak = HexSealCastGeometry.smooth(0.01F, 0.24F, age);
			float settle = 1 - 0.27F * HexSealCastGeometry.smooth(0.8F, 4.2F, age);
			return peak * settle * (1 - HexSealCastGeometry.smooth(packet.hit() ? 15 : 2.5F, end, age));
		}
	}

	private record Frame(HexSealCastGeometry.Mesh light, HexSealCastGeometry.Mesh body,
			float tint, float distortion, float time, Matrix4f inverseClip) {}
}
