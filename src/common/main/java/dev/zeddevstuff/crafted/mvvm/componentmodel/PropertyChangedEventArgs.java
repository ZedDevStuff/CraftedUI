package dev.zeddevstuff.crafted.mvvm.componentmodel;

public class PropertyChangedEventArgs
{
	private final String propertyName;
	public String getPropertyName() { return propertyName; }

	public PropertyChangedEventArgs(String propertyName)
	{
		this.propertyName = propertyName;
	}
}
