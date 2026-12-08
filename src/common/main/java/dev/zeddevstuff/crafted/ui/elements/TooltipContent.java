package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;
import org.appliedenergistics.yoga.YogaDisplay;

import java.util.Map;

@DefineElement("TooltipContent")
@Description("Custom content template for the parent element's tooltip")
public class TooltipContent extends Box implements ITemplateConsumer
{
	private ParsedNode templateNode;

	public static void register(Crafted crafted)
	{
		crafted.elements.registerElement(TooltipContent.class, "TooltipContent", TooltipContent::new);
	}

	public TooltipContent(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		display.set(YogaDisplay.NONE);
	}

	@Override
	public void setTemplateNodes(ParsedNode[] templateNodes)
	{
		if(templateNodes.length != 1)
			throw new IllegalArgumentException("TooltipContent requires exactly one child template.");
		templateNode = templateNodes[0];
	}

	public CraftedElement createContent(CraftedElement owner)
	{
		if(templateNode == null)
			return null;
		return UIDocumentBuilder.buildTreeWithDefaultContext(
			ctx, templateNode, owner.getBindingContext(), owner.getDefaultBindingContext());
	}

	public static TooltipContent findFor(CraftedElement owner)
	{
		for(var child : owner.getChildren())
			if(child instanceof TooltipContent content && content.templateNode != null)
				return content;
		return null;
	}

	@Override
	protected void copyExtraStateTo(CraftedElement clone)
	{
		if(clone instanceof TooltipContent content && templateNode != null)
			content.setTemplateNodes(new ParsedNode[] { templateNode });
	}
}