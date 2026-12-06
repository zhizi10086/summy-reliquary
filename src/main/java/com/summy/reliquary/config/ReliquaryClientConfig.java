package com.summy.reliquary.config;

import net.minecraftforge.common.ForgeConfigSpec;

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
