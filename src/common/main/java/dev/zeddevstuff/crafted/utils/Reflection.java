package dev.zeddevstuff.crafted.utils;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;

public class Reflection
{
	private static final Map<Class<?>, Map<String, ReflectedPath>> cachedPaths = new java.util.HashMap<>();
	public static boolean hasMember(Object target, String name)
	{
		if(target == null || name == null)
			return false;
		try
		{
			if(name.endsWith("()"))
			{
				String methodName = name.substring(0, name.length() - 2);
				return target.getClass().getMethod(methodName).getParameterCount() == 0;
			}
			getField(target.getClass(), name);
			return true;
		}
		catch (NoSuchFieldException | NoSuchMethodException e)
		{
			return false;
		}
	}

	private static java.lang.reflect.Field getField(Class<?> type, String name) throws NoSuchFieldException
	{
		for(var current = type; current != null; current = current.getSuperclass())
			try
			{
				return current.getDeclaredField(name);
			}
			catch (NoSuchFieldException ignored) {}
		throw new NoSuchFieldException(name);
	}

	public static Object resolve(Object target, String path)
	{
		long startTime = System.nanoTime();
		if(target == null || path == null)
			return null;
		var classPaths = cachedPaths.computeIfAbsent(target.getClass(), ignored -> new java.util.HashMap<>());
		if(classPaths.containsKey(path))
		{
			try
			{
				return classPaths.get(path).get(target);
			}
			catch (Throwable e)
			{
				throw new RuntimeException(e);
			}
		}
		else
		{
			String[] parts = path.split("\\.");
			Object current = target;
			List<MethodHandle> handles = new java.util.ArrayList<>();
			for (String part : parts)
			{
				if (current == null)
					return null;
				try
				{
					if (part.endsWith("()"))
					{
						String methodName = part.substring(0, part.length() - 2);
						var method = current.getClass().getMethod(methodName);
						if(method.getParameterCount() != 0)
							throw new IllegalArgumentException("Method " + methodName + " must have no parameters.");
						method.setAccessible(true);
						var handle = MethodHandles.lookup().unreflect(method);
						handles.add(handle);
						current = handle.invoke(current);
					}
					else
					{
							var field = getField(current.getClass(), part);
						field.setAccessible(true);
						var handle = MethodHandles.lookup().unreflectGetter(field);
						handles.add(handle);
						current = handle.invoke(current);
					}
				}
				catch (Throwable e)
				{
					throw new RuntimeException(e);
				}
			}
			try
			{
						classPaths.put(path, new ReflectedPath(handles.toArray(new MethodHandle[0])));
				long endTime = System.nanoTime();
				System.out.println("Reflection.resolve took " + (endTime - startTime) + " nanoseconds.");
				return current;
			}
			catch (Throwable e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	private record ReflectedPath(MethodHandle[] handles)
	{
		public Object get(Object target)
		{
			Object current = target;
			for (MethodHandle handle : handles)
			{
				if (current == null)
					return null;
				try
				{
					current = handle.invoke(current);
				}
				catch (Throwable e)
				{
					throw new RuntimeException(e);
				}
			}
			return current;
		}
	}
}
