package dev.zeddevstuff.crafted.mvvm.componentmodel;

import dev.zeddevstuff.crafted.utils.Event;

import java.util.HashMap;
import java.util.Map;

public class ObservableObject implements INotifyPropertyChanged
{
	private final static Object key = new Object();
	private final Event<PropertyChangedEventArgs> propertyChanged = new Event<>(key, PropertyChangedEventArgs.class);
	@Override
	public Event<PropertyChangedEventArgs> propertyChanged()
	{
		return propertyChanged;
	}
	private final Map<String, Property<?>> properties = new HashMap<>();

	protected <T> Property<T> declare(Class<T> type, String name, T initialValue)
	{
		if(properties.containsKey(name))
			throw new IllegalArgumentException("Property with name '" + name + "' already exists.");
		var property = new Property<>(name, type, initialValue);
		property.addListener(((prop, oldVal, newVal) -> propertyChanged.fire(key, new PropertyChangedEventArgs(prop.name))));
		properties.put(name, property);
		return property;
	}

	protected void onPropertyChanged(String propertyName)
	{
		if(!properties.containsKey(propertyName))
			throw new IllegalArgumentException("Property with name '" + propertyName + "' does not exist.");
		propertyChanged.fire(key, new PropertyChangedEventArgs(propertyName));
	}
}
