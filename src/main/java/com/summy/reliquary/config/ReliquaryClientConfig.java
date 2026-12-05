package com.summy.reliquary.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** 单独保存本机的动画速度，联机时仍可由玩家自行修改。 */
public final class ReliquaryClientConfig {
	public static final double MIN_SPEED = 0.1;
	public static final double MAX_SPEED = 4.0;
	private static final double DEFAULT_SPEED = 0.75;
	public static final ForgeConfigSpec SPEC;
	private static final ForgeConfigSpec.DoubleValue VERDICT_SPEED;

	static {
		var builder = new ForgeConfigSpec.Builder();
		builder.push("effects");
		VERDICT_SPEED = builder.comment("神圣裁决爆炸动画速度。默认 0.75 倍，爆闪约 0.5 秒，尾部光粒约 1.5 秒内散尽，只影响本机画面。")
				.defineInRange("sacred_verdict_speed", DEFAULT_SPEED, MIN_SPEED, MAX_SPEED);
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
}
