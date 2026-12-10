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
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 裁决的客户端局部受光。只读取方块光照和遮挡，颜色合成不回写世界。 */
final class VerdictEnvironmentLight {
	private static final int MAX_LIGHTS = 4;
	private static final int MAX_FIELD_SIZE = 76;
	private static final int SLICES_PER_ROW = 8;
	private static final int NEAR_HALF_SIZE = 12;
	private static final int NEAR_SIZE = NEAR_HALF_SIZE * 2 + 1;
	private static final double FACE_OFFSET = .55;
	private static final Map<Key, Field> FIELDS = new HashMap<>();
	private static ShaderInstance shader;
	private static RenderTarget colorCopy;
	private static Frame deferred;
	private static ClientLevel level;

	private VerdictEnvironmentLight() {}

	record Source(Vec3 center, float radius, float fieldRadius, float energy, int seed, Direction hitFace) {}
	private record Key(Vec3 center, float fieldRadius, int seed) {}
	private record Light(Source source, Field field) {}
	private record Frame(Matrix4f inverseClip, Vec3 camera, List<Light> lights) {}
	private record BlockSample(List<AABB> boxes, int block, int sky) {}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("verdict_environment_light"),
				DefaultVertexFormat.POSITION), loaded -> {
			reset();
			shader = loaded;
		});
	}

	static void reset() {
		deferred = null;
		FIELDS.values().forEach(Field::close);
		FIELDS.clear();
		if (colorCopy != null) colorCopy.destroyBuffers();
		colorCopy = null;
		level = null;
	}

	static void capture(RenderLevelStageEvent event, List<Source> sources) {
		Minecraft client = Minecraft.getInstance();
		if (level != client.level) {
			reset();
			level = client.level;
		}
		deferred = null;
		if (shader == null || level == null) return;
		Vec3 camera = event.getCamera().getPosition();
		int color = EffectPalette.adjustColor(ReliquaryClientConfig.palette(Effect.SACRED_VERDICT), 0xFFF1C9, .82F);
		// 双黑配色没有可用于照亮环境的辐射能量。
		if (color == 0) sources = List.of();
		List<Source> selected = sources.stream().filter(source -> source.energy() > .001F)
				.map(source -> offsetFromSurface(source, client.level))
				.sorted(Comparator.comparingDouble(source -> -priority(source, camera)))
				.limit(MAX_LIGHTS).toList();
		// 同一帧的裁决光源共用方块采样。
		var samples = new Long2ObjectOpenHashMap<BlockSample>();
		List<Light> lights = new ArrayList<>(selected.size());
		for (Source source : selected) {
			Key key = new Key(source.center(), source.fieldRadius(), source.seed());
			Field field = FIELDS.computeIfAbsent(key, ignored -> new Field(source));
			field.update(level, samples);
			lights.add(new Light(source, field));
		}
		FIELDS.entrySet().removeIf(entry -> {
			boolean obsolete = selected.stream().noneMatch(source -> entry.getKey().equals(
					new Key(source.center(), source.fieldRadius(), source.seed())));
			if (obsolete) entry.getValue().close();
			return obsolete;
		});
		if (lights.isEmpty()) return;
		WorldEffectDepth.capture(event);
		Matrix4f clip = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
		deferred = new Frame(clip.invert(), camera, lights);
	}

	private static Source offsetFromSurface(Source source, ClientLevel level) {
		if (source.hitFace() == null) return source;
		Vec3 normal = Vec3.atLowerCornerOf(source.hitFace().getNormal());
		// 狭缝内缩短偏移，避免把光源推入相邻实体方块。
		for (double offset = FACE_OFFSET; offset >= .03; offset *= .5) {
			Vec3 center = source.center().add(normal.scale(offset));
			BlockPos block = BlockPos.containing(center);
			var state = level.getBlockState(block);
			Vec3 local = center.subtract(Vec3.atLowerCornerOf(block));
			boolean occupied = state.canOcclude() && state.getOcclusionShape(level, block).toAabbs().stream()
					.anyMatch(box -> box.contains(local));
			if (!occupied) {
				return new Source(center, source.radius(), source.fieldRadius(), source.energy(), source.seed(), source.hitFace());
			}
		}
		return source;
	}

	private static double priority(Source source, Vec3 camera) {
		double radiusSquared = source.radius() * source.radius();
		return source.energy() * radiusSquared / (radiusSquared + source.center().distanceToSqr(camera));
	}

	static void render(RenderTarget scene) {
		Frame frame = deferred;
		deferred = null;
		if (frame == null || level != Minecraft.getInstance().level) return;
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		int activeTexture = GlStateManager._getActiveTexture();
		int[] textures = new int[7];
		for (int i = 0; i < textures.length; i++) {
			GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
			textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		}
		int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		int lightmap = RenderSystem.getShaderTexture(2);
		boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		try {
			if (colorCopy == null || colorCopy.width != scene.width || colorCopy.height != scene.height) {
				if (colorCopy != null) colorCopy.destroyBuffers();
				colorCopy = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
			}
			// 读写使用不同颜色纹理，避免同一附件的反馈读写。
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, scene.frameBufferId);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, colorCopy.frameBufferId);
			GL30.glBlitFramebuffer(0, 0, scene.width, scene.height, 0, 0, scene.width, scene.height,
					GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
			scene.bindWrite(false);
			shader.setSampler("SceneColor", colorCopy.getColorTextureId());
			WorldEffectDepth.bind(shader);
			// 晚阶段可能已换过材质，显式取得当前游戏的光照贴图。
			Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
			shader.setSampler("WorldLight", RenderSystem.getShaderTexture(2));
			shader.safeGetUniform("InverseClip").set(frame.inverseClip());
			shader.safeGetUniform("LightCount").set(frame.lights().size());
			shader.safeGetUniform("ProtectedExposure").set(ReliquaryClientConfig.nearLightMode().dimmed() ? 1F : 0F);
			int color = EffectPalette.adjustColor(ReliquaryClientConfig.palette(Effect.SACRED_VERDICT), 0xFFF1C9, .82F);
			for (int i = 0; i < MAX_LIGHTS; i++) {
				Light light = frame.lights().get(Math.min(i, frame.lights().size() - 1));
				Source source = light.source();
				Field field = light.field();
				shader.setSampler("LightField" + i, field.texture);
				Vec3 center = source.center().subtract(frame.camera());
				Vec3 origin = field.origin.subtract(frame.camera());
				shader.safeGetUniform("LightCenter" + i).set((float) center.x, (float) center.y, (float) center.z, source.radius());
				shader.safeGetUniform("LightColor" + i).set((color >> 16 & 255) / 255F * source.energy(),
						(color >> 8 & 255) / 255F * source.energy(), (color & 255) / 255F * source.energy());
				shader.safeGetUniform("FieldOrigin" + i).set((float) origin.x, (float) origin.y, (float) origin.z, field.step);
				shader.safeGetUniform("FieldSize" + i).set(field.size);
				Vec3 nearOrigin = field.nearOrigin.subtract(frame.camera());
				shader.safeGetUniform("NearOrigin" + i).set((float) nearOrigin.x, (float) nearOrigin.y, (float) nearOrigin.z);
				Vec3 normal = source.hitFace() == null ? Vec3.ZERO : Vec3.atLowerCornerOf(source.hitFace().getNormal());
				shader.safeGetUniform("LightFace" + i).set((float) normal.x, (float) normal.y, (float) normal.z);
			}
			shader.apply();
			RenderSystem.disableDepthTest();
			RenderSystem.depthMask(false);
			RenderSystem.disableBlend();
			RenderSystem.disableCull();
			var buffer = Tesselator.getInstance().getBuilder();
			buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
			buffer.vertex(-1, -1, 0).endVertex();
			buffer.vertex(1, -1, 0).endVertex();
			buffer.vertex(1, 1, 0).endVertex();
			buffer.vertex(-1, 1, 0).endVertex();
			BufferUploader.draw(buffer.end());
		} finally {
			shader.clear();
			RenderSystem.setShaderTexture(2, lightmap);
			GlStateManager._glUseProgram(program);
			RenderSystem.depthMask(depthMask);
			if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
			if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
			if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
			for (int i = 0; i < textures.length; i++) {
				GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
				GlStateManager._bindTexture(textures[i]);
			}
			GlStateManager._activeTexture(activeTexture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
	}

	/** 使用整格对齐的遮挡体素，并记录场景原有的天空光和方块光。 */
	private static final class Field {
		final Vec3 origin;
		final Vec3 nearOrigin;
		final float step;
		final int size;
		final int width;
		final int height;
		final int coarseHeight;
		final int texture;
		final ByteBuffer data;
		boolean allocated;
		long updated = Long.MIN_VALUE;

		Field(Source source) {
			step = Math.max(1, (float) Math.ceil(source.fieldRadius() * 2 / (MAX_FIELD_SIZE - 4)));
			size = Math.min(MAX_FIELD_SIZE, (int) Math.ceil(source.fieldRadius() * 2 / step) + 4);
			double reach = size * step * .5;
			origin = new Vec3(Math.floor((source.center().x - reach) / step) * step,
					Math.floor((source.center().y - reach) / step) * step, Math.floor((source.center().z - reach) / step) * step);
			nearOrigin = Vec3.atLowerCornerOf(BlockPos.containing(source.center())
					.offset(-NEAR_HALF_SIZE, -NEAR_HALF_SIZE, -NEAR_HALF_SIZE));
			width = (step > 1 ? Math.max(size, NEAR_SIZE) : size) * SLICES_PER_ROW;
			coarseHeight = packedHeight(size);
			height = coarseHeight + (step > 1 ? packedHeight(NEAR_SIZE) : 0);
			texture = GlStateManager._genTexture();
			data = BufferUtils.createByteBuffer(width * height * 4);
		}

		private static int packedHeight(int side) {
			return side * ((side + SLICES_PER_ROW - 1) / SLICES_PER_ROW);
		}

		void update(ClientLevel level, Long2ObjectOpenHashMap<BlockSample> samples) {
			if (updated != Long.MIN_VALUE && level.getGameTime() - updated < 4) return;
			updated = level.getGameTime();
			fill(level, samples, origin, step, size, 0);
			if (step > 1) fill(level, samples, nearOrigin, 1, NEAR_SIZE, coarseHeight);
			int active = GlStateManager._getActiveTexture();
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
			int prior = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
			GlStateManager._bindTexture(texture);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			if (!allocated) {
				GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0,
						GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
				allocated = true;
			} else {
				GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height,
						GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
			}
			GlStateManager._bindTexture(prior);
			GlStateManager._activeTexture(active);
		}

		private void fill(ClientLevel level, Long2ObjectOpenHashMap<BlockSample> samples, Vec3 min,
				float resolution, int side, int rowOffset) {
			BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
			for (int y = 0; y < side; y++) {
				for (int z = 0; z < side; z++) {
					for (int x = 0; x < side; x++) {
						double wx = min.x + (x + .5) * resolution;
						double wy = min.y + (y + .5) * resolution;
						double wz = min.z + (z + .5) * resolution;
						position.set(Mth.floor(wx), Mth.floor(wy), Mth.floor(wz));
						BlockSample sample = samples.get(position.asLong());
						if (sample == null) {
							List<AABB> boxes = List.of();
							int block = 0, sky = 0;
							if (level.hasChunkAt(position)) {
								var state = level.getBlockState(position);
								block = level.getBrightness(LightLayer.BLOCK, position);
								sky = level.getBrightness(LightLayer.SKY, position);
								if (state.canOcclude()) boxes = state.getOcclusionShape(level, position).toAabbs();
							}
							sample = new BlockSample(boxes, block, sky);
							samples.put(position.asLong(), sample);
						}
						boolean opaque = false;
						for (AABB box : sample.boxes()) {
							if (box.contains(wx - position.getX(), wy - position.getY(), wz - position.getZ())) {
								opaque = true;
								break;
							}
						}
						int packedX = z % SLICES_PER_ROW * side + x;
						int packedY = rowOffset + z / SLICES_PER_ROW * side + y;
						int pixel = (packedY * width + packedX) * 4;
						data.put(pixel, (byte) (opaque ? 255 : 0));
						data.put(pixel + 1, (byte) (sample.block() * 17));
						data.put(pixel + 2, (byte) (sample.sky() * 17));
					}
				}
			}
		}

		void close() { GlStateManager._deleteTexture(texture); }
	}
}
