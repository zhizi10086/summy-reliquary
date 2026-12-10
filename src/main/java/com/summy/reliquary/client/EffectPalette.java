package com.summy.reliquary.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryClientConfig.Effect;
import com.summy.reliquary.config.ReliquaryClientConfig.NearLightMode;
import com.summy.reliquary.config.ReliquaryClientConfig.Palette;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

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
			setColor(shader, "OriginalPaletteMain", palette.originalMain());
			setColor(shader, "OriginalPaletteAccent", palette.originalAccent());
			shader.safeGetUniform("PaletteStrength").set(palette.strength());
		}
		return palette.enabled();
	}

	// 先补充背景遮蔽，再按原有滤色方式发光。原色只绘制一次。
	static void drawScreenLight(ShaderInstance shader, boolean recolor, Runnable draw) {
		if (recolor) {
			shader.safeGetUniform("PaletteAttenuationPass").set(1);
			shader.apply();
			RenderSystem.enableBlend();
			RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
			RenderSystem.blendFuncSeparate(GL11.GL_ZERO, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE);
			draw.run();
		}
		shader.safeGetUniform("PaletteAttenuationPass").set(0);
		shader.apply();
		RenderSystem.enableBlend();
		RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
		RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE);
		draw.run();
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

	static int adjustColor(Palette palette, int original, float energy) {
		if (!palette.enabled()) return original;
		int desired = color(palette.main(), palette.accent(), energy);
		int reference = color(palette.originalMain(), palette.originalAccent(), energy);
		float strength = palette.strength();
		return shiftedChannel(original, desired, reference, 16, strength) << 16
				| shiftedChannel(original, desired, reference, 8, strength) << 8
				| shiftedChannel(original, desired, reference, 0, strength);
	}

	private static int shiftedChannel(int original, int desired, int reference, int shift, float strength) {
		int target = desired >> shift & 255;
		int shifted = Mth.clamp((original >> shift & 255) + target - (reference >> shift & 255), 0, 255);
		return Math.round(Mth.lerp(strength, shifted, target));
	}

	private static int channel(int main, int accent, int shift, float weight) {
		int high = main >> shift & 255;
		int low = accent >> shift & 255;
		return Math.round((float) Math.sqrt(Mth.lerp(weight, low * low, high * high)));
	}
}
