package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.Prop;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.input.ImportantKeys;
import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.input.events.FocusEvent;
import dev.zeddevstuff.crafted.input.events.KeyEvent;
import dev.zeddevstuff.crafted.input.events.MouseEvent;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.Parsers;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.input.events.IClickEventHandler;
import dev.zeddevstuff.crafted.mvvm.componentmodel.IEventHandlerSource;
import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableObject;
import dev.zeddevstuff.crafted.mvvm.componentmodel.Property;
import dev.zeddevstuff.crafted.mvvm.componentmodel.PropertyChangedEventArgs;
import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.types.PopoverPlacement;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.utils.Event;
import org.appliedenergistics.yoga.YogaPositionType;
import org.appliedenergistics.yoga.style.StyleLength;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.Map;

@DefineElement("Popover")
@Description("Displays floating content anchored to a trigger element")
public class Popover extends Box implements ITemplateConsumer
{
	@Description("Preferred location around the trigger. Auto flips above when there is not enough room below")
	public final Prop<PopoverPlacement> placement = registerProp(PopoverPlacement.class, "placement", PopoverPlacement.AUTO, Parsers::parsePopoverPlacement);
	@Description("Match the popover panel width to its trigger element. This takes precedence over matchParentWidth")
	public final Prop<Boolean> matchAnchorWidth = registerProp("matchAnchorWidth", false, Parsers::parseBoolean);
	@Description("Match the popover panel height to its trigger element. This takes precedence over matchParentHeight")
	public final Prop<Boolean> matchAnchorHeight = registerProp("matchAnchorHeight", false, Parsers::parseBoolean);
	@Description("Match the popover panel width to its parent's inner width, so percentage-sized content uses that width")
	public final Prop<Boolean> matchParentWidth = registerProp("matchParentWidth", false, Parsers::parseBoolean);
	@Description("Match the popover panel height to its parent's inner height, so percentage-sized content uses that height")
	public final Prop<Boolean> matchParentHeight = registerProp("matchParentHeight", false, Parsers::parseBoolean);
	@Description("Gap in pixels between the trigger and popover. Defaults to zero")
	public final Prop<Integer> offset = registerProp("offset", 0, Parsers::parseInt);
	@Description("Whether the popover is currently open")
	public final Prop<Boolean> open = registerProp("open", false, Parsers::parseBoolean);
	@Description("Whether clicking the trigger toggles the popover. Disable to control it through expanded or the open and close methods")
	public final Prop<Boolean> openOnClick = registerProp("openOnClick", true, Parsers::parseBoolean);
	@Description("Whether moving focus outside the trigger and popover closes it")
	public final Prop<Boolean> closeOnFocusLoss = registerProp("closeOnFocusLoss", true, Parsers::parseBoolean);
	@Description("Whether clicking outside the popover closes it")
	public final Prop<Boolean> closeOnOutsideClick = registerProp("closeOnOutsideClick", true, Parsers::parseBoolean);
	@Description("Whether Escape closes the popover")
	public final Prop<Boolean> closeOnEscape = registerProp("closeOnEscape", true, Parsers::parseBoolean);

	private ParsedNode[] templateNodes;
	private PopoverBindingContext popoverBindingContext;
	private CraftedElement trigger;
	private PopoverPanel panel;
	private DismissLayer dismissLayer;
	private boolean overlayAttached;
	private int positionedX = Integer.MIN_VALUE;
	private int positionedY = Integer.MIN_VALUE;
	private int backdropWidth = -1;
	private int backdropHeight = -1;

	public Popover(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		open.addListener((prop, oldValue, newValue) -> syncExpanded());
		closeOnOutsideClick.addListener((prop, oldValue, newValue) -> syncDismissLayer());
		matchParentWidth.addListener((prop, oldValue, newValue) -> invalidatePosition());
		matchParentHeight.addListener((prop, oldValue, newValue) -> invalidatePosition());
		matchAnchorWidth.addListener((prop, oldValue, newValue) -> invalidatePosition());
		matchAnchorHeight.addListener((prop, oldValue, newValue) -> invalidatePosition());
		placement.addListener((prop, oldValue, newValue) -> invalidatePosition());
		offset.addListener((prop, oldValue, newValue) -> invalidatePosition());
	}

	@Override
	public void setTemplateNodes(ParsedNode[] templateNodes)
	{
		if(templateNodes.length != 2)
			throw new IllegalArgumentException("Popover requires a trigger and a content template.");
		this.templateNodes = templateNodes.clone();
		var parentBindingContext = getBindingContext();
		if(parentBindingContext == null)
			parentBindingContext = getDefaultBindingContext();
		popoverBindingContext = new PopoverBindingContext(parentBindingContext);
		trigger = UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNodes[0], popoverBindingContext, getDefaultBindingContext());
		panel = new PopoverPanel(ctx);
		panel.addChild(UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNodes[1], popoverBindingContext, getDefaultBindingContext()));
		dismissLayer = new DismissLayer(ctx);
		addTriggerClickHandlers(trigger);
		addFocusLostHandlers(trigger);
		addFocusLostHandlers(panel);
		addChild(trigger);
		syncExpanded();
	}

	private void addTriggerClickHandlers(CraftedElement element)
	{
		element.click.addListener(event -> {
			if(openOnClick.get())
				togglePopover();
		});
		for(var child : element.getChildren())
			addTriggerClickHandlers(child);
	}

	private void addFocusLostHandlers(CraftedElement element)
	{
		element.focusLost.addListener(this::handlePopoverFocusLost);
		for(var child : element.getChildren())
			addFocusLostHandlers(child);
	}

	public boolean isOpen()
	{
		return open.get();
	}

	public static Popover findFor(CraftedElement element)
	{
		for(var current = element; current != null; current = current.getParent())
		{
			if(current instanceof Popover popover)
				return popover;
			if(current instanceof Popover.PopoverPanel panel)
				return panel.getPopover();
		}
		return null;
	}

	public void open()
	{
		open.set(true);
		syncExpanded();
	}

	public void close()
	{
		open.set(false);
		syncExpanded();
	}

	private void syncExpanded()
	{
		if(open.get())
			attachOverlay();
		else
			detachOverlay();
	}

	private void attachOverlay()
	{
		if(panel == null || dismissLayer == null || overlayAttached)
			return;
		var root = findRoot();
		if(root == null)
			return;
		positionedX = Integer.MIN_VALUE;
		positionedY = Integer.MIN_VALUE;
		backdropWidth = -1;
		backdropHeight = -1;
		overlayAttached = true;
		syncDismissLayer();
		root.addChild(panel);
		updateOverlayGeometry(root);
	}

	private void detachOverlay()
	{
		var backdropParent = dismissLayer == null ? null : dismissLayer.getParent();
		if(backdropParent != null)
			backdropParent.removeChild(dismissLayer);
		var panelParent = panel == null ? null : panel.getParent();
		if(panelParent != null)
			panelParent.removeChild(panel);
		overlayAttached = false;
		positionedX = Integer.MIN_VALUE;
		positionedY = Integer.MIN_VALUE;
	}

	private void syncDismissLayer()
	{
		if(dismissLayer == null)
			return;
		var root = findRoot();
		var currentParent = dismissLayer.getParent();
		if(overlayAttached && closeOnOutsideClick.get() && root != null && currentParent != root)
			root.addChild(dismissLayer);
		else if((!overlayAttached || !closeOnOutsideClick.get()) && currentParent != null)
			currentParent.removeChild(dismissLayer);
	}

	private void togglePopover()
	{
		if(open.get())
			close();
		else
			open();
	}

	private CraftedRoot findRoot()
	{
		for(var element = getParent(); element != null; element = element.getParent())
			if(element instanceof CraftedRoot root)
				return root;
		return null;
	}

	@Override
	protected boolean updateLayoutAfterLayout()
	{
		if(!open.get())
			return false;
		boolean wasAttached = overlayAttached;
		attachOverlay();
		var root = findRoot();
		return (!wasAttached && overlayAttached) || (root != null && updateOverlayGeometry(root));
	}

	private void handlePopoverFocusLost(FocusEvent event)
	{
		if(!closeOnFocusLoss.get() || isWithinPopover(event.newFocus))
			return;
		if(event.source instanceof MouseEvent && !closeOnOutsideClick.get())
			return;
		close();
	}

	private boolean isWithinPopover(CraftedElement element)
	{
		return element != null && (element == this || element == trigger || element.isDescendantOf(trigger)
			|| element == panel || element.isDescendantOf(panel));
	}

	private boolean updateOverlayGeometry(CraftedRoot root)
	{
		var rootLayout = root.getLayout();
		boolean changed = false;
		var sizingParent = getParent();
		int parentWidth = sizingParent == null ? rootLayout.innerWidth : sizingParent.getLayout().innerWidth;
		int parentHeight = sizingParent == null ? rootLayout.innerHeight : sizingParent.getLayout().innerHeight;
		var anchorLayout = trigger.getLayout();
		var targetWidth = matchAnchorWidth.get()
			? StyleSizeLength.points(anchorLayout.width)
			: matchParentWidth.get() ? StyleSizeLength.points(parentWidth) : StyleSizeLength.ofAuto();
		var targetHeight = matchAnchorHeight.get()
			? StyleSizeLength.points(anchorLayout.height)
			: matchParentHeight.get() ? StyleSizeLength.points(parentHeight) : StyleSizeLength.ofAuto();
		if(!panel.width.get().equals(targetWidth))
		{
			panel.width.set(targetWidth);
			changed = true;
		}
		if(!panel.height.get().equals(targetHeight))
		{
			panel.height.set(targetHeight);
			changed = true;
		}
		if(backdropWidth != rootLayout.width)
		{
			dismissLayer.width.set(StyleSizeLength.points(rootLayout.width));
			backdropWidth = rootLayout.width;
			changed = true;
		}
		if(backdropHeight != rootLayout.height)
		{
			dismissLayer.height.set(StyleSizeLength.points(rootLayout.height));
			backdropHeight = rootLayout.height;
			changed = true;
		}

		var panelLayout = panel.getLayout();
		int placementOffset = offset.get();
		int anchorX = anchorLayout.x - trigger.getAncestorRenderOffsetX() - rootLayout.x;
		int anchorY = anchorLayout.y - trigger.getAncestorRenderOffsetY() - rootLayout.y;
		int x;
		int y;
		switch(placement.get())
		{
			case TOP_LEFT -> {
				x = anchorX;
				y = anchorY - panelLayout.height - placementOffset;
			}
			case TOP -> {
				x = anchorX + (anchorLayout.width - panelLayout.width) / 2;
				y = anchorY - panelLayout.height - placementOffset;
			}
			case TOP_RIGHT -> {
				x = anchorX + anchorLayout.width - panelLayout.width;
				y = anchorY - panelLayout.height - placementOffset;
			}
			case RIGHT -> {
				x = anchorX + anchorLayout.width + placementOffset;
				y = anchorY + (anchorLayout.height - panelLayout.height) / 2;
			}
			case LEFT -> {
				x = anchorX - panelLayout.width - placementOffset;
				y = anchorY + (anchorLayout.height - panelLayout.height) / 2;
			}
			case BOTTOM_LEFT -> {
				x = anchorX;
				y = anchorY + anchorLayout.height + placementOffset;
			}
			case BOTTOM -> {
				x = anchorX + (anchorLayout.width - panelLayout.width) / 2;
				y = anchorY + anchorLayout.height + placementOffset;
			}
			case BOTTOM_RIGHT -> {
				x = anchorX + anchorLayout.width - panelLayout.width;
				y = anchorY + anchorLayout.height + placementOffset;
			}
			case AUTO -> {
				x = anchorX;
				y = anchorY + anchorLayout.height + placementOffset;
				if(y + panelLayout.height > rootLayout.height)
					y = anchorY - panelLayout.height - placementOffset;
			}
			default -> throw new IllegalStateException("Unhandled popover placement: " + placement.get());
		}

		x = Math.clamp(x, 0, Math.max(0, rootLayout.width - panelLayout.width));
		y = Math.clamp(y, 0, Math.max(0, rootLayout.height - panelLayout.height));
		if(positionedX != x)
		{
			panel.left.set(StyleLength.points(x));
			positionedX = x;
			changed = true;
		}
		if(positionedY != y)
		{
			panel.top.set(StyleLength.points(y));
			positionedY = y;
			changed = true;
		}
		return changed;
	}

	private void invalidatePosition()
	{
		positionedX = Integer.MIN_VALUE;
		positionedY = Integer.MIN_VALUE;
	}

	private final class PopoverBindingContext implements INotifyPropertyChanged, IEventHandlerSource
	{
		private final INotifyPropertyChanged parentContext;
		private final IClickEventHandler closePopoverHandler = event -> close();

		private PopoverBindingContext(INotifyPropertyChanged parentContext)
		{
			this.parentContext = parentContext == null ? new ObservableObject() : parentContext;
		}

		@Override
		public Event<PropertyChangedEventArgs> propertyChanged()
		{
			return parentContext.propertyChanged();
		}

		@Override
		public Property<?> getProperty(String propertyName)
		{
			return parentContext.getProperty(propertyName);
		}

		@Override
		public <T> T getHandler(Class<T> type, String name)
		{
			if("closePopover".equals(name) && type.isInstance(closePopoverHandler))
				return type.cast(closePopoverHandler);
			if(parentContext instanceof IEventHandlerSource source)
				return source.getHandler(type, name);
			return null;
		}
	}

	@Override
	public boolean receivesInputEvents() { return true; }

	@Override
	public void onKeyPress(KeyEvent event)
	{
		if(open.get() && closeOnEscape.get() && event.keyCode == ImportantKeys.ESCAPE)
		{
			close();
			if(trigger.isFocusable())
				ctx.inputHandler.setFocus(trigger, event);
			event.consume();
		}
	}

	@Override
	public void unbind()
	{
		close();
		super.unbind();
		if(panel != null)
			panel.unbind();
	}

	@Override
	protected void copyExtraStateTo(CraftedElement clone)
	{
		if(clone instanceof Popover popover && templateNodes != null)
			popover.setTemplateNodes(templateNodes);
	}

	@Override
	public CraftedElement cloneElement(boolean deep)
	{
		return super.cloneElement(false);
	}

	public static void register(Crafted crafted)
	{
		crafted.elements.registerElement(Popover.class, "Popover", Popover::new);
	}

	private final class PopoverPanel extends Box
	{
		private Popover getPopover()
		{
			return Popover.this;
		}

		private PopoverPanel(UIContext ctx)
		{
			super(ctx, Map.of());
			positionType.set(YogaPositionType.ABSOLUTE);
			zIndex.set(Integer.MAX_VALUE);
		}

		@Override
		public boolean receivesInputEvents() { return true; }

		@Override
		public void onKeyPress(KeyEvent event)
		{
			if(open.get() && closeOnEscape.get() && event.keyCode == ImportantKeys.ESCAPE)
			{
				close();
				if(trigger.isFocusable())
					ctx.inputHandler.setFocus(trigger, event);
				event.consume();
			}
		}
	}

	private final class DismissLayer extends Box
	{
		private DismissLayer(UIContext ctx)
		{
			super(ctx, Map.of());
			positionType.set(YogaPositionType.ABSOLUTE);
			zIndex.set(Integer.MAX_VALUE - 1);
			color.set(Color.Transparent);
		}

		@Override
		public boolean receivesInputEvents() { return true; }

		@Override
		public void onClick(ClickEvent event)
		{
			if(closeOnOutsideClick.get())
				close();
			event.consume();
		}
	}
}