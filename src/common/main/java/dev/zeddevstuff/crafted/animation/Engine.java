package dev.zeddevstuff.crafted.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class Engine
{
	private final List<Tween<?>> tweens = new ArrayList<>();

	public <T> Tween<T> tween(T from, T to, float duration, Interpolator<T> interpolator, Consumer<T> setter)
	{
		Tween<T> tween = new Tween<>(from, to, duration, interpolator, setter);
		tweens.add(tween);
		return tween;
	}

	public void update(float deltaTime)
	{
		if (!Float.isFinite(deltaTime) || deltaTime < 0f)
			throw new IllegalArgumentException("deltaTime must be finite and non-negative");

		for (Tween<?> tween : List.copyOf(tweens))
			tween.advance(deltaTime);

		tweens.removeIf(Tween::isFinished);
	}

	public void cancelAll()
	{
		for (Tween<?> tween : tweens)
			tween.cancel();
		tweens.clear();
	}

	public int getActiveTweenCount()
	{
		int activeCount = 0;
		for (Tween<?> tween : tweens)
			if (!tween.isFinished())
				activeCount++;
		return activeCount;
	}
}
