package dev.zeddevstuff.crafted.animation;

public class Easings
{
	private Easings() {}

	public static float linear(float t) { return t; }
	public static float easeInQuad(float t) { return t * t; }
	public static float easeOutQuad(float t) { return t * (2f - t); }
	public static float easeInOutQuad(float t) { return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2f) / 2f; }
	public static float easeInCubic(float t) { return t * t * t; }
	public static float easeOutCubic(float t) { return 1f - (float) Math.pow(1f - t, 3f); }
	public static float easeInOutCubic(float t) { return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3f) / 2f; }
	public static float smoothStep(float t) { return t * t * (3f - 2f * t); }
}
