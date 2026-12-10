package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.NearLightMode;
import com.summy.reliquary.net.SacredVerdictBlastMessage;
import com.summy.reliquary.net.SacredVerdictBlastMessage.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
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
import java.util.Random;

/** 在云层之后合成神圣裁决，以云层之前的世界深度裁切爆闪与光粒。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SacredVerdictBlastRenderer {
	private static final float REFERENCE_SPEED = 0.75F;
	private static final float DURATION = 30.0F;
	private static final float BURST_END = 9.75F;
	private static final float BURST_START = 1.19F;
	private static final float WINDUP_ENVIRONMENT_LIGHT_ENERGY = 0.45F;
	private static final Map<Long, Windup> WINDUPS = new HashMap<>();
	private static final List<Blast> BLASTS = new ArrayList<>();
	private static ShaderInstance shader;

	static ShaderInstance previewShader() { return shader; }
	private static ClientLevel level;
	private static Frame deferred;

	private SacredVerdictBlastRenderer() {
	}

	public static void registerShader(RegisterShadersEvent event) throws IOException {
		VerdictEnvironmentLight.registerShader(event);
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("sacred_verdict_blast"),
				DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
	}

	static void receive(SacredVerdictBlastMessage message) {
		ClientLevel current = Minecraft.getInstance().level;
		changeLevel(current);
		if (current == null) return;
		int seed = Integer.rotateLeft(Long.hashCode(message.castId()) * 0x9E3779B9, 13) & 0xFFFFFF;
		switch (message.phase()) {
			case WINDUP -> WINDUPS.put(message.castId(), new Windup(message.center(), message.radius(),
					current.getGameTime(), seed, message.hitFace()));
			case BURST -> {
				WINDUPS.remove(message.castId());
				BLASTS.add(new Blast(message.center(), message.radius(), current.getGameTime(),
						ReliquaryClientConfig.verdictSpeed(), seed, makeSparks(seed), message.hitFace()));
			}
			case CANCEL -> WINDUPS.remove(message.castId());
		}
	}

	@SubscribeEvent
	public static void onCommands(RegisterClientCommandsEvent event) {
		var speed = Commands.literal("verdict-speed").executes(context -> {
			showSpeed(ReliquaryClientConfig.verdictSpeed());
			return 1;
		}).then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(
				ReliquaryClientConfig.MIN_SPEED, ReliquaryClientConfig.MAX_SPEED)).executes(context -> {
			double selected = DoubleArgumentType.getDouble(context, "multiplier");
			ReliquaryClientConfig.setVerdictSpeed(selected);
			showSpeed(selected);
			return 1;
		}));
		var light = Commands.literal("near-light-mode")
				.executes(context -> showNearLightMode(ReliquaryClientConfig.nearLightMode()));
		for (NearLightMode mode : NearLightMode.values()) {
			light.then(Commands.literal(mode.key()).executes(context -> {
				ReliquaryClientConfig.setNearLightMode(mode);
				return showNearLightMode(mode);
			}));
		}
		var legacyFlash = Commands.literal("verdict-full-flash")
				.executes(context -> showNearLightMode(ReliquaryClientConfig.nearLightMode()))
				.then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context -> {
					if (BoolArgumentType.getBool(context, "enabled")) {
						Minecraft.getInstance().gui.getChat().addMessage(Component.translatable(
								"commands.summy_reliquary.verdict_full_flash.replaced"));
						return 0;
					}
					ReliquaryClientConfig.setNearLightMode(NearLightMode.DIMMED);
					return showNearLightMode(NearLightMode.DIMMED);
				}));
		event.getDispatcher().register(Commands.literal("summyreliquary")
				.then(speed).then(light).then(legacyFlash).then(HexSealCastRenderer.speedCommand()));
	}

	private static int showNearLightMode(NearLightMode mode) {
		var chat = Minecraft.getInstance().gui.getChat();
		String option = ReliquaryClientConfig.NEAR_LIGHT_MODE_TRANSLATION;
		chat.addMessage(Component.translatable("commands.summy_reliquary.near_light_mode",
				Component.translatable(option + "." + mode.key())));
		if (!mode.dimmed()) chat.addMessage(Component.translatable(option + ".warning"));
		return 1;
	}

	private static void showSpeed(double speed) {
		Minecraft.getInstance().gui.getChat().addMessage(Component.translatable(
				"commands.summy_reliquary.verdict_speed", Double.toString(speed)));
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		changeLevel(null);
	}

	private static void changeLevel(ClientLevel current) {
		if (current != level) {
			WINDUPS.clear();
			BLASTS.clear();
			deferred = null;
			VerdictEnvironmentLight.reset();
			level = current;
		}
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (SalvationWhiteLayer.inShadowPass()) return;
		Minecraft client = Minecraft.getInstance();
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
			VerdictEnvironmentLight.render(client.getMainRenderTarget());
			Frame frame = deferred;
			deferred = null;
			if (frame != null && level == client.level) render(client.getMainRenderTarget(), frame);
			return;
		}
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		deferred = null;
		changeLevel(client.level);
		if (level == null || (WINDUPS.isEmpty() && BLASTS.isEmpty())) {
			VerdictEnvironmentLight.capture(event, List.of());
			return;
		}
		double now = level.getGameTime() + event.getPartialTick();
		BLASTS.removeIf(blast -> blast.age(now) >= DURATION);
		// 阶段消息优先。延迟过久时只移除预备光，不在本机自行引爆。
		WINDUPS.values().removeIf(windup -> now - windup.start() >= SacredVerdictBlastMessage.WINDUP_TICKS + 6);
		List<VerdictEnvironmentLight.Source> lights = new ArrayList<>();
		AABB playerBounds = client.player == null ? null : client.player.getBoundingBox();
		for (Windup windup : WINDUPS.values()) {
			float charge = (float) smooth(0, SacredVerdictBlastMessage.WINDUP_TICKS, now - windup.start());
			float effectRadius = (float) windup.radius();
			lights.add(new VerdictEnvironmentLight.Source(windup.center(), effectRadius * (.06F + .44F * charge) * 1.8F,
					effectRadius * 1.2F, WINDUP_ENVIRONMENT_LIGHT_ENERGY * charge * charge, windup.seed(), windup.hitFace()));
		}
		for (Blast blast : BLASTS) {
			float age = blast.age(now);
			float energy = (float) (2.4 * smooth(.7, 1.55, age) * (1 - smooth(4.15, 10.5, age))
					+ .12 * smooth(.7, 1.55, age) * (1 - smooth(5, 20, age)));
			float effectRadius = (float) blast.radius();
			float waveProgress = (float) Mth.clamp((age - BURST_START) / 8.4F, 0.0F, 1.0F);
			float shellProgress = (float) smooth(1.12, 1.58, age);
			float shellRadius = effectRadius * (0.30F + 0.90F * (1.0F - (float) Math.pow(1.0F - waveProgress, 2.23)))
					* (shellProgress > .001F && age < 9.75F ? 1.0F : 0.0F);
			float rayExpansion = 0.61F + 0.39F * (float) smooth(.98, 2.24, age);
			float rayActivation = (float) smooth(.91, 1.24, age) * (1.0F - (float) smooth(2.47, 6.3, age));
			float rayRadius = effectRadius * 2.375F * rayExpansion * rayActivation;
			float coreActive = (float) smooth(.89, 2.05, age) * (1.0F - (float) smooth(2.58, 5.95, age));
			float coreRadius = effectRadius * .84F * (0.65F + 0.43F * (float) smooth(1.56, 2.50, age))
					* (coreActive > .001F ? 1.0F : 0.0F);
			float lightRadius = Math.max(Math.max(shellRadius, rayRadius), coreRadius);
			if (age > 9.75F) {
				lightRadius = effectRadius * (.18F + 1.02F * (1.0F - (float) smooth(9.75, 18.7, age)));
			}
			lights.add(new VerdictEnvironmentLight.Source(blast.center(), Math.max(effectRadius * .08F, lightRadius) * 1.8F,
					effectRadius * 4.5F, energy, blast.seed(), blast.hitFace()));
		}
		VerdictEnvironmentLight.capture(event, lights);
		if (shader == null || (WINDUPS.isEmpty() && BLASTS.isEmpty())) return;

		var camera = event.getCamera().getPosition();
		Matrix4f view = event.getPoseStack().last().pose();
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(view);
		RenderTarget scene = client.getMainRenderTarget();
		List<Draw> visible = new ArrayList<>(BLASTS.size() + WINDUPS.size());
		List<SparkDraw> sparks = new ArrayList<>();
		for (Windup windup : WINDUPS.values()) {
			Vec3 center = windup.center().subtract(camera);
			float radius = (float) windup.radius();
			Vector4f area = bounds(clip, center, radius * 0.50F);
			if (area != null) {
				float age = (float) Math.min(-0.001, now - windup.start() - SacredVerdictBlastMessage.WINDUP_TICKS);
				visible.add(new Draw(center, radius, age, windup.seed(), 0.0F, 0.0F, area));
			}
		}
		for (Blast blast : BLASTS) {
			Vec3 center = blast.center().subtract(camera);
			float age = blast.age(now);
			if (age < BURST_END) {
				float radius = (float) blast.radius();
				float recovery = flashRecovery(blast.center(), blast.radius(), playerBounds, center.length());
				float extent = radius * (recovery > 0 && age < 6.55F ? 2.40F : 1.20F);
				Vector4f area = bounds(clip, center, extent);
				if (area != null) visible.add(new Draw(center, radius, age, blast.seed(), recovery,
						0.24F + 0.76F * recovery, area));
			}
			if (age > 4.3F) collectSparks(blast, age, center, clip, event.getProjectionMatrix(), scene, sparks);
		}
		if (visible.isEmpty() && sparks.isEmpty()) return;
		WorldEffectDepth.capture(event);
		Vector3f right = new Vector3f(view.m00(), view.m10(), view.m20()).normalize();
		Vector3f up = new Vector3f(view.m01(), view.m11(), view.m21()).normalize();
		deferred = new Frame(clip.invert(), right, up, visible, sparks);
	}

	private static float flashRecovery(Vec3 center, double radius, AABB player, double cameraDistance) {
		if (!ReliquaryClientConfig.nearLightMode().dimmed()) return 1.0F;
		// 以玩家碰撞箱与同一个伤害方盒判断，第三人称拉远镜头也不会恢复白核。
		double edgeGap = 4.0;
		if (player != null) {
			double dx = Math.max(player.minX - (center.x + radius), center.x - radius - player.maxX);
			double dy = Math.max(player.minY - (center.y + radius), center.y - radius - player.maxY);
			double dz = Math.max(player.minZ - (center.z + radius), center.z - radius - player.maxZ);
			edgeGap = Math.hypot(Math.hypot(Math.max(0, dx), Math.max(0, dy)), Math.max(0, dz));
		}
		return (float) (smooth(0, 4, edgeGap) * smooth(2, 12, cameraDistance));
	}

	private static Vector4f bounds(Matrix4f clip, Vec3 center, float extent) {
		Vector4f corner = new Vector4f();
		float left = 1, bottom = 1, right = -1, top = -1;
		int inFront = 0;
		for (int i = 0; i < 8; i++) {
			corner.set((float) center.x + ((i & 1) == 0 ? -extent : extent),
					(float) center.y + ((i & 2) == 0 ? -extent : extent),
					(float) center.z + ((i & 4) == 0 ? -extent : extent), 1).mul(clip);
			if (corner.w <= 0.05F) continue;
			inFront++;
			float x = corner.x / corner.w;
			float y = corner.y / corner.w;
			left = Math.min(left, x);
			bottom = Math.min(bottom, y);
			right = Math.max(right, x);
			top = Math.max(top, y);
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
			shader.safeGetUniform("Right").set(frame.right());
			shader.safeGetUniform("Up").set(frame.up());
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			for (Draw effect : frame.visible()) {
				Vec3 center = effect.center();
				shader.safeGetUniform("Center").set((float) center.x, (float) center.y, (float) center.z);
				shader.safeGetUniform("Radius").set(effect.radius());
				shader.safeGetUniform("Age").set(effect.age());
				shader.safeGetUniform("Seed").set(effect.seed());
				shader.safeGetUniform("HotGain").set(effect.hotGain());
				shader.safeGetUniform("ShellGain").set(effect.shellGain());
				boolean recolor = EffectPalette.bind(shader, Effect.SACRED_VERDICT,
						Math.max(0.0, center.length() - effect.radius()));
				EffectPalette.drawScreenLight(shader, recolor, () -> {
					var buffer = Tesselator.getInstance().getBuilder();
					buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
					quad(buffer, effect.area(), -2.0F, 255, 255, 255);
					BufferUploader.draw(buffer.end());
				});
			}
			if (!frame.sparks().isEmpty()) {
				// 每个光粒在着色器内从深度计算距离。
				boolean recolor = EffectPalette.bind(shader, Effect.SACRED_VERDICT, 0);
				EffectPalette.drawScreenLight(shader, recolor, () -> drawSparks(frame.sparks()));
			}
		} finally {
			shader.clear();
			GlStateManager._glUseProgram(program);
			GL20.glBlendEquationSeparate(equationRgb, equationAlpha);
			RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			if (!hadBlend) RenderSystem.disableBlend();
			else RenderSystem.enableBlend();
			if (testedDepth) RenderSystem.enableDepthTest();
			else RenderSystem.disableDepthTest();
			RenderSystem.depthMask(wroteDepth);
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
			GlStateManager._bindTexture(texture);
			GlStateManager._activeTexture(activeTexture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
		}
	}

	static void quad(com.mojang.blaze3d.vertex.BufferBuilder buffer, Vector4f area, float depth,
			int heat, int flicker, int opacity) {
		buffer.vertex(area.x, area.y, depth).uv(-2.5F, -2.5F).color(heat, flicker, 0, opacity).endVertex();
		buffer.vertex(area.z, area.y, depth).uv(2.5F, -2.5F).color(heat, flicker, 0, opacity).endVertex();
		buffer.vertex(area.z, area.w, depth).uv(2.5F, 2.5F).color(heat, flicker, 0, opacity).endVertex();
		buffer.vertex(area.x, area.w, depth).uv(-2.5F, 2.5F).color(heat, flicker, 0, opacity).endVertex();
	}

	private static final List<Spark> PREVIEW_SPARKS = makeSparks(23);

	static void previewSparks(float age, Vec3 center, float radius, Matrix4f clip, Matrix4f projection,
			RenderTarget scene, ShaderInstance shader, boolean recolor) {
		List<SparkDraw> draws = new ArrayList<>();
		collectSparks(new Blast(center, radius, 0, 1, 23, PREVIEW_SPARKS, null), age, center, clip, projection, scene, draws);
		if (!draws.isEmpty()) EffectPalette.drawScreenLight(shader, recolor, () -> drawSparks(draws));
	}

	private static void drawSparks(List<SparkDraw> draws) {
		var mesh = Tesselator.getInstance().getBuilder();
		mesh.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		for (SparkDraw spark : draws) {
			quad(mesh, spark.area(), spark.depth(), spark.heat(), spark.flicker(), spark.opacity());
		}
		BufferUploader.draw(mesh.end());
	}

	private static List<Spark> makeSparks(int seed) {
		Random random = new Random(seed);
		int count = 28 + random.nextInt(7);
		List<Spark> sparks = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			double angle = (i + random.nextDouble()) * 2.399963;
			double y = random.nextDouble() * 1.64 - 0.54;
			double horizontal = Math.sqrt(1 - (y / 1.1) * (y / 1.1));
			Vec3 direction = new Vec3(Math.cos(angle) * horizontal, y, Math.sin(angle) * horizontal);
			sparks.add(new Spark(direction, 4.3 + random.nextDouble() * 4.4, 18 + random.nextDouble() * 10.7,
					1.8 + random.nextDouble() * 3, 2.5 + random.nextDouble() * 4.1, 0.3 + random.nextDouble() * 0.95,
					0.049 + Math.pow(random.nextDouble(), 1.44) * 0.118, random.nextDouble() * 2 * Math.PI,
					3 + random.nextDouble() * 4.8, 0.4 + random.nextDouble() * 0.6));
		}
		return sparks;
	}

	private static void collectSparks(Blast blast, float age, Vec3 center, Matrix4f clip, Matrix4f projection,
			RenderTarget scene, List<SparkDraw> draws) {
		double scale = blast.radius() / 8.0;
		Vector4f projected = new Vector4f();
		for (Spark spark : blast.sparks()) {
			if (age <= spark.born() || age >= spark.end()) continue;
			double elapsed = age - spark.born();
			double progress = elapsed / (spark.end() - spark.born());
			double displacement = spark.start() + spark.travel() * (1 - Math.pow(1 - progress, 3.1));
			Vec3 point = center.add(spark.direction().scale(displacement * scale)).add(0, spark.lift() * progress * scale, 0);
			projected.set((float) point.x, (float) point.y, (float) point.z, 1).mul(clip);
			if (projected.w <= 0.05F) continue;
			float x = projected.x / projected.w;
			float y = projected.y / projected.w;
			float size = (float) (spark.size() * scale);
			float px = 2.5F * Math.max(1.6F / scene.width, projection.m00() * size / projected.w);
			float py = 2.5F * Math.max(1.6F / scene.height, projection.m11() * size / projected.w);
			if (x + px < -1 || x - px > 1 || y + py < -1 || y - py > 1) continue;
			// 用光粒靠近镜头的边缘比较深度，避免擦近平面时闪烁。
			Vec3 front = point.subtract(point.normalize().scale(size * 0.8));
			projected.set((float) front.x, (float) front.y, (float) front.z, 1).mul(clip);
			float depth = projected.w <= 0.05F ? -1 : Math.max(-1, projected.z / projected.w);
			double flicker = 0.24 + 0.76 * Math.pow(0.5 + 0.5 * Math.cos(spark.phase() + elapsed * 2 * Math.PI / spark.period()), 2.1);
			double opacity = smooth(0, 1, elapsed) * (1 - smooth(0.67, 1, progress)) * flicker;
			draws.add(new SparkDraw(new Vector4f(x - px, y - py, x + px, y + py), depth,
					channel(spark.heat()), channel(flicker), channel(opacity)));
		}
	}

	private static double smooth(double from, double to, double value) {
		double t = Math.max(0, Math.min(1, (value - from) / (to - from)));
		return t * t * (3 - 2 * t);
	}

	private static int channel(double value) {
		return (int) Math.round(value * 255);
	}

	private record Frame(Matrix4f inverseClip, Vector3f right, Vector3f up, List<Draw> visible, List<SparkDraw> sparks) {
	}

	private record Windup(Vec3 center, double radius, long start, int seed, Direction hitFace) {
	}

	private record Blast(Vec3 center, double radius, long start, double speed, int seed, List<Spark> sparks, Direction hitFace) {
		float age(double now) {
			return BURST_START + (float) (Math.max(0, now - start) * speed * ReliquaryClientConfig.ACCEPTED_SPEED / REFERENCE_SPEED);
		}
	}

	private record Draw(Vec3 center, float radius, float age, int seed, float hotGain, float shellGain, Vector4f area) {
	}

	private record Spark(Vec3 direction, double born, double end, double start, double travel, double lift,
			double size, double phase, double period, double heat) {
	}

	private record SparkDraw(Vector4f area, float depth, int heat, int flicker, int opacity) {
	}
}
