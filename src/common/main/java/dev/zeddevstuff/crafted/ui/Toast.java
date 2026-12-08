package dev.zeddevstuff.crafted.ui;

import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.platform.IText;
import dev.zeddevstuff.crafted.ui.CraftedElement;

import java.util.Objects;
import java.util.function.BiFunction;

public final class Toast
{
	public enum Anchor
	{
		TOP_LEFT, TOP_CENTER, TOP_RIGHT,
		CENTER_LEFT, CENTER, CENTER_RIGHT,
		BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
	}
	public enum FlowDirection { TOP_TO_BOTTOM, BOTTOM_TO_TOP, LEFT_TO_RIGHT, RIGHT_TO_LEFT }

	final IText text;
	final BiFunction<UIContext, ToastContext, CraftedElement> contentFactory;
	final INotifyPropertyChanged dataContext;
	Anchor anchor = Anchor.TOP_CENTER;
	FlowDirection flowDirection = FlowDirection.TOP_TO_BOTTOM;
	float duration = 5f;
	boolean closable = true;
	ToastAnimation animation = ToastAnimation.SLIDE;

	private Toast(IText text, INotifyPropertyChanged dataContext,
		BiFunction<UIContext, ToastContext, CraftedElement> contentFactory)
	{
		this.text = text;
		this.dataContext = dataContext;
		this.contentFactory = contentFactory;
	}

	public static Toast text(IText text)
	{
		return new Toast(Objects.requireNonNull(text, "text"), null, null);
	}

	public static Toast custom(BiFunction<UIContext, ToastContext, CraftedElement> contentFactory)
	{
		return custom(null, contentFactory);
	}

	public static Toast custom(INotifyPropertyChanged dataContext,
		BiFunction<UIContext, ToastContext, CraftedElement> contentFactory)
	{
		return new Toast(null, dataContext, Objects.requireNonNull(contentFactory, "contentFactory"));
	}

	public Toast anchor(Anchor anchor)
	{
		this.anchor = Objects.requireNonNull(anchor, "anchor");
		return this;
	}

	public Toast flow(FlowDirection flowDirection)
	{
		this.flowDirection = Objects.requireNonNull(flowDirection, "flowDirection");
		return this;
	}

	public Toast duration(float seconds)
	{
		if(!Float.isFinite(seconds) || seconds < 0f)
			throw new IllegalArgumentException("duration must be finite and non-negative");
		this.duration = seconds;
		return this;
	}

	public Toast closable(boolean closable)
	{
		this.closable = closable;
		return this;
	}

	public Toast animation(ToastAnimation animation)
	{
		this.animation = Objects.requireNonNull(animation, "animation");
		return this;
	}

	public Anchor getAnchor() { return anchor; }
	public FlowDirection getFlowDirection() { return flowDirection; }
	public float getDuration() { return duration; }
	public boolean isClosable() { return closable; }
	public ToastAnimation getAnimation() { return animation; }
	public IText getText() { return text; }
	public INotifyPropertyChanged getDataContext() { return dataContext; }

	public boolean hasCustomContent()
	{
		return contentFactory != null;
	}

	public CraftedElement createContent(UIContext context, ToastContext toastContext)
	{
		return contentFactory == null ? null : contentFactory.apply(context, toastContext);
	}
}