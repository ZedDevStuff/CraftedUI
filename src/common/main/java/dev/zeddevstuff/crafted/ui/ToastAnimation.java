package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.animation.Easing;
import dev.zeddevstuff.crafted.animation.Easings;

import java.util.Objects;

public record ToastAnimation(
	float enterDuration,
	float exitDuration,
	float slideDistance,
	float enterOpacity,
	float exitOpacity,
	float enterScale,
	float exitScale,
	Easing easing)
{
	public static final ToastAnimation NONE = new ToastAnimation(0f, 0f, 0f, 1f, 1f, 1f, 1f, Easings::linear);
	public static final ToastAnimation SLIDE = new ToastAnimation(0.18f, 0.15f, 14f, 1f, 1f, 1f, 1f, Easings::easeOutCubic);
	public static final ToastAnimation QUICK_SLIDE = new ToastAnimation(0.1f, 0.1f, 8f, 1f, 1f, 1f, 1f, Easings::easeOutCubic);
	public static final ToastAnimation SLIDE_FADE_SCALE = new ToastAnimation(0.18f, 0.15f, 14f, 0f, 0f, 0.9f, 0.95f, Easings::easeOutCubic);

	public ToastAnimation(float enterDuration, float exitDuration, float slideDistance, Easing easing)
	{
		this(enterDuration, exitDuration, slideDistance, 1f, 1f, 1f, 1f, easing);
	}

	public ToastAnimation
	{
		if(!Float.isFinite(enterDuration) || enterDuration < 0f)
			throw new IllegalArgumentException("enterDuration must be finite and non-negative");
		if(!Float.isFinite(exitDuration) || exitDuration < 0f)
			throw new IllegalArgumentException("exitDuration must be finite and non-negative");
		if(!Float.isFinite(slideDistance) || slideDistance < 0f)
			throw new IllegalArgumentException("slideDistance must be finite and non-negative");
		if(!Float.isFinite(enterOpacity) || enterOpacity < 0f || enterOpacity > 1f)
			throw new IllegalArgumentException("enterOpacity must be finite and between 0 and 1");
		if(!Float.isFinite(exitOpacity) || exitOpacity < 0f || exitOpacity > 1f)
			throw new IllegalArgumentException("exitOpacity must be finite and between 0 and 1");
		if(!Float.isFinite(enterScale) || enterScale < 0f)
			throw new IllegalArgumentException("enterScale must be finite and non-negative");
		if(!Float.isFinite(exitScale) || exitScale < 0f)
			throw new IllegalArgumentException("exitScale must be finite and non-negative");
		Objects.requireNonNull(easing, "easing");
	}
}