package dev.zeddevstuff.crafted.ui;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.Map;

@FunctionalInterface
public interface BindingExtractor
{
	BindingScope extract(Object value);


	class Reflection
	{
		private static Map<Class<?>, Map<String, MethodHandle>> cacheDeclaredFieldsOnly = new java.util.HashMap<>();
		private static Map<Class<?>, Map<String, MethodHandle>> cacheAllFields = new java.util.HashMap<>();
		private static Map<Class<?>, Map<String, MethodHandle>> cacheDeclaredFieldsAndMethods = new java.util.HashMap<>();
		private static Map<Class<?>, Map<String, MethodHandle>> cacheAllFieldsAndMethods = new java.util.HashMap<>();

		public static <T> BindingExtractor of(Class<T> type, boolean declaredMembersOnly, boolean includeMethods)
		{
			try
			{
				Map<String, MethodHandle> handleMap = new java.util.HashMap<>();
				Map<String, MethodHandle> existing = declaredMembersOnly && !includeMethods
					? cacheDeclaredFieldsOnly.get(type)
					: !declaredMembersOnly && !includeMethods
						? cacheAllFields.get(type)
						: declaredMembersOnly
							? cacheDeclaredFieldsAndMethods.get(type)
							: cacheAllFieldsAndMethods.get(type);
				if(existing != null)
				{
					handleMap.putAll(existing);
				}
				else
				{
					for (var field : declaredMembersOnly ? type.getDeclaredFields() : type.getFields())
					{
						field.setAccessible(true);
						handleMap.put(field.getName(), MethodHandles.lookup().unreflectGetter(field));
					}
					if (includeMethods)
						for (var method : declaredMembersOnly ? type.getDeclaredMethods() : type.getMethods())
							if (method.getParameterCount() == 0 && method.getReturnType() != void.class)
							{
								method.setAccessible(true);
								handleMap.put(method.getName(), MethodHandles.lookup().unreflect(method));
							}
					if(declaredMembersOnly && !includeMethods)
						cacheDeclaredFieldsOnly.put(type, handleMap);
					else if(!declaredMembersOnly && !includeMethods)
						cacheAllFields.put(type, handleMap);
					else if(declaredMembersOnly)
						cacheDeclaredFieldsAndMethods.put(type, handleMap);
					else
						cacheAllFieldsAndMethods.put(type, handleMap);
				}

				return target -> new BindingScope(name -> {
					var handle = handleMap.get(name);
					if(handle == null)
						return null;
					try
					{
						return handle.invoke(target);
					}
					catch (Throwable e)
					{
						throw new RuntimeException(e);
					}
				});
			}
			catch (Exception e)
			{
				e.printStackTrace();
			}
			return null;
		}
	}
}