package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.net.SacredVerdictBlastMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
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
import java.util.List;

/** 在命中点沿视线累积三层光，使用世界深度截断墙后与地底的部分。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SacredVerdictBlastRenderer {
	private static final float DURATION = 15.0F;
	private static final int FIELD_SIZE = 48;
	private static final int ATLAS_COLUMNS = 8;
	private static final List<Blast> BLASTS = new ArrayList<>();
	private static ShaderInstance shader;
	private static DynamicTexture density;
	private static RenderTarget depth;
	private static ClientLevel level;

	private SacredVerdictBlastRenderer() {
	}

	public static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("sacred_verdict_blast"),
				DefaultVertexFormat.POSITION), loaded -> shader = loaded);
	}

	static void receive(SacredVerdictBlastMessage message) {
		ClientLevel current = Minecraft.getInstance().level;
		changeLevel(current);
		if (current != null) {
			BLASTS.add(new Blast(message.center(), message.radius(), current.getGameTime(), ReliquaryClientConfig.verdictSpeed()));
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
		event.getDispatcher().register(Commands.literal("summyreliquary").then(speed));
	}

	private static void showSpeed(double speed) {
		Minecraft.getInstance().gui.getChat().addMessage(Component.translatable(
				"commands.summy_reliquary.verdict_speed", Double.toString(speed)));
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		changeLevel(null);
		if (depth != null) {
			depth.destroyBuffers();
			depth = null;
		}
	}

	private static void changeLevel(ClientLevel current) {
		if (current != level) {
			BLASTS.clear();
			level = current;
		}
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		Minecraft client = Minecraft.getInstance();
		changeLevel(client.level);
		if (level == null || BLASTS.isEmpty()) return;
		double now = level.getGameTime() + event.getPartialTick();
		BLASTS.removeIf(blast -> blast.age(now) >= DURATION);
		if (shader == null || BLASTS.isEmpty()) return;

		var camera = event.getCamera().getPosition();
		Matrix4f view = event.getPoseStack().last().pose();
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(view);
		List<Draw> visible = new ArrayList<>(BLASTS.size());
		for (Blast blast : BLASTS) {
			Vec3 center = blast.center().subtract(camera);
			float age = blast.age(now);
			// 裁掉屏幕外的爆炸，球体穿过近裁切面时由片元着色器完成裁切。
			float extent = blast.radius() * 1.20F;
			Vector4f area = bounds(clip, center, extent);
			if (area != null) visible.add(new Draw(center, blast.radius(), age, area));
		}
		if (visible.isEmpty()) return;
		render(client.getMainRenderTarget(), clip.invert(), visible);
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

	private static void render(RenderTarget scene, Matrix4f inverseClip, List<Draw> visible) {
		int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int activeTexture = GlStateManager._getActiveTexture();
		int[] textures = new int[2];
		for (int slot = 0; slot < textures.length; slot++) {
			GlStateManager._activeTexture(GL13.GL_TEXTURE0 + slot);
			textures[slot] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		}
		GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		boolean testedDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean wroteDepth = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		boolean hadBlend = GL11.glIsEnabled(GL11.GL_BLEND);
		try {
			if (density == null) {
				density = makeDensityAtlas();
			}
			if (depth == null || depth.width != scene.width || depth.height != scene.height
					|| depth.isStencilEnabled() != scene.isStencilEnabled()) {
				if (depth != null) depth.destroyBuffers();
				depth = new TextureTarget(scene.width, scene.height, true, Minecraft.ON_OSX);
				if (scene.isStencilEnabled()) depth.enableStencil();
			}
			// 高品质透明模式此时可能绑定粒子目标。光体仍写入主目标，结束后交回原目标。
			depth.copyDepthFrom(scene);
			scene.bindWrite(false);
			shader.setSampler("SceneDepth", depth.getDepthTextureId());
			shader.setSampler("DensityAtlas", density.getId());
			shader.safeGetUniform("InverseClip").set(inverseClip);
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			int equation = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
			int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
			int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
			int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
			int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
			try {
				for (Draw effect : visible) {
					Vec3 center = effect.center();
					shader.safeGetUniform("Center").set((float) center.x, (float) center.y, (float) center.z);
					shader.safeGetUniform("Radius").set(effect.radius());
					shader.safeGetUniform("Age").set(effect.age());
					shader.apply();
					// 屏幕混色等价于预览中的逐通道 1-(1-背景)*(1-光)。保留目标 Alpha。
					RenderSystem.enableBlend();
					RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
					RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE);
					drawQuad(effect.area());
				}
			} finally {
				shader.clear();
				RenderSystem.blendEquation(equation);
				RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			}
		} finally {
			if (!hadBlend) RenderSystem.disableBlend();
			else RenderSystem.enableBlend();
			if (testedDepth) RenderSystem.enableDepthTest();
			else RenderSystem.disableDepthTest();
			RenderSystem.depthMask(wroteDepth);
			for (int slot = 0; slot < textures.length; slot++) {
				GlStateManager._activeTexture(GL13.GL_TEXTURE0 + slot);
				GlStateManager._bindTexture(textures[slot]);
			}
			GlStateManager._activeTexture(activeTexture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
		}
	}

	private static void drawQuad(Vector4f area) {
		var buffer = Tesselator.getInstance().getBuilder();
		buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		buffer.vertex(area.x, area.y, 0).endVertex();
		buffer.vertex(area.z, area.y, 0).endVertex();
		buffer.vertex(area.z, area.w, 0).endVertex();
		buffer.vertex(area.x, area.w, 0).endVertex();
		BufferUploader.draw(buffer.end());
	}

	private static DynamicTexture makeDensityAtlas() {
		// 每张切片用双线性采样，着色器在相邻切片间插值，还原预览的三维密度场。
		NativeImage image = new NativeImage(FIELD_SIZE * ATLAS_COLUMNS, FIELD_SIZE * (FIELD_SIZE / ATLAS_COLUMNS), false);
		for (int z = 0; z < FIELD_SIZE; z++) {
			for (int y = 0; y < FIELD_SIZE; y++) {
				for (int x = 0; x < FIELD_SIZE; x++) {
					double warp = noise(x * 0.08 + 7.1, y * 0.08, z * 0.08 - 8.6) - 0.5;
					double billow = noise(x * 0.14 + warp * 1.35, y * 0.17 - warp * 1.65, z * 0.14 + 4.5);
					double fold = noise(x * 0.31 - 3.3, y * 0.35, z * 0.29 + warp * 1.8);
					double grain = noise(x * 0.53 + 2.6, y * 0.50, z * 0.51);
					int value = (int) Math.round((billow * 0.44 + fold * 0.43 + grain * 0.13) * 255);
					image.setPixelRGBA(x + FIELD_SIZE * (z % ATLAS_COLUMNS), y + FIELD_SIZE * (z / ATLAS_COLUMNS),
							0xFF000000 | value * 0x010101);
				}
			}
		}
		DynamicTexture texture = new DynamicTexture(image);
		texture.setFilter(true, false);
		return texture;
	}

	private static double noise(double x, double y, double z) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
		double u = smooth(x - ix), v = smooth(y - iy), w = smooth(z - iz);
		double near = mix(mix(lattice(ix, iy, iz), lattice(ix + 1, iy, iz), u),
				mix(lattice(ix, iy + 1, iz), lattice(ix + 1, iy + 1, iz), u), v);
		double far = mix(mix(lattice(ix, iy, iz + 1), lattice(ix + 1, iy, iz + 1), u),
				mix(lattice(ix, iy + 1, iz + 1), lattice(ix + 1, iy + 1, iz + 1), u), v);
		return mix(near, far, w);
	}

	private static double lattice(int x, int y, int z) {
		int hash = x * 1597334677 ^ y * (int) 3812015801L ^ z * 958689481;
		return Integer.toUnsignedLong((hash ^ (hash >>> 16)) * (int) 2246822519L) / 4294967295.0;
	}

	private static double smooth(double unit) {
		return unit * unit * (3 - 2 * unit);
	}

	private static double mix(double from, double to, double amount) {
		return from + (to - from) * amount;
	}

	private record Blast(Vec3 center, float radius, long start, double speed) {
		float age(double now) {
			return (float) (Math.max(0, now - start) * speed);
		}
	}

	private record Draw(Vec3 center, float radius, float age, Vector4f area) {
	}
}
