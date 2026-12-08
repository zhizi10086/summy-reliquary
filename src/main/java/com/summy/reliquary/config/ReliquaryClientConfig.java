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
	public static final ForgeConfigSpec SPEC;
	private static final ForgeConfigSpec.DoubleValue VERDICT_SPEED;
	private static final ForgeConfigSpec.BooleanValue VERDICT_FULL_FLASH;
	private static final ForgeConfigSpec.DoubleValue HEX_SEAL_SPEED;

	private static final ForgeConfigSpec.BooleanValue BEAM_FIRST_PERSON_FLASH;
	private static final ForgeConfigSpec.BooleanValue BEAM_FULL_FLASH;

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
	}

	private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
	private static final Map<Effect, Colors> COLORS = new EnumMap<>(Effect.class);

	public record Palette(boolean enabled, int main, int accent) {
	}

	private record Colors(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.ConfigValue<String> main,
			ForgeConfigSpec.ConfigValue<String> accent) {
	}

	public static Palette palette(Effect effect) {
		Colors colors = COLORS.get(effect);
		return SPEC.isLoaded()
				? new Palette(colors.enabled().get(), rgb(colors.main().get()), rgb(colors.accent().get()))
				: new Palette(false, rgb(effect.main), rgb(effect.accent));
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
		VERDICT_FULL_FLASH = builder.comment("神圣裁决满亮度爆闪。开启后，近处和爆炸范围内也会出现强烈白闪。仅影响本机画面。\n警告：近距离白闪可能引起不适。")
				.translation("config.summy_reliquary.option.effects.sacred_verdict_full_flash")
				.define("sacred_verdict_full_flash", false);
		VERDICT_SPEED = builder.comment("神圣裁决爆炸动画速度。1.0 倍为默认节奏，仅影响本机画面。")
				.translation("config.summy_reliquary.option.effects.sacred_verdict_speed_multiplier")
				.defineInRange("sacred_verdict_speed_multiplier", DEFAULT_SPEED, MIN_SPEED, MAX_SPEED);
		HEX_SEAL_SPEED = builder.comment("厄咒之印爆发和余光的动画速度。1.0 倍为默认节奏，仅影响本机画面。")
				.translation("config.summy_reliquary.option.effects.hex_seal_speed_multiplier")
				.defineInRange("hex_seal_speed_multiplier", DEFAULT_SPEED, MIN_SPEED, MAX_SPEED);
		BEAM_FIRST_PERSON_FLASH = builder.comment("启示之光与恶魔之焰发射时显示第一人称爆闪。仅影响本机画面。\n警告：近距离爆闪可能引起不适。")
				.translation("config.summy_reliquary.option.effects.beam_first_person_flash")
				.define("beam_first_person_flash", false);
		BEAM_FULL_FLASH = builder.comment("启示之光与恶魔之焰发射时使用第三人称满亮度爆闪。仅影响本机画面。\n警告：近距离爆闪可能引起不适。")
				.translation("config.summy_reliquary.option.effects.beam_full_flash")
				.define("beam_full_flash", false);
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

	public static boolean verdictFullFlash() {
		return SPEC.isLoaded() && VERDICT_FULL_FLASH.get();
	}

	public static void setVerdictFullFlash(boolean enabled) {
		VERDICT_FULL_FLASH.set(enabled);
		SPEC.save();
	}

	public static double hexSealSpeed() {
		return SPEC.isLoaded() ? HEX_SEAL_SPEED.get() : DEFAULT_SPEED;
	}

	public static void setHexSealSpeed(double speed) {
		HEX_SEAL_SPEED.set(speed);
		SPEC.save();
	}

	public static boolean beamFirstPersonFlash() {
		return SPEC.isLoaded() && BEAM_FIRST_PERSON_FLASH.get();
	}

	public static boolean beamFullFlash() {
		return SPEC.isLoaded() && BEAM_FULL_FLASH.get();
	}

}
