package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.input.InputHandler;
import dev.zeddevstuff.crafted.types.ColorTheme;
import dev.zeddevstuff.crafted.utils.Reflection;
import dev.zeddevstuff.crafted.utils.Typed;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Collections;
import java.util.List;

/**
 * Context class holding useful data and methods. <br>
 * This is usually tied to a specific screen or UI instance.
 */
public class UIContext
{
	public final Crafted crafted;
	public final InputHandler inputHandler = new InputHandler();
	private final HashMap<String, Object> handlers = new HashMap<>();
	private final HashMap<String, Typed<?>> vars = new HashMap<>();
	private final Deque<BindingScope> bindingScopes = new ArrayDeque<>();
	private final Deque<ObjectContext> objectContexts = new ArrayDeque<>();
	private final Deque<ObjectContext> defaultObjectContexts = new ArrayDeque<>();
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
		var callback = handlers.get(name);
		return callback == null
			? null
			: type.cast(callback);
	}

	public void setVar(String name, Typed<?> value)
	{
		vars.put(name, value);
	}
	public <T> void setVar(String name, Class<T> type, T value)
	{
		vars.put(name, new Typed<>(type, value));
	}
	@SuppressWarnings("unchecked")
	public <T> void setVar(String name, @Nonnull T value)
	{
		vars.put(name, new Typed<>((Class<T>)value.getClass(), value));
	}
	@SuppressWarnings("unchecked")
	public <T> Typed<T> getVar(Class<T> type, String name)
	{
		var result = vars.get(name);
		if (result != null)
		{
			if(!type.isAssignableFrom(result.type))
				return null;
			return (Typed<T>) result;
		}
		return null;
	}
	public <T> Typed<T> getVarOrDefault(Class<T> type, String name, T defaultValue)
	{
		var result = getVar(type, name);
		if(result != null)
			return result;
		var newVar = new Typed<>(type, defaultValue);
		setVar(name, newVar);
		return newVar;
	}

	public void pushBindingScope(BindingScope scope)
	{
		bindingScopes.push(scope);
	}

	public void popBindingScope()
	{
		if(bindingScopes.isEmpty())
			throw new IllegalStateException("No binding scope is active.");
		bindingScopes.pop();
	}

	public void pushObjectContext(Object context)
	{
		objectContexts.push(new ObjectContext(context));
	}

	public void popObjectContext()
	{
		if(objectContexts.isEmpty())
			throw new IllegalStateException("No object context is active.");
		objectContexts.pop();
	}

	public Object getObjectContext()
	{
		return objectContexts.isEmpty() ? null : objectContexts.peek().value();
	}

	public void pushDefaultObjectContext(Object context)
	{
		defaultObjectContexts.push(new ObjectContext(context));
	}

	public void popDefaultObjectContext()
	{
		if(defaultObjectContexts.isEmpty())
			throw new IllegalStateException("No default object context is active.");
		defaultObjectContexts.pop();
	}

	public Object getDefaultObjectContext()
	{
		return defaultObjectContexts.isEmpty() ? null : defaultObjectContexts.peek().value();
	}

	public Object resolveBinding(String name)
	{
		for(var scope : bindingScopes)
		{
			var value = scope.resolve(name);
			if(value != null)
				return value;
		}
		return null;
	}

	public Object resolveContextBinding(String name)
	{
		var contexts = new ArrayList<>();
		if(!objectContexts.isEmpty())
			contexts.add(objectContexts.peek().value());
		if(!defaultObjectContexts.isEmpty())
			contexts.add(defaultObjectContexts.peek().value());
		return resolveContextBindingInContexts(name, contexts);
	}

	public boolean hasContextBinding(String name, Object objectContext)
	{
		return hasContextBindingInContexts(name, Collections.singletonList(objectContext));
	}

	public boolean hasContextBindingInContexts(String name, Iterable<?> objectContexts)
	{
		var dotIndex = name.indexOf('.');
		var firstPart = dotIndex < 0 ? name : name.substring(0, dotIndex);
		for(var objectContext : objectContexts)
			if(Reflection.hasMember(objectContext, firstPart))
				return true;
		if(resolveBinding(name) != null || vars.containsKey(name))
			return true;
		return dotIndex > 0 && vars.containsKey(firstPart);
	}

	public Object resolveContextBinding(String name, Object objectContext)
	{
		return resolveContextBindingInContexts(name, Collections.singletonList(objectContext));
	}

	public Object resolveContextBindingInContexts(String name, Iterable<?> objectContexts)
	{
		var dotIndex = name.indexOf('.');
		var firstPart = dotIndex < 0 ? name : name.substring(0, dotIndex);
		for(var objectContext : objectContexts)
			if(Reflection.hasMember(objectContext, firstPart))
				return Reflection.resolve(objectContext, name);
		var value = resolveBinding(name);
		if(value != null)
			return value;
		var variable = vars.get(name);
		if(variable != null)
			return variable.value;
		if(dotIndex <= 0)
			return null;
		variable = vars.get(name.substring(0, dotIndex));
		return variable == null ? null : Reflection.resolve(variable.value, name.substring(dotIndex + 1));
	}

	private record ObjectContext(Object value) {}
}
