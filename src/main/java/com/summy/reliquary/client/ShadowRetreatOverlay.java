package com.summy.reliquary.client;

import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.LayeredDraw;

/** 撤离范围内的屏幕边缘提示，位置判定以本机角色为准。 */
final class ShadowRetreatOverlay implements LayeredDraw.Layer {
	private static final int RINGS = 16;
	private static final int EDGE_RGB = 0x39205A;
	private static ClientLevel level;
	private static float previous;
	private static float strength;

	static void tick() {
		Minecraft client = Minecraft.getInstance();
		if (level != client.level || client.player == null || client.player.isSpectator()) {
			level = client.level;
			previous = strength = 0;
			return;
		}
		var player = client.player;
		DemonShadow.State retreat = (DemonShadow.State) player;
		int targetId = retreat.summyReliquary$retreatTarget();
		if (targetId < 0) targetId = retreat.summyReliquary$finishedRetreatTarget();
		boolean inside = retreat.summyReliquary$retreatRestricted()
				&& client.level != null && client.level.getEntity(targetId) instanceof LivingEntity target
				&& target.isAlive() && target.position().subtract(player.position()).horizontalDistanceSqr()
				<= DemonShadow.RETREAT_RADIUS * DemonShadow.RETREAT_RADIUS;
		previous = strength;
		strength = Mth.clamp(strength + (inside ? 1.0F / 3.0F : -1.0F / 5.0F), 0, 1);
	}

	@Override
	public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
		Minecraft client = Minecraft.getInstance();
		if (client.level != level || client.player == null || client.options.hideGui || client.screen != null) return;
		float strengthThisFrame = Mth.lerp(partialTick, previous, strength);
		float hexPriority = Mth.clamp(HexSealCastRenderer.screenTint() * 8.0F, 0, 1);
		int peak = Math.round(44 * strengthThisFrame * (1 - hexPriority));
		if (peak <= 0) return;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int marginX = Math.max(RINGS, width / 7);
		int marginY = Math.max(RINGS, height / 5);
		// 四角只画一层，边缘缓慢衰减，画面中央保持原色。
		var palette = ReliquaryClientConfig.palette(Effect.RETREAT_MIST);
		var background = RenderType.guiOverlay();
		float protection = EffectPalette.nearProtection(ReliquaryClientConfig.nearLightMode(), 0);
		for (int ring = 0; ring < RINGS; ring++) {
			int x0 = marginX * ring / RINGS;
			int x1 = marginX * (ring + 1) / RINGS;
			int y0 = marginY * ring / RINGS;
			int y1 = marginY * (ring + 1) / RINGS;
			float fade = 1 - ring / (float) RINGS;
			int rgb = EffectPalette.adjustColor(palette, EDGE_RGB, fade * .42F);
			int alpha = Math.round(peak * fade * fade);
			if (palette.enabled()) rgb = EffectPalette.limitLight(rgb, alpha / 255F, protection * palette.strength());
			int color = (alpha << 24) | rgb;
			// 边缘染色只写颜色，避免底层色块挡住后续 HUD 字体。
			graphics.fill(background, x0, y0, width - x0, y1, color);
			graphics.fill(background, x0, height - y1, width - x0, height - y0, color);
			graphics.fill(background, x0, y1, x1, height - y1, color);
			graphics.fill(background, width - x1, y1, width - x0, height - y1, color);
		}
	}
}
