package dev.zeddevstuff.crafted.animation;

import java.util.Objects;
import java.util.function.Consumer;

public final class Tween<T>
{
	private T from;
	private T to;
	private final float duration;
	private final Interpolator<T> interpolator;
	private final Consumer<T> setter;
	private Easing easing = Easings::linear;
	private float delay;
	private float elapsed;
	private int remainingRepeats;
	private boolean yoyo;
	private boolean finished;
	private boolean cancelled;
	private Runnable onComplete;

	Tween(T from, T to, float duration, Interpolator<T> interpolator, Consumer<T> setter)
	{
		if (!Float.isFinite(duration) || duration < 0f)
			throw new IllegalArgumentException("duration must be finite and non-negative");
		this.from = Objects.requireNonNull(from, "from");
		this.to = Objects.requireNonNull(to, "to");
		this.duration = duration;
		this.interpolator = Objects.requireNonNull(interpolator, "interpolator");
		this.setter = Objects.requireNonNull(setter, "setter");
	}

	public Tween<T> easing(Easing easing)
	{
		this.easing = Objects.requireNonNull(easing, "easing");
		return this;
	}

	public Tween<T> delay(float delay)
	{
		if (!Float.isFinite(delay) || delay < 0f)
			throw new IllegalArgumentException("delay must be finite and non-negative");
		this.delay = delay;
		return this;
	}

	public Tween<T> repeat(int count)
	{
		if (count < -1)
			throw new IllegalArgumentException("repeat count must be -1 (infinite) or non-negative");
		this.remainingRepeats = count;
		return this;
	}

	public Tween<T> yoyo(boolean yoyo)
	{
		this.yoyo = yoyo;
		return this;
	}

	public Tween<T> onComplete(Runnable onComplete)
	{
		this.onComplete = Objects.requireNonNull(onComplete, "onComplete");
		return this;
	}

	public void cancel()
	{
		cancelled = true;
		finished = true;
	}

	public boolean isComplete()
	{
		return finished && !cancelled;
	}

	public boolean isCancelled()
	{
		return cancelled;
	}

	boolean isFinished()
	{
		return finished;
	}

	void advance(float deltaTime)
	{
		if (finished)
			return;

		float remainingTime = deltaTime;
		if (delay > 0f)
		{
			float consumedDelay = Math.min(delay, remainingTime);
			delay -= consumedDelay;
			remainingTime -= consumedDelay;
			if (delay > 0f)
				return;
		}

		if (duration == 0f)
		{
			setter.accept(to);
			complete();
			return;
		}

		while (true)
		{
			float timeToEnd = duration - elapsed;
			float consumedTime = Math.min(timeToEnd, remainingTime);
			elapsed += consumedTime;
			remainingTime -= consumedTime;

			float progress = Math.min(elapsed / duration, 1f);
			setter.accept(interpolator.interpolate(from, to, easing.apply(progress)));

			if (elapsed < duration)
				return;

			if (remainingRepeats == 0)
			{
				complete();
				return;
			}

			if (remainingRepeats > 0)
				remainingRepeats--;
			elapsed = 0f;
			if (yoyo)
			{
				T previousFrom = from;
				from = to;
				to = previousFrom;
			}
			if (remainingTime <= 0f)
				return;
		}
	}

	private void complete()
	{
		finished = true;
		if (onComplete != null)
			onComplete.run();
	}
}