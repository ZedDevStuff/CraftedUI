package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.animation.Engine;
import dev.zeddevstuff.crafted.animation.Interpolator;
import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.platform.ICanvas;
import dev.zeddevstuff.crafted.types.StyleLength4;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.Toast;
import dev.zeddevstuff.crafted.ui.ToastContext;
import dev.zeddevstuff.crafted.ui.ToastHandle;
import dev.zeddevstuff.crafted.ui.UIContext;
import org.appliedenergistics.yoga.YogaFlexDirection;
import org.appliedenergistics.yoga.YogaPositionType;
import org.appliedenergistics.yoga.style.StyleLength;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ToastManager
{
	private static final float EDGE_INSET = 8f;
	private static final float STACK_GAP = 6f;
	private final CraftedRoot root;
	private final Map<GroupKey, ToastStack> stacks = new HashMap<>();

	ToastManager(CraftedRoot root)
	{
		this.root = root;
	}

	ToastHandle show(Toast toast)
	{
		var key = new GroupKey(toast.getAnchor(), toast.getFlowDirection());
		var stack = stacks.computeIfAbsent(key, this::createStack);
		var entry = new ToastEntry(toast, stack);
		var handle = new ToastHandle(entry::dismiss);
		entry.setHandle(handle);
		stack.addChild(entry);
		entry.startEnterAnimation();
		return handle;
	}

	void update(float deltaTime)
	{
		for(var stack : List.copyOf(stacks.values()))
			for(var child : List.copyOf(stack.getChildren()))
			{
				var entry = (ToastEntry) child;
				entry.update(deltaTime);
			}
	}

	void position(float viewportWidth, float viewportHeight)
	{
		for(var entry : stacks.entrySet())
		{
			var stack = entry.getValue();
			var layout = stack.getLayout();
			float x = switch(entry.getKey().anchor)
			{
				case TOP_LEFT, CENTER_LEFT, BOTTOM_LEFT -> EDGE_INSET;
				case TOP_CENTER, CENTER, BOTTOM_CENTER -> (viewportWidth - layout.width) / 2f;
				case TOP_RIGHT, CENTER_RIGHT, BOTTOM_RIGHT -> viewportWidth - layout.width - EDGE_INSET;
			};
			float y = switch(entry.getKey().anchor)
			{
				case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> EDGE_INSET;
				case CENTER_LEFT, CENTER, CENTER_RIGHT -> (viewportHeight - layout.height) / 2f;
				case BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT -> viewportHeight - layout.height - EDGE_INSET;
			};
			stack.left.set(StyleLength.points(Math.max(0f, x)));
			stack.top.set(StyleLength.points(Math.max(0f, y)));
		}
	}

	private ToastStack createStack(GroupKey key)
	{
		var stack = new ToastStack(root.ctx, key.flowDirection);
		root.addChild(stack);
		return stack;
	}

	private void remove(ToastEntry entry)
	{
		var stack = entry.stack;
		stack.removeChild(entry);
		if(stack.getChildren().isEmpty())
		{
			root.removeChild(stack);
			stacks.values().remove(stack);
		}
	}

	private record GroupKey(Toast.Anchor anchor, Toast.FlowDirection flowDirection) {}

	private static final class ToastStack extends Box
	{
		ToastStack(UIContext context, Toast.FlowDirection flowDirection)
		{
			super(context, Map.of());
			positionType.set(YogaPositionType.ABSOLUTE);
			zIndex.set(Integer.MAX_VALUE - 1);
			flexDirection.set(switch(flowDirection)
			{
				case TOP_TO_BOTTOM -> YogaFlexDirection.COLUMN;
				case BOTTOM_TO_TOP -> YogaFlexDirection.COLUMN_REVERSE;
				case LEFT_TO_RIGHT -> YogaFlexDirection.ROW;
				case RIGHT_TO_LEFT -> YogaFlexDirection.ROW_REVERSE;
			});
			gap.set(new dev.zeddevstuff.crafted.types.StyleLength2(
				StyleLength.points(STACK_GAP), StyleLength.points(STACK_GAP)));
		}
	}

	private final class ToastEntry extends Box
	{
		private final Toast toast;
		private final ToastStack stack;
		private final Engine animationEngine = new Engine();
		private ToastHandle handle;
		private float remainingDuration;
		private float slideOffset;
		private float visualScale = 1f;
		private float transitionStartOffset;
		private float transitionTargetOffset;
		private float transitionStartOpacity;
		private float transitionTargetOpacity;
		private float transitionStartScale;
		private float transitionTargetScale;
		private boolean dismissing;
		private boolean removed;
		private final int slideX;
		private final int slideY;

		ToastEntry(Toast toast, ToastStack stack)
		{
			super(root.ctx, Map.of());
			positionType.set(YogaPositionType.RELATIVE);
			this.toast = toast;
			this.stack = stack;
			this.remainingDuration = toast.getDuration();
			switch(toast.getAnchor())
			{
				case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> { slideX = 0; slideY = -1; }
				case CENTER_LEFT, BOTTOM_LEFT -> { slideX = -1; slideY = 0; }
				case CENTER_RIGHT, BOTTOM_RIGHT -> { slideX = 1; slideY = 0; }
				case CENTER, BOTTOM_CENTER -> { slideX = 0; slideY = 1; }
				default -> throw new IllegalStateException("Unknown toast anchor");
			}
			if(toast.hasCustomContent())
			{
				var toastContext = new ToastContext(toast.getDataContext(), this::dismiss);
				CraftedElement content;
				root.ctx.pushObjectContext(toastContext);
				try
				{
					content = toast.createContent(root.ctx, toastContext);
				}
				finally
				{
					root.ctx.popObjectContext();
				}
				if(content == null)
					throw new IllegalArgumentException("Toast content factory returned null");
				content.setDataContext(toastContext);
				addChild(content);
			}
			else
				buildTextContent();
		}

		void setHandle(ToastHandle handle)
		{
			this.handle = handle;
		}

		private void buildTextContent()
		{
			flexDirection.set(YogaFlexDirection.ROW);
			alignItems.set(org.appliedenergistics.yoga.YogaAlign.CENTER);
			gap.set(new dev.zeddevstuff.crafted.types.StyleLength2(
				StyleLength.points(6), StyleLength.points(6)));
			padding.set(new StyleLength4(
				StyleLength.points(6), StyleLength.points(8), StyleLength.points(6), StyleLength.points(8)));
			color.set(ctx.theme.surfaceVariant());

			var text = new Text(ctx, Map.of());
			text.text.set(toast.getText());
			text.textWrap.set(true);
			text.color.set(ctx.theme.onSurface());
			text.width.set(StyleSizeLength.points(220));
			text.flexGrow.set(1f);
			addChild(text);

			if(toast.isClosable())
			{
				var closeButton = new Button(ctx, Map.of("text", "x"));
				closeButton.width.set(StyleSizeLength.points(16));
				closeButton.height.set(StyleSizeLength.points(16));
				closeButton.onClick.set((ClickEvent event) -> dismiss());
				addChild(closeButton);
			}
		}

		void startEnterAnimation()
		{
			var animation = toast.getAnimation();
			setAnimationState(signedOffset(animation.slideDistance()), animation.enterOpacity(), animation.enterScale());
			if(animation.enterDuration() <= 0f)
			{
				setAnimationState(0f, 1f, 1f);
				return;
			}
			animateTo(0f, 1f, 1f, animation.enterDuration(), null);
		}

		void update(float deltaTime)
		{
			if(removed)
				return;
			animationEngine.update(deltaTime);
			if(!dismissing && toast.getDuration() > 0f)
			{
				remainingDuration -= deltaTime;
				if(remainingDuration <= 0f)
					dismiss();
			}
		}

		void dismiss()
		{
			if(dismissing || removed)
				return;
			dismissing = true;
			if(handle != null)
				handle.close();
			animationEngine.cancelAll();
			var animation = toast.getAnimation();
			if(animation.exitDuration() <= 0f)
			{
				removeNow();
				return;
			}
			animateTo(signedOffset(animation.slideDistance()), animation.exitOpacity(), animation.exitScale(),
				animation.exitDuration(), this::removeNow);
		}

		private void animateTo(float targetOffset, float targetOpacity, float targetScale, float duration, Runnable onComplete)
		{
			transitionStartOffset = slideOffset;
			transitionTargetOffset = targetOffset;
			transitionStartOpacity = opacity.get();
			transitionTargetOpacity = targetOpacity;
			transitionStartScale = visualScale;
			transitionTargetScale = targetScale;
			var tween = animationEngine.tween(0f, 1f, duration, Interpolator.FLOAT, this::setTransitionProgress)
				.easing(toast.getAnimation().easing());
			if(onComplete != null)
				tween.onComplete(onComplete);
		}

		private void setTransitionProgress(float progress)
		{
			setAnimationState(
				lerp(transitionStartOffset, transitionTargetOffset, progress),
				lerp(transitionStartOpacity, transitionTargetOpacity, progress),
				lerp(transitionStartScale, transitionTargetScale, progress));
		}

		private static float lerp(float from, float to, float progress)
		{
			return from + (to - from) * progress;
		}

		private void setAnimationState(float offset, float opacity, float scale)
		{
			setSlideOffset(offset);
			this.opacity.set(opacity);
			visualScale = scale;
		}

		private void setSlideOffset(float value)
		{
			slideOffset = value;
			left.set(StyleLength.points(slideX == 0 ? 0f : value));
			top.set(StyleLength.points(slideY == 0 ? 0f : value));
		}

		private float signedOffset(float value)
		{
			return slideX != 0 ? value * slideX : value * slideY;
		}

		@Override
		public void beginRenderSelf(ICanvas canvas)
		{
			super.beginRenderSelf(canvas);
			var layout = getLayout();
			float centerX = layout.x + layout.width / 2f;
			float centerY = layout.y + layout.height / 2f;
			canvas.beginTransform();
			canvas.translate(centerX, centerY);
			canvas.scale(visualScale, visualScale);
			canvas.translate(-centerX, -centerY);
		}

		@Override
		public void afterRenderSelf(ICanvas canvas)
		{
			try
			{
				canvas.endTransform();
			}
			finally
			{
				super.afterRenderSelf(canvas);
			}
		}

		private void removeNow()
		{
			if(removed)
				return;
			removed = true;
			animationEngine.cancelAll();
			ToastManager.this.remove(this);
		}
	}
}