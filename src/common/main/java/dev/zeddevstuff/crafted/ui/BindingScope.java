package dev.zeddevstuff.crafted.ui;

import java.util.Map;
import java.util.function.Function;
import dev.zeddevstuff.crafted.utils.Reflection;

public final class BindingScope
{
	private final Function<String, Object> resolver;
	private final String prefix;

	public BindingScope(Function<String, Object> resolver)
	{
		this(resolver, "");
	}

	public BindingScope(Map<String, ?> values)
	{
		this(values::get);
	}

	public BindingScope(Function<String, Object> resolver, String prefix)
	{
		this.resolver = resolver;
		this.prefix = prefix == null ? "" : prefix;
	}

	public Object resolve(String name)
	{
		var value = resolver.apply(name);
		if(value != null)
			return value;
		if(!prefix.isEmpty())
		{
			value = resolver.apply(prefix + name);
			if(value != null)
				return value;
		}
		return resolveNestedPath(name);
	}

	private Object resolveNestedPath(String name)
	{
		var dotIndex = name.indexOf('.');
		if(dotIndex <= 0)
			return null;
		var target = resolver.apply(name.substring(0, dotIndex));
		return target == null ? null : Reflection.resolve(target, name.substring(dotIndex + 1));
	}

	public String getPrefix()
	{
		return prefix;
	}
}