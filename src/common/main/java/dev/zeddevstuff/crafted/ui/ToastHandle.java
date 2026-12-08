package dev.zeddevstuff.crafted.ui;

public final class ToastHandle
{
	private final Runnable closeAction;
	private boolean closed;

	public ToastHandle(Runnable closeAction)
	{
		this.closeAction = closeAction;
	}

	public void close()
	{
		if(closed)
			return;
		closed = true;
		closeAction.run();
	}

	public boolean isClosed()
	{
		return closed;
	}
	
}