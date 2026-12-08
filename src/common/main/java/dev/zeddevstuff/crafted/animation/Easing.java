package dev.zeddevstuff.crafted.animation;

@FunctionalInterface
public interface Easing
{
	float apply(float progress);
}