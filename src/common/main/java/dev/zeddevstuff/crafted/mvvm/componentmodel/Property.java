package dev.zeddevstuff.crafted.mvvm.componentmodel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class Property<T>
{
	public final String name;
	public final Class<T> type;
	private T value;
	private final Supplier<T> getter;
	private final Consumer<T> setter;
	private final boolean wrapped;

	Property(String name, Class<T> type, T initialValue)
	{
		this.name = name;
		this.type = type;
		this.value = initialValue;
		this.getter = null;
		this.setter = null;
		this.wrapped = false;
	}

	Property(String name, Class<T> type, Supplier<T> getter, Consumer<T> setter)
	{
		this.name = name;
		this.type = type;
		this.getter = getter;
		this.setter = setter;
		this.wrapped = true;
		this.value = null;
	}

	public boolean isReadable() { return !wrapped || getter != null; }
	public boolean isWritable() { return !wrapped || setter != null; }

	public T get()
	{
		if(!isReadable())
			throw new UnsupportedOperationException("Property '" + name + "' is write-only.");
		if(getter != null)
			value = getter.get();
		return value;
	}
	public void set(T newValue)
	{
		if(!isWritable())
			throw new UnsupportedOperationException("Property '" + name + "' is read-only.");
		if(newValue != null && !type.isInstance(newValue))
			throw new IllegalArgumentException("Invalid value type for property '" + name + "': " + newValue);
		T oldValue = isReadable() ? get() : value;
		if(setter == null)
			value = newValue;
		else
			setter.accept(newValue);
		T newValueAfterSet = isReadable() ? get() : newValue;
		if(Objects.equals(oldValue, newValueAfterSet))
			return;
		value = newValueAfterSet;
		notifyListeners(oldValue, newValueAfterSet);
	}

	void notifyExternalChange()
	{
		T oldValue = value;
		T newValue = getter == null ? value : getter.get();
		value = newValue;
		notifyListeners(oldValue, newValue);
	}

	private void notifyListeners(T oldValue, T newValue)
	{
		var copy = new ArrayList<>(listeners);
		for(var listener : copy)
			listener.onPropertyChanged(this, oldValue, newValue);
	}

	private final List<PropertyChangeListener<T>> listeners = new ArrayList<>();
	public void addListener(PropertyChangeListener<T> listener)
	{
		if(!listeners.contains(listener))
			listeners.add(listener);
	}
	public void removeListener(PropertyChangeListener<T> listener)
	{
		if(listener != null)
			listeners.remove(listener);
	}

	public interface PropertyChangeListener<T>
	{
		void onPropertyChanged(Property<T> property, T oldValue, T newValue);
	}
}
