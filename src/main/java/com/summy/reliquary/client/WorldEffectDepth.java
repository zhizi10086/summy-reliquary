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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.io.IOException;

/** 保存世界合成前的逐像素遮挡深度，供合成后的饰品特效共用。 */
@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, value = Dist.CLIENT)
final class WorldEffectDepth {
	private static RenderTarget snapshot;
	private static RenderLevelStageEvent captured;
	private static ShaderInstance mergeShader;

	private WorldEffectDepth() {}

	static RenderTarget capture(RenderLevelStageEvent event) {
		if (captured == event) return snapshot;
		var scene = Minecraft.getInstance().getMainRenderTarget();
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
			// Fabulous 将水和玻璃写入独立地形目标。只在私有副本中保留两者较近的像素深度。
			var translucent = translucentTerrain(event);
			if (translucent != null) merge(translucent);
			captured = event;
			return snapshot;
		} finally {
			GlStateManager._bindTexture(texture);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
	}

	static RenderTarget translucentTerrain(RenderLevelStageEvent event) {
		var scene = Minecraft.getInstance().getMainRenderTarget();
		var target = event.getLevelRenderer().getTranslucentTarget();
		if (mergeShader == null || target == null || target.width != scene.width
				|| target.height != scene.height || target.getDepthTextureId() <= 0) return null;
		return target;
	}

	static void bind(ShaderInstance shader) {
		shader.setSampler("SceneDepth", snapshot.getDepthTextureId());
	}

	/** 用晚阶段世界颜色绘制，并让硬件测试此前保存的深度。 */
	static void draw(RenderTarget scene, RenderTarget depth, Runnable drawEffect) {
		int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		try {
			depth.bindWrite(false);
			GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
					GL11.GL_TEXTURE_2D, scene.getColorTextureId(), 0);
			drawEffect.run();
		} finally {
			depth.bindWrite(false);
			GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
					GL11.GL_TEXTURE_2D, depth.getColorTextureId(), 0);
			GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
			GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
		}
	}

	private static void merge(RenderTarget translucent) {
		int activeTexture = GlStateManager._getActiveTexture();
		GlStateManager._activeTexture(GL13.GL_TEXTURE0);
		int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
		boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		try {
			snapshot.bindWrite(false);
			mergeShader.setSampler("TranslucentDepth", translucent.getDepthTextureId());
			mergeShader.apply();
			RenderSystem.enableDepthTest();
			RenderSystem.depthFunc(GL11.GL_LESS);
			RenderSystem.depthMask(true);
			RenderSystem.disableCull();
			RenderSystem.disableBlend();
			var buffer = Tesselator.getInstance().getBuilder();
			buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
			buffer.vertex(-1, -1, 0).endVertex();
			buffer.vertex(1, -1, 0).endVertex();
			buffer.vertex(1, 1, 0).endVertex();
			buffer.vertex(-1, 1, 0).endVertex();
			BufferUploader.draw(buffer.end());
		} finally {
			mergeShader.clear();
			GlStateManager._glUseProgram(program);
			RenderSystem.depthFunc(depthFunc);
			RenderSystem.depthMask(depthMask);
			if (depthTest) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
			if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
			if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
			GlStateManager._activeTexture(GL13.GL_TEXTURE0);
			GlStateManager._bindTexture(texture);
			GlStateManager._activeTexture(activeTexture);
		}
	}

	static void registerShader(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), SummyReliquary.id("world_effect_depth"),
				DefaultVertexFormat.POSITION), loaded -> mergeShader = loaded);
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		captured = null;
		if (snapshot != null) {
			snapshot.destroyBuffers();
			snapshot = null;
		}
	}
}
