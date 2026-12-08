package dev.zeddevstuff.crafted.animation;

@FunctionalInterface
public interface Interpolator<T>
{
	Interpolator<Float> FLOAT = (from, to, progress) -> from + (to - from) * progress;
	Interpolator<Double> DOUBLE = (from, to, progress) -> from + (to - from) * progress;
	Interpolator<Integer> INTEGER = (from, to, progress) -> Math.round(from + ((float) to - from) * progress);

	T interpolate(T from, T to, float progress);
}