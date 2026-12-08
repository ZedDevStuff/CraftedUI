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
import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.types.TooltipPosition;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;
import org.appliedenergistics.yoga.YogaPositionType;
import org.appliedenergistics.yoga.style.StyleLength;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.Map;

@DefineElement("Popover")
@Description("Displays floating content anchored to a trigger element")
public class Popover extends Box implements ITemplateConsumer
{
	private static final int OFFSET = 4;

	@Description("Preferred side for the popover. Auto flips above when there is not enough room below")
	public final Prop<TooltipPosition> placement = registerProp(TooltipPosition.class, "placement", TooltipPosition.AUTO, Parsers::parseTooltipPosition);
	@Description("Whether the popover is currently expanded")
	public final Prop<Boolean> expanded = registerProp("expanded", false, Parsers::parseBoolean);
	@Description("Whether clicking the trigger toggles the popover. Disable to control it through expanded or the open and close methods")
	public final Prop<Boolean> openOnClick = registerProp("openOnClick", true, Parsers::parseBoolean);
	@Description("Whether moving focus outside the trigger and popover closes it")
	public final Prop<Boolean> closeOnFocusLoss = registerProp("closeOnFocusLoss", true, Parsers::parseBoolean);
	@Description("Whether clicking outside the popover closes it")
	public final Prop<Boolean> closeOnOutsideClick = registerProp("closeOnOutsideClick", true, Parsers::parseBoolean);
	@Description("Whether Escape closes the popover")
	public final Prop<Boolean> closeOnEscape = registerProp("closeOnEscape", true, Parsers::parseBoolean);

	private ParsedNode[] templateNodes;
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
		expanded.addListener((prop, oldValue, newValue) -> syncExpanded());
		closeOnOutsideClick.addListener((prop, oldValue, newValue) -> syncDismissLayer());
	}

	@Override
	public void setTemplateNodes(ParsedNode[] templateNodes)
	{
		if(templateNodes.length != 2)
			throw new IllegalArgumentException("Popover requires a trigger and a content template.");
		this.templateNodes = templateNodes.clone();
		trigger = UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNodes[0], getBindingContext(), getDefaultBindingContext());
		panel = new PopoverPanel(ctx);
		panel.addChild(UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNodes[1], getBindingContext(), getDefaultBindingContext()));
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
		return expanded.get();
	}

	public void open()
	{
		expanded.set(true);
		syncExpanded();
	}

	public void close()
	{
		expanded.set(false);
		syncExpanded();
	}

	private void syncExpanded()
	{
		if(expanded.get())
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
		if(expanded.get())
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
		if(!expanded.get())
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

		var anchorLayout = trigger.getLayout();
		var panelLayout = panel.getLayout();
		int anchorX = anchorLayout.x - trigger.getAncestorRenderOffsetX() - rootLayout.x;
		int anchorY = anchorLayout.y - trigger.getAncestorRenderOffsetY() - rootLayout.y;
		int x;
		int y;
		switch(placement.get())
		{
			case TOP -> {
				x = anchorX + (anchorLayout.width - panelLayout.width) / 2;
				y = anchorY - panelLayout.height - OFFSET;
			}
			case RIGHT -> {
				x = anchorX + anchorLayout.width + OFFSET;
				y = anchorY + (anchorLayout.height - panelLayout.height) / 2;
			}
			case LEFT -> {
				x = anchorX - panelLayout.width - OFFSET;
				y = anchorY + (anchorLayout.height - panelLayout.height) / 2;
			}
			case BOTTOM -> {
				x = anchorX + (anchorLayout.width - panelLayout.width) / 2;
				y = anchorY + anchorLayout.height + OFFSET;
			}
			case AUTO -> {
				x = anchorX;
				y = anchorY + anchorLayout.height + OFFSET;
				if(y + panelLayout.height > rootLayout.height)
					y = anchorY - panelLayout.height - OFFSET;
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

	@Override
	public boolean receivesInputEvents() { return true; }

	@Override
	public void onKeyPress(KeyEvent event)
	{
		if(expanded.get() && closeOnEscape.get() && event.keyCode == ImportantKeys.ESCAPE)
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
			if(expanded.get() && closeOnEscape.get() && event.keyCode == ImportantKeys.ESCAPE)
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