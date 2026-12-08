package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.platform.ICanvas;
import dev.zeddevstuff.crafted.rendering.IRendersType;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;

import java.util.Map;

@DefineElement("Template")
@Description("Registers its single child as a reusable template and is omitted from the rendered tree.")
public class Template extends CraftedElement implements ITemplateConsumer
{
	public Template(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
	}

	@Override
	public void setTemplateNodes(ParsedNode[] templateNodes)
	{
		if(templateNodes.length != 1)
			throw new IllegalArgumentException("Template requires exactly one child template.");

		var templateNode = templateNodes[0];
		var bindingContext = getBindingContext();
		var defaultBindingContext = getDefaultBindingContext();
		ctx.registerTemplate(id.get(), currentDefaultBindingContext -> {
			var resolvedDefaultBindingContext = defaultBindingContext != null
				? defaultBindingContext
				: currentDefaultBindingContext;
			if(bindingContext != null && resolvedDefaultBindingContext != null)
				return UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNode, bindingContext, resolvedDefaultBindingContext);
			if(bindingContext != null)
				return UIDocumentBuilder.buildTree(ctx, templateNode, bindingContext);
			if(resolvedDefaultBindingContext != null)
				return UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNode, resolvedDefaultBindingContext);
			return UIDocumentBuilder.buildTree(ctx, templateNode);
		});
	}

	public static void register(Crafted crafted)
	{
		crafted.elements.registerElement(Template.class, "Template", Template::new);
		crafted.renderers.registerRenderer(Template.class, "default", new Renderer());
	}

	private static class Renderer implements IRendersType<Template>
	{
		@Override
		public Class<?> getElementType() { return Template.class; }
		@Override
		public void render(ICanvas canvas, Template element) {}
	}
}