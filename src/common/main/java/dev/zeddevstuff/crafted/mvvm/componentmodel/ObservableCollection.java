package dev.zeddevstuff.crafted.mvvm.componentmodel;

import javax.annotation.Nonnull;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;

public final class ObservableCollection<T extends INotifyPropertyChanged> extends AbstractList<T>
{
	private final ArrayList<T> values = new ArrayList<>();
	private final ArrayList<CollectionChangedListener> listeners = new ArrayList<>();

	public ObservableCollection() {}

	public ObservableCollection(Collection<? extends T> values)
	{
		for(var value : values)
			this.values.add(Objects.requireNonNull(value));
	}

	@Override
	public T get(int index)
	{
		return values.get(index);
	}

	@Override
	public int size()
	{
		return values.size();
	}

	public Class<?> getElementType()
	{
		return values.isEmpty() ? null : values.getFirst().getClass();
	}

	@Override
	public boolean add(T value)
	{
		values.add(Objects.requireNonNull(value));
		notifyChanged();
		return true;
	}

	@Override
	public void add(int index, T value)
	{
		values.add(index, Objects.requireNonNull(value));
		notifyChanged();
	}

	@Override
	public boolean addAll(@Nonnull Collection<? extends T> collection)
	{
		if(collection.isEmpty())
			return false;
		for(var value : collection)
			Objects.requireNonNull(value);
		var changed = values.addAll(collection);
		if(changed)
			notifyChanged();
		return changed;
	}

	@Override
	public T set(int index, T value)
	{
		var previous = values.set(index, Objects.requireNonNull(value));
		if(previous != value)
			notifyChanged();
		return previous;
	}

	@Override
	public T remove(int index)
	{
		var removed = values.remove(index);
		notifyChanged();
		return removed;
	}

	@Override
	public void clear()
	{
		if(values.isEmpty())
			return;
		values.clear();
		notifyChanged();
	}

	public void addListener(CollectionChangedListener listener)
	{
		if(!listeners.contains(listener))
			listeners.add(listener);
	}

	public void removeListener(CollectionChangedListener listener)
	{
		listeners.remove(listener);
	}

	private void notifyChanged()
	{
		for(var listener : new ArrayList<>(listeners))
			listener.onCollectionChanged();
	}

	@FunctionalInterface
	public interface CollectionChangedListener
	{
		void onCollectionChanged();
	}
}