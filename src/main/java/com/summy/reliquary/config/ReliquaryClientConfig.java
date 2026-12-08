package com.summy.reliquary.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Pattern;

/** 保存本机的特效设置，联机时仍可由玩家自行修改。 */
public final class ReliquaryClientConfig {
	public static final double MIN_SPEED = 0.1;
	public static final double MAX_SPEED = 4.0;
	public static final double ACCEPTED_SPEED = 0.6;
	private static final double DEFAULT_SPEED = 1.0;
	static final String VERDICT_SPEED_PATH = "effects.sacred_verdict_speed";
	static final String VERDICT_MULTIPLIER_PATH = "effects.sacred_verdict_speed_multiplier";
	static final String NEAR_LIGHT_MODE_PATH = "effects.near_light_mode";
	public static final String NEAR_LIGHT_MODE_TRANSLATION = "config.summy_reliquary.option.effects.near_light_mode";
	public static final ForgeConfigSpec SPEC;
	private static final ForgeConfigSpec.ConfigValue<String> NEAR_LIGHT_MODE;
	private static final ForgeConfigSpec.DoubleValue VERDICT_SPEED;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_SPEED;


	public enum NearLightMode {
		DIMMED("dimmed"),
		FULL("full"),
		FULL_WITH_FIRST_PERSON("full_with_first_person");

		private final String key;

		NearLightMode(String key) {
			this.key = key;
		}

		public String key() {
			return key;
		}

		public boolean dimmed() {
			return this == DIMMED;
		}

		public boolean firstPersonFlash() {
			return this == FULL_WITH_FIRST_PERSON;
		}

		private static final Map<String, NearLightMode> BY_KEY =
				Map.of(DIMMED.key, DIMMED, FULL.key, FULL, FULL_WITH_FIRST_PERSON.key, FULL_WITH_FIRST_PERSON);

		public static NearLightMode fromKey(String key) {
			return key == null ? DIMMED : BY_KEY.getOrDefault(key, DIMMED);
		}
	}

	public enum Effect {
		SACRED_VERDICT("#FFF5E0", "#EAA542"),
		DIVINE_BARRIER("#FFF3CB", "#C88935"),
		REVELATION("#FFFFFF", "#EFC45C"),
		DEMON_FLAME("#FF7357", "#8A132D"),
		HOLY_LIGHT("#FFFFFF", "#C0E8FF"),
		SALVATION("#FFFFFF", "#79CBEA"),
		HEX_SEAL("#CA9CFF", "#4A197F"),
		RETREAT_MIST("#BB9EFF", "#492B77"),
		VENGEFUL_SPIRIT("#FF9696", "#A01D39"),
		SPEAR_IMPACT("#FFF7DD", "#EFA848"),
		SHADOW_FINISHER("#DEB4FF", "#7228A5");

		private final String main;
		private final String accent;

		Effect(String main, String accent) {
			this.main = main;
			this.accent = accent;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		public Palette renderPalette(boolean enabled, int mainColor, int accentColor) {
			int originalMain = rgb(main);
			int originalAccent = rgb(accent);
			boolean recolor = enabled && (mainColor != originalMain || accentColor != originalAccent);
			return new Palette(recolor, mainColor, accentColor, originalMain, originalAccent);
		}
	}

	private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
	private static final Map<Effect, Colors> COLORS = new EnumMap<>(Effect.class);

	public record Palette(boolean enabled, int main, int accent, int originalMain, int originalAccent) {
		public float strength() {
			int delta = Math.max(maxChannelDistance(main, originalMain), maxChannelDistance(accent, originalAccent));
			float t = Math.min(delta / 128F, 1F);
			return t * t * (3F - 2F * t);
		}

		private static int maxChannelDistance(int color, int original) {
			int red = Math.abs((color >> 16 & 255) - (original >> 16 & 255));
			int green = Math.abs((color >> 8 & 255) - (original >> 8 & 255));
			int blue = Math.abs((color & 255) - (original & 255));
			return Math.max(red, Math.max(green, blue));
		}
	}

	private record Colors(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.ConfigValue<String> main,
			ForgeConfigSpec.ConfigValue<String> accent) {
	}

	public static Palette palette(Effect effect) {
		Colors colors = COLORS.get(effect);
		return SPEC.isLoaded()
				? effect.renderPalette(colors.enabled().get(), rgb(colors.main().get()), rgb(colors.accent().get()))
				: effect.renderPalette(false, rgb(effect.main), rgb(effect.accent));
	}

	public static boolean isColor(Object value) {
		return value instanceof String color && HEX_COLOR.matcher(color).matches();
	}

	public static int rgb(String hex) {
		return Integer.parseInt(hex.substring(1), 16);
	}

	static {
		var builder = new ForgeConfigSpec.Builder();
		builder.translation("config.summy_reliquary.group.effects").push("effects");
		NEAR_LIGHT_MODE = builder.comment("控制本机近处强光。dimmed 减弱近处强光，full 显示满亮爆闪，full_with_first_person 还会显示射线的第一人称爆闪。\n警告：满亮爆闪可能引起不适。")
				.translation(NEAR_LIGHT_MODE_TRANSLATION)
				.define("near_light_mode", NearLightMode.DIMMED.key(), value ->
						value instanceof String key && NearLightMode.BY_KEY.containsKey(key));
		VERDICT_SPEED = builder.comment("神圣裁决爆炸动画速度。1.0 倍为默认节奏，仅影响本机画面。")
				.translation("config.summy_reliquary.option.effects.sacred_verdict_speed_multiplier")
				.defineInRange("sacred_verdict_speed_multiplier", DEFAULT_SPEED, MIN_SPEED, MAX_SPEED);
		HEX_SEAL_SPEED = builder.comment("厄咒之印爆发和余光的动画速度。1.0 倍为默认节奏，仅影响本机画面。")
				.translation("config.summy_reliquary.option.effects.hex_seal_speed_multiplier")
				.defineInRange("hex_seal_speed_multiplier", DEFAULT_SPEED, MIN_SPEED, MAX_SPEED);
		builder.translation("config.summy_reliquary.group.effects.colors").push("colors");
		for (Effect effect : Effect.values()) {
			builder.translation("config.summy_reliquary.group.effects.colors." + effect.key()).push(effect.key());
			var enabled = builder.comment("启用此特效的自定义双色，仅影响本机画面。")
					.translation("config.summy_reliquary.option.effects.colors.enabled").define("enabled", false);
			var main = builder.comment("光核和较亮区域的颜色，格式为 #RRGGBB。")
					.translation("config.summy_reliquary.option.effects.colors.main")
					.define("main", effect.main, ReliquaryClientConfig::isColor);
			var accent = builder.comment("余光和较暗区域的颜色，格式为 #RRGGBB。")
					.translation("config.summy_reliquary.option.effects.colors.accent")
					.define("accent", effect.accent, ReliquaryClientConfig::isColor);
			COLORS.put(effect, new Colors(enabled, main, accent));
			builder.pop();
		}
		builder.pop();
		builder.pop();
		SPEC = builder.build();
	}

	private ReliquaryClientConfig() {
	}

	public static double verdictSpeed() {
		return SPEC.isLoaded() ? VERDICT_SPEED.get() : DEFAULT_SPEED;
	}

	public static void setVerdictSpeed(double speed) {
		VERDICT_SPEED.set(speed);
		SPEC.save();
	}

	public static NearLightMode nearLightMode() {
		return SPEC.isLoaded() ? NearLightMode.fromKey(NEAR_LIGHT_MODE.get()) : NearLightMode.DIMMED;
	}

	public static void setNearLightMode(NearLightMode mode) {
		NEAR_LIGHT_MODE.set(mode.key());
		SPEC.save();
	}

	public static double hexSealSpeed() {
		return SPEC.isLoaded() ? HEX_SEAL_SPEED.get() : DEFAULT_SPEED;
	}

	public static void setHexSealSpeed(double speed) {
		HEX_SEAL_SPEED.set(speed);
		SPEC.save();
	}


}
