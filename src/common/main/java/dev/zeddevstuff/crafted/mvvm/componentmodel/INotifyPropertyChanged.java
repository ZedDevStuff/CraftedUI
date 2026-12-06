package dev.zeddevstuff.crafted.mvvm.componentmodel;

import dev.zeddevstuff.crafted.utils.Event;

public interface INotifyPropertyChanged
{
	Event<PropertyChangedEventArgs> propertyChanged();
	Property<?> getProperty(String propertyName);
}
