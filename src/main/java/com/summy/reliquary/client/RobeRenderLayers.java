package com.summy.reliquary.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;

@EventBusSubscriber(modid = SummyReliquary.MOD_ID, value = Dist.CLIENT)
public final class RobeRenderLayers extends RenderType {
	private static final float OPACITY = 0.35F;
	private static final Map<RenderType, RobeRenderLayers> LAYERS = new IdentityHashMap<>();
	private static final Set<RenderType> GLINT_LAYERS = Set.of(armorEntityGlint(),
			glintTranslucent(), glint(), entityGlint(), entityGlintDirect());
	private static final ArrayDeque<TranslucentBuffers> AVAILABLE_BUFFERS = new ArrayDeque<>();
	private final RenderType base;
	private float red, green, blue, alpha;

	private RobeRenderLayers(RenderType base) {
		super("summy_reliquary_robe", base.format(), base.mode(), base.bufferSize(),
				base.affectsCrumbling(), false, () -> {}, () -> {});
		this.base = base;
	}

	/** 为一次人物渲染借用独立缓冲，嵌套渲染也各自持有一组。 */
	public static TranslucentBuffers borrowBuffers() {
		var buffers = AVAILABLE_BUFFERS.pollFirst();
		return buffers == null ? new TranslucentBuffers() : buffers;
	}

	public static final class TranslucentBuffers implements MultiBufferSource, AutoCloseable {
		private final SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers = new LinkedHashMap<>();
		private final BufferSource source = MultiBufferSource.immediateWithBuffers(fixedBuffers, new ByteBufferBuilder(256));

		private TranslucentBuffers() {}

		@Override
		public VertexConsumer getBuffer(RenderType type) {
			var layer = LAYERS.computeIfAbsent(type, RobeRenderLayers::new);
			// 本体和光效会同时写入，包装后的每个类型都必须有自己的固定缓冲。
			fixedBuffers.computeIfAbsent(layer, key -> new ByteBufferBuilder(key.bufferSize()));
			return source.getBuffer(layer);
		}

		@Override
		public void close() {
			// 光效依赖本体深度，先提交本体，最后再绘制所有光效。
			for (RenderType type : fixedBuffers.keySet()) {
				if (!GLINT_LAYERS.contains(((RobeRenderLayers) type).base)) {
					source.endBatch(type);
				}
			}
			source.endBatch();
			AVAILABLE_BUFFERS.addFirst(this);
		}
	}

	@Override
	public void setupRenderState() {
		base.setupRenderState();
		float[] color = RenderSystem.getShaderColor();
		red = color[0];
		green = color[1];
		blue = color[2];
		alpha = color[3];
		RenderSystem.setShaderColor(red, green, blue, alpha * OPACITY);
		TRANSLUCENT_TRANSPARENCY.setupRenderState();
	}

	@Override
	public void clearRenderState() {
		TRANSLUCENT_TRANSPARENCY.clearRenderState();
		RenderSystem.setShaderColor(red, green, blue, alpha);
		base.clearRenderState();
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void hideName(RenderNameTagEvent event) {
		if (event.getEntity() instanceof Player player && DemonShadow.hidden(player)) {
			event.setCanRender(TriState.FALSE);
		}
	}
}
