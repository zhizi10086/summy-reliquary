package com.summy.reliquary.effect;

/** 圣光与救恩共用的落光节奏。时间以游戏刻计，可在两刻间插值。 */
public final class HolyLightTimeline {
	public static final double STRIKE_TICKS = 8.6;
	public static final int WINDUP_TICKS = 5;
	public static final int INTERRUPT_TICKS = 6;

	private HolyLightTimeline() {}

	public static float lockWhite(double progress, int duration) {
		return (float) clamp(progress / duration);
	}

	public static float strikeWhite(double age) {
		return 1.0F - smooth(age, 1.5, STRIKE_TICKS);
	}

	public static float interruptedWhite(double age, float previous) {
		return previous * (1.0F - smooth(age, 0.0, INTERRUPT_TICKS));
	}

	public static float nearGain(double distance) {
		return 0.44F + 0.56F * smooth(distance, 1.25, 9.0);
	}

	private static float smooth(double value, double from, double to) {
		double t = clamp((value - from) / (to - from));
		return (float) (t * t * (3.0 - 2.0 * t));
	}

	private static double clamp(double value) {
		return Math.max(0.0, Math.min(1.0, value));
	}
}
