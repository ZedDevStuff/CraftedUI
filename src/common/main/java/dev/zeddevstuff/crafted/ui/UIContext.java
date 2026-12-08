package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.input.InputHandler;
import dev.zeddevstuff.crafted.mvvm.componentmodel.IEventHandlerSource;
import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.types.ColorTheme;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;

/**
 * Context class holding useful data and methods. <br>
 * This is usually tied to a specific screen or UI instance.
 */
public class UIContext
{
	public final Crafted crafted;
	public final InputHandler inputHandler = new InputHandler();
	private final HashMap<String, Object> handlers = new HashMap<>();
	private final Deque<INotifyPropertyChanged> objectContexts = new ArrayDeque<>();
	private final Deque<INotifyPropertyChanged> defaultObjectContexts = new ArrayDeque<>();
	public ColorTheme theme = ColorTheme.BLUE;
	/**
	 * The renderer to use for future elements created in this context.
	 */
	public String currentRenderer = "default";

	public UIContext()
	{
		this(Crafted.defaultInstance());
	}
	public UIContext(Crafted crafted)
	{
		this.crafted = crafted;
	}

	public <T> void registerHandler(Class<T> type, String name, T callback)
	{
		handlers.put(name, type.cast(callback));
	}
	public boolean unregisterHandler(String name)
	{
		return handlers.remove(name) != null;
	}
	public <T> T getHandler(Class<T> type, String name)
	{
		var objectContext = getObjectContext();
		if(objectContext instanceof IEventHandlerSource source)
		{
			var callback = source.getHandler(type, name);
			if(callback != null)
				return callback;
		}

		var defaultObjectContext = getDefaultObjectContext();
		if(defaultObjectContext instanceof IEventHandlerSource source)
		{
			var callback = source.getHandler(type, name);
			if(callback != null)
				return callback;
		}

		var callback = handlers.get(name);
		return callback == null
			? null
			: type.cast(callback);
	}

	public void pushObjectContext(INotifyPropertyChanged context)
	{
		objectContexts.push(context);
	}

	public void popObjectContext()
	{
		if(objectContexts.isEmpty())
			throw new IllegalStateException("No object context is active.");
		objectContexts.pop();
	}

	public INotifyPropertyChanged getObjectContext()
	{
		return objectContexts.isEmpty() ? null : objectContexts.peek();
	}

	public void pushDefaultObjectContext(INotifyPropertyChanged context)
	{
		defaultObjectContexts.push(context);
	}

	public void popDefaultObjectContext()
	{
		if(defaultObjectContexts.isEmpty())
			throw new IllegalStateException("No default object context is active.");
		defaultObjectContexts.pop();
	}

	public INotifyPropertyChanged getDefaultObjectContext()
	{
		return defaultObjectContexts.isEmpty() ? null : defaultObjectContexts.peek();
	}
}
