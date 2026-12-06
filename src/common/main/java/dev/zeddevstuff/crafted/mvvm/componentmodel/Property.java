package dev.zeddevstuff.crafted.mvvm.componentmodel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Property<T>
{
	public final String name;
	public final Class<T> type;
	private T value;

	Property(String name, Class<T> type, T initialValue)
	{
		this.name = name;
		this.type = type;
		this.value = initialValue;
	}

	public T get() { return value; }
	public void set(T newValue)
	{
		if(Objects.equals(value, newValue))
			return;
		T oldValue = this.value;
		this.value = newValue;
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
