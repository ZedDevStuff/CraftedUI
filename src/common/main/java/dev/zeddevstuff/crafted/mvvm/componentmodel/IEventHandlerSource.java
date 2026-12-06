package dev.zeddevstuff.crafted.mvvm.componentmodel;

public interface IEventHandlerSource
{
	<T> T getHandler(Class<T> type, String name);
}