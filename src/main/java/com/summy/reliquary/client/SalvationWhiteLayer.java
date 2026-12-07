package com.summy.reliquary.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.util.SequencedMap;
import java.util.Map;
import java.util.LinkedHashMap;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** 只在原模型的不透明纹理处覆盖白色，并沿用场景深度。 */
public final class SalvationWhiteLayer extends RenderType {
	private static final SequencedMap<RenderType, ByteBufferBuilder> FIXED = new LinkedHashMap<>();
	private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediateWithBuffers(FIXED, new ByteBufferBuilder(256));
	private static final BooleanSupplier SHADER_SHADOW_PASS = findShadowPass();
	private static boolean queued;
	private static ShaderInstance shader;
	private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
	private static final Map<RenderType, ResourceLocation> TEXTURES = new LinkedHashMap<>();
	private static final Function<ResourceLocation, RenderType> LAYERS = Util.memoize(texture ->
			create("summy_reliquary_salvation_white", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
					1536, false, false, CompositeState.builder()
							.setShaderState(SHADER)
							.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
							.setDepthTestState(LEQUAL_DEPTH_TEST)
							.setWriteMaskState(COLOR_WRITE)
							.createCompositeState(false)));

	private SalvationWhiteLayer() {
		super("summy_reliquary_salvation_white", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
				1536, false, false, () -> {}, () -> {});
	}

	public static VertexConsumer buffer(ResourceLocation texture) {
		if (shader == null || inShadowPass()) return null;
		RenderType layer = LAYERS.apply(texture);
		TEXTURES.putIfAbsent(layer, texture);
		FIXED.computeIfAbsent(layer, type -> new ByteBufferBuilder(type.bufferSize()));
		queued = true;
		return BUFFERS.getBuffer(layer);
	}

	/** ???????????????????????????? */
	private static BooleanSupplier findShadowPass() {
		try {
			var type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			var instance = type.getMethod("getInstance").invoke(null);
			var getter = type.getMethod("isRenderingShadowPass");
			return () -> {
				try {
					return (boolean) getter.invoke(instance);
				} catch (ReflectiveOperationException | LinkageError ignored) {
					return false;
				}
			};
		} catch (ReflectiveOperationException | LinkageError ignored) {
			return () -> false;
		}
	}

	static boolean inShadowPass() {
		return SHADER_SHADOW_PASS.getAsBoolean();
	}

	static boolean queued() {
		return queued;
	}

	/** 等光影世界渲染结束，再按云层之前的深度覆盖模型。 */
	static void draw(RenderTarget scene, Matrix4f clip, RenderTarget depth) {
		if (!queued) return;
		shader.safeGetUniform("SceneClip").set(clip);
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		try {
			depth.bindWrite(false);
			// ??????????????????????????
			GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
					GL11.GL_TEXTURE_2D, scene.getColorTextureId(), 0);
			// ??????????????????????????
			var textures = Minecraft.getInstance().getTextureManager();
			TEXTURES.forEach((layer, texture) -> {
				shader.setSampler("Skin", textures.getTexture(texture));
				BUFFERS.endBatch(layer);
			});
		} finally {
			depth.bindWrite(false);
			GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
					GL11.GL_TEXTURE_2D, depth.getColorTextureId(), 0);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
		FIXED.values().forEach(ByteBufferBuilder::close);
		FIXED.clear();
		TEXTURES.clear();
		queued = false;
	}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("salvation_white"),
				DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
	}
}
