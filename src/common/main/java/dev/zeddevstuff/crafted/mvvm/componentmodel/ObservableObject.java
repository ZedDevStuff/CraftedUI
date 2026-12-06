package dev.zeddevstuff.crafted.mvvm.componentmodel;

import dev.zeddevstuff.crafted.utils.Event;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ObservableObject implements INotifyPropertyChanged, IEventHandlerSource
{
	private final static Object key = new Object();
	private final Event<PropertyChangedEventArgs> propertyChanged = new Event<>(key, PropertyChangedEventArgs.class);
	private final Map<String, Object> handlers = new HashMap<>();

	protected <T> T handle(Class<T> type, String name, T callback)
	{
		handlers.put(name, type.cast(callback));
		return callback;
	}
	@Override
	public <T> T getHandler(Class<T> type, String name)
	{
		var handler = handlers.get(name);
		return handler == null ? null : type.cast(handler);
	}

	@Override
	public Event<PropertyChangedEventArgs> propertyChanged()
	{
		return propertyChanged;
	}
	@Override
	public Property<?> getProperty(String propertyName)
	{
		var property = properties.get(propertyName);
		if(property == null)
			throw new IllegalArgumentException("Property with name '" + propertyName + "' does not exist.");
		return property;
	}
	private final Map<String, Property<?>> properties = new HashMap<>();

	protected <T> Property<T> declare(Class<T> type, String name, T initialValue)
	{
		return registerProperty(name, new Property<>(name, type, initialValue));
	}

	protected <T> Property<T> wrap(Class<T> type, String name, Supplier<T> getter, Consumer<T> setter)
	{
		if(getter == null && setter == null)
			throw new IllegalArgumentException("A wrapped property requires a getter, a setter, or both.");
		return registerProperty(name, new Property<>(name, type, getter, setter));
	}

	protected <T> Property<T> wrap(Class<T> type, String name, Supplier<T> getter)
	{
		return wrap(type, name, getter, null);
	}

	protected <T> Property<T> wrap(Class<T> type, String name, Consumer<T> setter)
	{
		return wrap(type, name, null, setter);
	}

	private <T> Property<T> registerProperty(String name, Property<T> property)
	{
		if(properties.containsKey(name))
			throw new IllegalArgumentException("Property with name '" + name + "' already exists.");
		property.addListener(((prop, oldVal, newVal) -> propertyChanged.fire(key, new PropertyChangedEventArgs(prop.name))));
		properties.put(name, property);
		return property;
	}

	@SuppressWarnings("unchecked")
	protected <T> Property<T> declare(String name, T initialValue)
	{
		if(initialValue == null)
			throw new IllegalArgumentException("A property type is required when the initial value is null.");
		return declare((Class<T>) initialValue.getClass(), name, initialValue);
	}

	protected void onPropertyChanged(String propertyName)
	{
		var property = properties.get(propertyName);
		if(property == null)
			throw new IllegalArgumentException("Property with name '" + propertyName + "' does not exist.");
		property.notifyExternalChange();
	}
}
