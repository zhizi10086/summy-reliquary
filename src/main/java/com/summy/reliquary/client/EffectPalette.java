package com.summy.reliquary.client;

import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.config.ReliquaryClientConfig.NearLightMode;
import com.summy.reliquary.config.ReliquaryClientConfig.Palette;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;

/** 世界渲染和配置示意共用的双色取色规则。 */
public final class EffectPalette {
	private EffectPalette() {
	}

	static boolean bind(ShaderInstance shader, Effect effect, double distance) {
		return bind(shader, ReliquaryClientConfig.palette(effect),
				nearProtection(ReliquaryClientConfig.nearLightMode(), distance));
	}

	public static boolean bind(ShaderInstance shader, Palette palette, float nearProtection) {
		shader.safeGetUniform("NearLightProtection").set(nearProtection);
		shader.safeGetUniform("UsePalette").set(palette.enabled() ? 1 : 0);
		if (palette.enabled()) {
			setColor(shader, "PaletteMain", palette.main());
			setColor(shader, "PaletteAccent", palette.accent());
		}
		return palette.enabled();
	}

	public static float nearProtection(NearLightMode mode, double distance) {
		if (!mode.dimmed()) return 0F;
		float t = (float) Mth.clamp((distance - 2.0) / 10.0, 0.0, 1.0);
		return 1.0F - t * t * (3.0F - 2.0F * t);
	}

	/** 染屏按实际覆盖率限制近处亮色，保留混色及透明的边缘轮廓。 */
	static int limitLight(int rgb, float coverage, float protection) {
		float red = (rgb >> 16 & 255) / 255F;
		float green = (rgb >> 8 & 255) / 255F;
		float blue = (rgb & 255) / 255F;
		float luminance = (float) Math.sqrt(.2126F * red * red + .7152F * green * green + .0722F * blue * blue);
		float gain = 1F - .60F * protection * smooth(.52F, .92F, luminance) * smooth(.035F, .65F, coverage);
		return Math.round((rgb >> 16 & 255) * gain) << 16
				| Math.round((rgb >> 8 & 255) * gain) << 8 | Math.round((rgb & 255) * gain);
	}

	private static float smooth(float min, float max, float input) {
		float t = Mth.clamp((input - min) / (max - min), 0F, 1F);
		return t * t * (3F - 2F * t);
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
