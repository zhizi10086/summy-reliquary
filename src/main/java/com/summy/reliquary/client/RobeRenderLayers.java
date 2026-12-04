package com.summy.reliquary.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = SummyReliquary.MOD_ID, value = Dist.CLIENT)
public final class RobeRenderLayers extends RenderType {
	private static final float OPACITY = 0.5F;
	private static final Map<RenderType, RobeRenderLayers> LAYERS = new IdentityHashMap<>();
	private final RenderType base;
	private float red, green, blue, alpha;

	private RobeRenderLayers(RenderType base) {
		super("summy_reliquary_robe", base.format(), base.mode(), base.bufferSize(),
				base.affectsCrumbling(), false, () -> {}, () -> {});
		this.base = base;
	}

	/** 对模型与装备层统一淡化，保留各层原本的贴图、光照和顶点格式。 */
	public static MultiBufferSource translucent(MultiBufferSource buffers) {
		return type -> buffers.getBuffer(LAYERS.computeIfAbsent(type, RobeRenderLayers::new));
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
			event.setResult(Event.Result.DENY);
		}
	}
}
