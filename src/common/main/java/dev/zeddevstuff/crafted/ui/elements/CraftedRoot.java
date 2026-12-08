package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.Prop;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.parsing.Parsers;
import dev.zeddevstuff.crafted.platform.IText;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.Toast;
import dev.zeddevstuff.crafted.ui.ToastHandle;
import dev.zeddevstuff.crafted.ui.UIContext;
import org.appliedenergistics.yoga.style.StyleLength;

import java.util.Map;

@DefineElement("Crafted")
@Description("Root element of a Crafted document. All other elements must be children of this element")
public class CraftedRoot extends CraftedElement
{
	private static final float TOOLTIP_DELAY = 0.5f;
	private final Tooltip tooltipElement;
	private final ToastManager toastManager;
	private CraftedElement tooltipOwner;
	private float tooltipTime;

	public static void register(Crafted crafted)
	{
		crafted.elements.registerElement(CraftedRoot.class, "Crafted", CraftedRoot::new);
	}
	@Description("Title of the document, used for screen title and other purposes")
	public final Prop<IText> title = registerProp(IText.class, "title", IText.literal("Crafted Document"), Parsers::parseText);
	@Description("The renderer to use for elements in the tree")
	public final Prop<String> treeRenderer = registerProp("treeRenderer", "default", Parsers::parseString);

	public CraftedRoot(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		tooltipElement = createTooltip(ctx);
		toastManager = new ToastManager(this);
		treeRenderer.addListener((prop, oldValue, newValue) -> {
			ctx.currentRenderer = newValue;
			setRendererRecursive(newValue);
		});
	}

	public ToastHandle showToast(Toast toast)
	{
		return toastManager.show(toast);
	}

	public void updateToasts(float deltaTime)
	{
		toastManager.update(deltaTime);
	}

	public void positionToasts(float viewportWidth, float viewportHeight)
	{
		toastManager.position(viewportWidth, viewportHeight);
	}

	protected Tooltip createTooltip(UIContext ctx)
	{
		return new Tooltip(ctx);
	}

	public void updateTooltip(float deltaTime)
	{
		var hovered = ctx.inputHandler.getTopmostElementUnderPointer();
		if(isTooltipVisible() && hovered != null
			&& (hovered == tooltipElement || hovered.isDescendantOf(tooltipElement)))
			hovered = tooltipOwner;

		CraftedElement nextOwner = null;
		for(var candidate = hovered; candidate != null; candidate = candidate.getParent())
		{
			if(!candidate.isTooltipEnabled())
				break;
			if((candidate.tooltip.get() != null || TooltipContent.findFor(candidate) != null)
				&& !candidate.state.isDisabled())
			{
				nextOwner = candidate;
				break;
			}
		}

		if(nextOwner != tooltipOwner)
		{
			tooltipOwner = nextOwner;
			tooltipTime = 0;
			if(isTooltipVisible())
				removeChild(tooltipElement);
		}
		else
		{
			tooltipTime += deltaTime;
		}

		if(tooltipOwner != null && tooltipTime >= TOOLTIP_DELAY && !isTooltipVisible())
		{
			var content = TooltipContent.findFor(tooltipOwner);
			if(content != null)
				tooltipElement.setContent(content.createContent(tooltipOwner));
			else
				tooltipElement.setText(tooltipOwner.tooltip.get());
			addChild(tooltipElement);
		}
	}

	public void positionTooltip(float viewportWidth, float viewportHeight)
	{
		if(!isTooltipVisible())
			return;

		var ownerLayout = tooltipOwner.getLayout();
		var tooltipLayout = tooltipElement.getLayout();
		float x;
		float y;
		switch(tooltipOwner.tooltipPosition.get())
		{
			case TOP:
				x = ownerLayout.x + (ownerLayout.width - tooltipLayout.width) / 2;
				y = ownerLayout.y - tooltipLayout.height - 4;
				break;
			case RIGHT:
				x = ownerLayout.x + ownerLayout.width + 4;
				y = ownerLayout.y + (ownerLayout.height - tooltipLayout.height) / 2;
				break;
			case BOTTOM:
				x = ownerLayout.x + (ownerLayout.width - tooltipLayout.width) / 2;
				y = ownerLayout.y + ownerLayout.height + 4;
				break;
			case LEFT:
				x = ownerLayout.x - tooltipLayout.width - 4;
				y = ownerLayout.y + (ownerLayout.height - tooltipLayout.height) / 2;
				break;
			case AUTO:
			default:
				x = ownerLayout.x;
				y = ownerLayout.y + ownerLayout.height + 4;
				if(y + tooltipLayout.height > viewportHeight)
					y = ownerLayout.y - tooltipLayout.height - 4;
				break;
		}
		float maxX = Math.max(0, viewportWidth - tooltipLayout.width);
		x = Math.max(0, Math.min(x, maxX));
		float maxY = Math.max(0, viewportHeight - tooltipLayout.height);
		y = Math.max(0, Math.min(y, maxY));
		tooltipElement.left.set(StyleLength.points(x));
		tooltipElement.top.set(StyleLength.points(y));
	}

	private boolean isTooltipVisible()
	{
		return tooltipElement.getParent() == this;
	}
}
