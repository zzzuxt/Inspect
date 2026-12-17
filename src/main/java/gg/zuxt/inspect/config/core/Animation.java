package gg.zuxt.inspect.config.core;

public final class Animation {
	private Animation() {}

	public static float approach(float current, float target, float dt, float tau) {
		return current + (target - current) * factor(dt, tau);
	}

	public static float factor(float dt, float tau) {
		return 1 - (float) Math.exp(-dt / tau);
	}

	public static float advance(float progress, float dt, float duration) {
		return Math.min(1, progress + dt / duration);
	}

	public static float retreat(float progress, float dt, float duration) {
		return Math.max(0, progress - dt / duration);
	}

	public static float clamp(float v, float low, float high) {
		return Math.max(low, Math.min(high, v));
	}

	public static float easeOutCubic(float time) {
		float u = 1 - clamp(time, 0, 1);
		return 1 - u * u * u;
	}

	public static float easeInCubic(float time) {
		time = clamp(time, 0, 1);
		return time * time * time;
	}
}
