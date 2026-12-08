package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.animation.Easing;
import dev.zeddevstuff.crafted.animation.Easings;

import java.util.Objects;

public record ToastAnimation(float enterDuration, float exitDuration, float slideDistance, Easing easing)
{
	public static final ToastAnimation NONE = new ToastAnimation(0f, 0f, 0f, Easings::linear);
	public static final ToastAnimation SLIDE = new ToastAnimation(0.18f, 0.15f, 14f, Easings::easeOutCubic);
	//public static final ToastAnimation SLIDE = new ToastAnimation(0.18f * 10, 0.15f * 10, 14f, Easings::easeOutCubic);
	public static final ToastAnimation QUICK_SLIDE = new ToastAnimation(0.1f, 0.1f, 8f, Easings::easeOutCubic);

	public ToastAnimation
	{
		if(!Float.isFinite(enterDuration) || enterDuration < 0f)
			throw new IllegalArgumentException("enterDuration must be finite and non-negative");
		if(!Float.isFinite(exitDuration) || exitDuration < 0f)
			throw new IllegalArgumentException("exitDuration must be finite and non-negative");
		if(!Float.isFinite(slideDistance) || slideDistance < 0f)
			throw new IllegalArgumentException("slideDistance must be finite and non-negative");
		Objects.requireNonNull(easing, "easing");
	}
}