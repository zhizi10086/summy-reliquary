package com.summy.reliquary.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 单独保存本机的动画速度，联机时仍可由玩家自行修改。 */
public final class ReliquaryClientConfig {
	public static final double MIN_SPEED = 0.1;
	public static final double MAX_SPEED = 4.0;
	public static final ModConfigSpec SPEC;
	private static final ModConfigSpec.DoubleValue VERDICT_SPEED;

	static {
		var builder = new ModConfigSpec.Builder();
		builder.push("effects");
		VERDICT_SPEED = builder.comment("神圣裁决爆炸动画速度。1.0 为原速，只影响本机画面。")
				.defineInRange("sacred_verdict_speed", 1.0, MIN_SPEED, MAX_SPEED);
		builder.pop();
		SPEC = builder.build();
	}

	private ReliquaryClientConfig() {
	}

	public static double verdictSpeed() {
		return SPEC.isLoaded() ? VERDICT_SPEED.get() : 1.0;
	}

	public static void setVerdictSpeed(double speed) {
		VERDICT_SPEED.set(speed);
		SPEC.save();
	}
}
