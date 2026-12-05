package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.IProp;

import java.util.function.Supplier;

public final class ManualBinding implements AutoCloseable
{
	private final IProp<?> target;
	private final Supplier<?> source;
	private boolean closed;

	public ManualBinding(IProp<?> target, Supplier<?> source)
	{
		this.target = target;
		this.source = source;
	}

	public void refresh()
	{
		if(closed)
			return;
		var value = source.get();
		if(value != null && target.getType() != Object.class && !target.getType().isInstance(value))
			throw new IllegalArgumentException("Invalid bound value for prop " + target.getName() + ": " + value + " (expected type: " + target.getType().getName() + "), but got " + value.getClass().getName());
		setTarget(value);
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	private void setTarget(Object value)
	{
		((IProp)target).set(value);
	}

	@Override
	public void close()
	{
		closed = true;
	}
}