package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.input.events.IClickEventHandler;
import dev.zeddevstuff.crafted.mvvm.componentmodel.IEventHandlerSource;
import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableObject;
import dev.zeddevstuff.crafted.mvvm.componentmodel.Property;
import dev.zeddevstuff.crafted.mvvm.componentmodel.PropertyChangedEventArgs;
import dev.zeddevstuff.crafted.utils.Event;

import java.util.Objects;

public final class ToastContext implements INotifyPropertyChanged, IEventHandlerSource
{
	private static final String CLOSE_HANDLER = "close";
	private final INotifyPropertyChanged dataContext;
	private final Runnable closeAction;
	private final IClickEventHandler closeHandler;

	public ToastContext(INotifyPropertyChanged dataContext, Runnable closeAction)
	{
		this.dataContext = dataContext == null ? new ObservableObject() : dataContext;
		this.closeAction = Objects.requireNonNull(closeAction, "closeAction");
		this.closeHandler = event -> close();
	}

	public void close()
	{
		closeAction.run();
	}

	public INotifyPropertyChanged getDataContext()
	{
		return dataContext;
	}

	@Override
	public Event<PropertyChangedEventArgs> propertyChanged()
	{
		return dataContext.propertyChanged();
	}

	@Override
	public Property<?> getProperty(String propertyName)
	{
		return dataContext.getProperty(propertyName);
	}

	@Override
	public <T> T getHandler(Class<T> type, String name)
	{
		if(CLOSE_HANDLER.equals(name) && type.isInstance(closeHandler))
			return type.cast(closeHandler);
		if(dataContext instanceof IEventHandlerSource source)
			return source.getHandler(type, name);
		return null;
	}
}