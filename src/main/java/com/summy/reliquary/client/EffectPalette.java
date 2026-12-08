package com.summy.reliquary.client;

import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;

/** 世界渲染和配置示意共用的双色取色规则。 */
public final class EffectPalette {
	private EffectPalette() {
	}

	static boolean bind(ShaderInstance shader, Effect effect) {
		var palette = ReliquaryClientConfig.palette(effect);
		shader.safeGetUniform("UsePalette").set(palette.enabled() ? 1 : 0);
		if (palette.enabled()) {
			setColor(shader, "PaletteMain", palette.main());
			setColor(shader, "PaletteAccent", palette.accent());
		}
		return palette.enabled();
	}

	private static void setColor(ShaderInstance shader, String uniform, int rgb) {
		shader.safeGetUniform(uniform).set((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
	}

	public static int color(int main, int accent, float energy) {
		float t = Mth.clamp((energy - .07F) / .85F, 0F, 1F);
		float weight = t * t * (3 - 2 * t);
		return channel(main, accent, 16, weight) << 16
				| channel(main, accent, 8, weight) << 8 | channel(main, accent, 0, weight);
	}

	private static int channel(int main, int accent, int shift, float weight) {
		int high = main >> shift & 255;
		int low = accent >> shift & 255;
		return Math.round((float) Math.sqrt(Mth.lerp(weight, low * low, high * high)));
	}
}
